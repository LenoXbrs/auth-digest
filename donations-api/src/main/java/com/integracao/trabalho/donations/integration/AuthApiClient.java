package com.integracao.trabalho.donations.integration;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.integracao.trabalho.donations.exception.IntegracaoExternaException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.Optional;

/**
 * Cliente HTTP da Auth API (porta 8081), a API externa com que a Donations API se integra.
 * <ul>
 *   <li>Requisição 1: GET /auth/chave-publica — chave RSA para verificar a assinatura dos JWTs.</li>
 *   <li>Requisição 2: GET /auth/usuarios/{username} — dados (e-mail, perfil) da empresa responsável
 *       por uma campanha, combinados com os dados locais da campanha.</li>
 * </ul>
 */
@Component
public class AuthApiClient {

    private static final Logger log = LoggerFactory.getLogger(AuthApiClient.class);

    private final RestClient restClient;
    private final String chavePublicaPath;
    private final String usuariosPath;

    public AuthApiClient(@Value("${auth.api.url}") String authApiUrl,
                         @Value("${auth.api.chave-publica-path}") String chavePublicaPath,
                         @Value("${auth.api.usuarios-path}") String usuariosPath,
                         @Value("${integracao.timeout-ms}") long timeoutMs) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(timeoutMs));
        factory.setReadTimeout(Duration.ofMillis(timeoutMs));
        this.restClient = RestClient.builder()
                .baseUrl(authApiUrl)
                .requestFactory(factory)
                .build();
        this.chavePublicaPath = chavePublicaPath;
        this.usuariosPath = usuariosPath;
    }

    public ChavePublicaResponse buscarChavePublica() {
        try {
            log.info("Buscando chave pública na Auth API ({})", chavePublicaPath);
            ChavePublicaResponse resposta = restClient.get()
                    .uri(chavePublicaPath)
                    .retrieve()
                    .body(ChavePublicaResponse.class);
            if (resposta == null || resposta.chave() == null || resposta.chave().isBlank()) {
                throw new IntegracaoExternaException("Auth API", "Auth API respondeu sem chave pública", null);
            }
            return resposta;
        } catch (RestClientException e) {
            throw new IntegracaoExternaException("Auth API",
                    "Não foi possível obter a chave pública da Auth API", e);
        }
    }

    /**
     * Busca um usuário na Auth API repassando o JWT de quem está chamando a Donations API.
     *
     * @return vazio se a Auth API responder 404
     * @throws IntegracaoExternaException se a Auth API estiver fora do ar ou recusar o acesso
     */
    public Optional<UsuarioAuthResponse> buscarUsuario(String username, String token) {
        try {
            log.info("Consultando usuário {} na Auth API", username);
            return Optional.ofNullable(restClient.get()
                    .uri(usuariosPath + "/{username}", username)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .retrieve()
                    .body(UsuarioAuthResponse.class));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (RestClientException e) {
            throw new IntegracaoExternaException("Auth API",
                    "Não foi possível consultar o usuário " + username + " na Auth API", e);
        }
    }

    /**
     * Formato combinado com a Auth API.
     * Exemplo: {"algoritmo": "RS256", "formato": "X.509", "chave": "MIIBIjANBgkq..."}
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ChavePublicaResponse(String algoritmo, String formato, String chave) {
    }

    /** Mesmo formato do UsuarioResponse da Auth API: {"id", "username", "email", "perfil"}. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record UsuarioAuthResponse(Long id, String username, String email, String perfil) {
    }
}
