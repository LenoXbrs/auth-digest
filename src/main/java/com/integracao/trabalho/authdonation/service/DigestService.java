package com.integracao.trabalho.authdonation.service;

import com.integracao.trabalho.authdonation.dto.DigestCredenciais;
import com.integracao.trabalho.authdonation.exception.AutenticacaoDigestException;
import com.integracao.trabalho.authdonation.model.DigestNonce;
import com.integracao.trabalho.authdonation.model.Usuario;
import com.integracao.trabalho.authdonation.repository.DigestNonceRepository;
import com.integracao.trabalho.authdonation.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;


@Service
public class DigestService {

    public static final String ALGORITMO = "SHA-256";
    public static final String QOP = "auth";

    private static final int BYTES_NONCE = 32;
    private static final HexFormat HEX = HexFormat.of();

    private final DigestNonceRepository nonceRepository;
    private final UsuarioRepository usuarioRepository;
    private final String realm;
    private final Duration nonceValidade;
    private final SecureRandom random = new SecureRandom();

    public DigestService(DigestNonceRepository nonceRepository,
                         UsuarioRepository usuarioRepository,
                         @Value("${auth.digest.realm}") String realm,
                         @Value("${auth.digest.nonce-validade}") Duration nonceValidade) {
        this.nonceRepository = nonceRepository;
        this.usuarioRepository = usuarioRepository;
        this.realm = realm;
        this.nonceValidade = nonceValidade;
    }

    public String getRealm() {
        return realm;
    }

    /**
     * Emite um novo nonce e devolve o valor do cabeçalho WWW-Authenticate.
     *
     * @param stale {@code true} quando o cliente usou um nonce expirado e pode
     *              repetir a requisição com as mesmas credenciais
     */
    @Transactional
    public String criarDesafio(boolean stale) {
        byte[] bytes = new byte[BYTES_NONCE];
        random.nextBytes(bytes);
        String nonce = HEX.formatHex(bytes);

        nonceRepository.save(new DigestNonce(nonce, LocalDateTime.now().plus(nonceValidade)));

        StringBuilder header = new StringBuilder("Digest ")
                .append("realm=\"").append(realm).append("\", ")
                .append("qop=\"").append(QOP).append("\", ")
                .append("algorithm=").append(ALGORITMO).append(", ")
                .append("nonce=\"").append(nonce).append('"');
        if (stale) {
            header.append(", stale=true");
        }
        return header.toString();
    }

    /**
     * Valida o cabeçalho Authorization e devolve o usuário autenticado.
     *
     * @param metodo método HTTP da requisição (entra no HA2)
     * @param uri    URI da requisição, incluindo query string, para conferir com o parâmetro {@code uri}
     */
    @Transactional(noRollbackFor = AutenticacaoDigestException.class)
    public Usuario autenticar(String authorization, String metodo, String uri) {
        DigestCredenciais credenciais = DigestCredenciais.parse(authorization);

        if (!ALGORITMO.equalsIgnoreCase(credenciais.algorithm())) {
            throw new AutenticacaoDigestException("Algoritmo não suportado; use " + ALGORITMO);
        }
        if (!QOP.equals(credenciais.qop())) {
            throw new AutenticacaoDigestException("qop não suportado; use " + QOP);
        }
        if (!realm.equals(credenciais.realm())) {
            throw new AutenticacaoDigestException("Realm inválido");
        }
        if (!uri.equals(credenciais.uri())) {
            throw new AutenticacaoDigestException("URI do Digest não corresponde à requisição");
        }

        DigestNonce nonce = nonceRepository.findByNonce(credenciais.nonce())
                .orElseThrow(() -> new AutenticacaoDigestException("Nonce desconhecido"));

        if (nonce.expirado(LocalDateTime.now())) {
            nonceRepository.delete(nonce);
            throw new AutenticacaoDigestException("Nonce expirado", true);
        }

        long nc = lerNc(credenciais.nc());
        if (nc <= nonce.getUltimoNc()) {
            throw new AutenticacaoDigestException("Nonce-count repetido (possível replay)");
        }

        // Mesma mensagem para usuário inexistente e senha errada, evitando enumeração.
        Optional<Usuario> encontrado = usuarioRepository.findByUsername(credenciais.username())
                .filter(Usuario::isAtivo)
                .filter(u -> u.getRealm().equals(credenciais.realm()));
        if (encontrado.isEmpty()) {
            throw new AutenticacaoDigestException("Credenciais inválidas");
        }
        Usuario usuario = encontrado.get();

        String esperado = calcularResponse(
                usuario.getHa1(),
                credenciais.nonce(),
                credenciais.nc(),
                credenciais.cnonce(),
                credenciais.qop(),
                calcularHa2(metodo, credenciais.uri())
        );

        if (!iguaisEmTempoConstante(esperado, credenciais.response().toLowerCase(Locale.ROOT))) {
            throw new AutenticacaoDigestException("Credenciais inválidas");
        }

        nonce.registrarNc(nc);
        return usuario;
    }

    public String calcularHa1(String username, String realm, String senha) {
        return sha256(username + ":" + realm + ":" + senha);
    }

    public String calcularHa2(String metodo, String uri) {
        return sha256(metodo + ":" + uri);
    }

    public String calcularResponse(String ha1, String nonce, String nc, String cnonce, String qop, String ha2) {
        return sha256(ha1 + ":" + nonce + ":" + nc + ":" + cnonce + ":" + qop + ":" + ha2);
    }

    @Scheduled(fixedDelayString = "${auth.digest.limpeza-intervalo:PT10M}")
    @Transactional
    public void limparNoncesExpirados() {
        nonceRepository.deleteExpirados(LocalDateTime.now());
    }

    private static String sha256(String texto) {
        try {
            MessageDigest digest = MessageDigest.getInstance(ALGORITMO);
            byte[] hash = digest.digest(texto.getBytes(StandardCharsets.UTF_8));
            return HEX.formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponível na JVM", e);
        }
    }

    private static long lerNc(String nc) {
        if (nc.length() != 8) {
            throw new AutenticacaoDigestException("nc deve ter 8 dígitos hexadecimais");
        }
        try {
            return Long.parseLong(nc, 16);
        } catch (NumberFormatException e) {
            throw new AutenticacaoDigestException("nc inválido");
        }
    }

    private static boolean iguaisEmTempoConstante(String a, String b) {
        return MessageDigest.isEqual(
                a.getBytes(StandardCharsets.US_ASCII),
                b.getBytes(StandardCharsets.US_ASCII)
        );
    }
}
