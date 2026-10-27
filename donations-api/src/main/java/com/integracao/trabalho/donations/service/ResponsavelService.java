package com.integracao.trabalho.donations.service;

import com.integracao.trabalho.donations.dto.ResponsavelResponse;
import com.integracao.trabalho.donations.exception.IntegracaoExternaException;
import com.integracao.trabalho.donations.integration.AuthApiClient;
import com.integracao.trabalho.donations.integration.AuthApiClient.UsuarioAuthResponse;
import com.integracao.trabalho.donations.security.UsuarioAutenticado;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Busca na Auth API os dados da empresa responsável por uma campanha (requisição externa nº 2).
 * Guarda o resultado em cache por alguns minutos para não consultar a Auth API a cada listagem.
 * Se a Auth API falhar, a campanha continua sendo exibida, só sem o e-mail do responsável.
 */
@Service
public class ResponsavelService {

    private static final Logger log = LoggerFactory.getLogger(ResponsavelService.class);

    private final AuthApiClient authApiClient;
    private final Duration validadeCache;
    private final Map<String, EntradaCache> cache = new ConcurrentHashMap<>();

    public ResponsavelService(AuthApiClient authApiClient,
                              @Value("${auth.api.cache-usuario-segundos}") long segundosCache) {
        this.authApiClient = authApiClient;
        this.validadeCache = Duration.ofSeconds(segundosCache);
    }

    public ResponsavelResponse buscar(String username, UsuarioAutenticado quemPergunta) {
        EntradaCache emCache = cache.get(username);
        if (emCache != null && Instant.now().isBefore(emCache.expiraEm())) {
            return emCache.responsavel();
        }
        try {
            Optional<UsuarioAuthResponse> usuario = authApiClient.buscarUsuario(username, quemPergunta.token());
            ResponsavelResponse responsavel = usuario
                    .map(u -> ResponsavelResponse.daAuthApi(u.username(), u.email(), u.perfil()))
                    .orElseGet(() -> new ResponsavelResponse(username, null, null, "Não cadastrado na Auth API"));
            cache.put(username, new EntradaCache(responsavel, Instant.now().plus(validadeCache)));
            return responsavel;
        } catch (IntegracaoExternaException e) {
            log.warn("{}", e.getMessage());
            return ResponsavelResponse.indisponivel(username);
        }
    }

    private record EntradaCache(ResponsavelResponse responsavel, Instant expiraEm) {
    }
}
