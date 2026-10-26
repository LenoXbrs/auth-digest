package com.integracao.trabalho.authdonation.dto;

import com.integracao.trabalho.authdonation.exception.AutenticacaoDigestException;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record DigestCredenciais(
        String username,
        String realm,
        String nonce,
        String uri,
        String algorithm,
        String qop,
        String nc,
        String cnonce,
        String response
) {

    private static final String ESQUEMA = "Digest ";

    private static final Pattern PARAMETRO = Pattern.compile(
            "\\s*(?<chave>[\\w-]+)\\s*=\\s*"
                    + "(?:\"(?<aspas>(?:[^\"\\\\]|\\\\.)*)\"|(?<token>[^\",]*?))"
                    + "\\s*(?:,|$)");

    public static DigestCredenciais parse(String header) {
        if (header == null || !header.regionMatches(true, 0, ESQUEMA, 0, ESQUEMA.length())) {
            throw new AutenticacaoDigestException("Autenticação Digest necessária");
        }

        Map<String, String> params = lerParametros(header.substring(ESQUEMA.length()));

        DigestCredenciais credenciais = new DigestCredenciais(
                params.get("username"),
                params.get("realm"),
                params.get("nonce"),
                params.get("uri"),
                params.get("algorithm"),
                params.get("qop"),
                params.get("nc"),
                params.get("cnonce"),
                params.get("response")
        );
        credenciais.validarCamposObrigatorios();
        return credenciais;
    }


    static Map<String, String> lerParametros(String texto) {
        Map<String, String> params = new HashMap<>();
        String entrada = texto.strip();
        Matcher matcher = PARAMETRO.matcher(entrada);

        int posicao = 0;
        while (posicao < entrada.length()) {
            matcher.region(posicao, entrada.length());
            if (!matcher.lookingAt()) {
                throw new AutenticacaoDigestException("Cabeçalho Digest malformado");
            }

            String chave = matcher.group("chave").toLowerCase(Locale.ROOT);
            if (params.putIfAbsent(chave, valorDe(matcher)) != null) {
                throw new AutenticacaoDigestException("Parâmetro Digest duplicado: " + chave);
            }
            posicao = matcher.end();
        }
        return params;
    }

    private static String valorDe(Matcher matcher) {
        String entreAspas = matcher.group("aspas");
        if (entreAspas != null) {
            return entreAspas.replaceAll("\\\\(.)", "$1");
        }
        return matcher.group("token").trim();
    }

    private void validarCamposObrigatorios() {
        if (vazio(username) || vazio(realm) || vazio(nonce) || vazio(uri) || vazio(response)
                || vazio(qop) || vazio(nc) || vazio(cnonce)) {
            throw new AutenticacaoDigestException("Cabeçalho Digest incompleto");
        }
    }

    private static boolean vazio(String valor) {
        return valor == null || valor.isBlank();
    }
}
