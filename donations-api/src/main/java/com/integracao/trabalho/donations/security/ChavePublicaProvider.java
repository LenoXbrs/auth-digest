package com.integracao.trabalho.donations.security;

import com.integracao.trabalho.donations.exception.IntegracaoExternaException;
import com.integracao.trabalho.donations.integration.AuthApiClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

/**
 * Guarda a chave pública RSA da Auth API em memória.
 * <p>
 * Se AUTH_PUBLIC_KEY estiver configurada, usa ela. Senão busca na Auth API na primeira requisição
 * e mantém em cache. Se uma assinatura falhar, a chave é buscada de novo (no máximo 1x por minuto),
 * o que cobre o caso da Auth API reiniciar e gerar um novo par de chaves.
 */
@Component
public class ChavePublicaProvider {

    private static final Logger log = LoggerFactory.getLogger(ChavePublicaProvider.class);
    private static final Duration INTERVALO_MINIMO_RECARGA = Duration.ofMinutes(1);

    private final AuthApiClient authApiClient;
    private final RSAPublicKey chaveFixa;

    private volatile RSAPublicKey chaveEmCache;
    private volatile Instant ultimaBusca = Instant.EPOCH;

    public ChavePublicaProvider(AuthApiClient authApiClient,
                                @Value("${auth.jwt.chave-publica:}") String chaveConfigurada) {
        this.authApiClient = authApiClient;
        this.chaveFixa = chaveConfigurada == null || chaveConfigurada.isBlank()
                ? null
                : decodificar(chaveConfigurada);
        if (chaveFixa != null) {
            log.info("Usando chave pública fixa definida em AUTH_PUBLIC_KEY");
        }
    }

    public PublicKey obter() {
        if (chaveFixa != null) {
            return chaveFixa;
        }
        RSAPublicKey chave = chaveEmCache;
        if (chave == null) {
            chave = buscarNaAuthApi();
        }
        return chave;
    }

    /**
     * Tenta recarregar após uma falha de assinatura.
     *
     * @return true se uma chave diferente foi carregada e vale a pena validar de novo
     */
    public boolean recarregarSePossivel() {
        if (chaveFixa != null) {
            return false;
        }
        if (Instant.now().isBefore(ultimaBusca.plus(INTERVALO_MINIMO_RECARGA))) {
            return false;
        }
        RSAPublicKey anterior = chaveEmCache;
        try {
            RSAPublicKey nova = buscarNaAuthApi();
            return anterior == null || !anterior.equals(nova);
        } catch (IntegracaoExternaException e) {
            log.warn("Não foi possível recarregar a chave pública: {}", e.getMessage());
            return false;
        }
    }

    public boolean carregada() {
        return chaveFixa != null || chaveEmCache != null;
    }

    private synchronized RSAPublicKey buscarNaAuthApi() {
        AuthApiClient.ChavePublicaResponse resposta = authApiClient.buscarChavePublica();
        if (resposta.algoritmo() != null && !"RS256".equalsIgnoreCase(resposta.algoritmo())) {
            log.warn("Auth API informou algoritmo {}, esperado RS256", resposta.algoritmo());
        }
        ultimaBusca = Instant.now();
        RSAPublicKey chave;
        try {
            chave = decodificar(resposta.chave());
        } catch (IllegalStateException e) {
            throw new IntegracaoExternaException("Auth API", "Auth API devolveu uma chave pública inválida", e);
        }
        chaveEmCache = chave;
        log.info("Chave pública da Auth API carregada");
        return chave;
    }

    /** Aceita Base64 puro (X.509/DER) ou PEM com "-----BEGIN PUBLIC KEY-----". */
    static RSAPublicKey decodificar(String chave) {
        String base64 = chave
                .replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "")
                .replaceAll("\\s", "");
        try {
            byte[] der = Base64.getDecoder().decode(base64);
            return (RSAPublicKey) KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(der));
        } catch (IllegalArgumentException | GeneralSecurityException | ClassCastException e) {
            throw new IllegalStateException("Chave pública RSA inválida", e);
        }
    }
}
