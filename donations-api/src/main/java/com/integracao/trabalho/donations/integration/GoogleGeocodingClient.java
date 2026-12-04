package com.integracao.trabalho.donations.integration;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.DefaultUriBuilderFactory;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

@Component
public class GoogleGeocodingClient {

    private static final Logger log = LoggerFactory.getLogger(GoogleGeocodingClient.class);

    private final RestClient restClient;
    private final String url;
    private final String chave;

    public GoogleGeocodingClient(@Value("${google.maps.geocoding-url}") String url,
                                 @Value("${google.maps.api-key:}") String chave,
                                 @Value("${integracao.timeout-ms}") long timeoutMs) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(timeoutMs));
        factory.setReadTimeout(Duration.ofMillis(timeoutMs));
        DefaultUriBuilderFactory uris = new DefaultUriBuilderFactory();
        uris.setEncodingMode(DefaultUriBuilderFactory.EncodingMode.TEMPLATE_AND_VALUES);
        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .uriBuilderFactory(uris)
                .build();
        this.url = url;
        this.chave = chave == null ? "" : chave.trim();
    }

    public boolean habilitado() {
        return !chave.isEmpty();
    }

    public Optional<Coordenadas> geocodificar(String endereco) {
        if (!habilitado()) {
            log.debug("GOOGLE_MAPS_API_KEY não configurada: endereço salvo sem coordenadas");
            return Optional.empty();
        }
        try {
            RespostaGoogle resposta = restClient.get()
                    .uri(url + "?address={endereco}&key={chave}&region=br&language=pt-BR", endereco, chave)
                    .retrieve()
                    .body(RespostaGoogle.class);
            return interpretar(resposta, endereco);
        } catch (RestClientException e) {
            log.warn("Google Geocoding indisponível ao geocodificar '{}': {}", endereco, e.getMessage());
            return Optional.empty();
        }
    }

    static Optional<Coordenadas> interpretar(RespostaGoogle resposta, String endereco) {
        if (resposta == null || !"OK".equals(resposta.status()) || resposta.results() == null
                || resposta.results().isEmpty()) {
            String status = resposta == null ? "sem resposta" : resposta.status();
            String detalhe = resposta == null || resposta.errorMessage() == null ? "" : " (" + resposta.errorMessage() + ")";
            log.warn("Google Geocoding não encontrou '{}': {}{}", endereco, status, detalhe);
            return Optional.empty();
        }
        Resultado primeiro = resposta.results().get(0);
        if (primeiro.geometry() == null || primeiro.geometry().location() == null
                || primeiro.geometry().location().lat() == null || primeiro.geometry().location().lng() == null) {
            return Optional.empty();
        }
        if (Boolean.TRUE.equals(primeiro.partialMatch())) {
            log.info("Google Geocoding achou só uma correspondência parcial para '{}'", endereco);
        }
        Local local = primeiro.geometry().location();
        return Optional.of(new Coordenadas(local.lat(), local.lng()));
    }

    public record Coordenadas(double latitude, double longitude) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record RespostaGoogle(String status, List<Resultado> results,
                          @JsonProperty("error_message") String errorMessage) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Resultado(Geometria geometry, @JsonProperty("partial_match") Boolean partialMatch) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Geometria(Local location) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Local(Double lat, Double lng) {
    }
}
