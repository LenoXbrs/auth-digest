package com.integracao.trabalho.donations.integration;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class GoogleGeocodingClientTest {

    private HttpServer google;
    private final AtomicReference<String> consultaRecebida = new AtomicReference<>();
    private volatile String respostaJson;
    private volatile int status = 200;

    @BeforeEach
    void subirGoogleFalso() throws IOException {
        google = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        google.createContext("/geocode/json", troca -> {
            consultaRecebida.set(troca.getRequestURI().getRawQuery());
            byte[] corpo = respostaJson.getBytes(StandardCharsets.UTF_8);
            troca.getResponseHeaders().add("Content-Type", "application/json");
            troca.sendResponseHeaders(status, corpo.length);
            try (OutputStream saida = troca.getResponseBody()) {
                saida.write(corpo);
            }
        });
        google.start();
    }

    @AfterEach
    void derrubar() {
        google.stop(0);
    }

    private GoogleGeocodingClient cliente(String chave) {
        return new GoogleGeocodingClient("http://127.0.0.1:" + google.getAddress().getPort() + "/geocode/json",
                chave, 2000);
    }

    @Test
    void devolveAsCoordenadasDoPrimeiroResultado() {
        respostaJson = """
                {"status": "OK", "results": [
                  {"geometry": {"location": {"lat": -3.7275, "lng": -38.5275}}, "partial_match": false},
                  {"geometry": {"location": {"lat": 1, "lng": 1}}}]}
                """;

        var coordenadas = cliente("chave-teste").geocodificar("Rua das Flores, 120 & Cia, Centro, Fortaleza-CE");

        assertThat(coordenadas).contains(new GoogleGeocodingClient.Coordenadas(-3.7275, -38.5275));
        String consulta = URLDecoder.decode(consultaRecebida.get(), StandardCharsets.UTF_8);
        assertThat(consulta).contains("address=Rua das Flores, 120 & Cia, Centro, Fortaleza-CE&key=chave-teste");
        assertThat(consultaRecebida.get()).contains("%26").contains("region=br");
    }

    @Test
    void enderecoNaoEncontradoDevolveVazio() {
        respostaJson = """
                {"status": "ZERO_RESULTS", "results": []}
                """;

        assertThat(cliente("chave-teste").geocodificar("Rua que não existe")).isEmpty();
    }

    @Test
    void chaveRecusadaPeloGoogleDevolveVazio() {
        respostaJson = """
                {"status": "REQUEST_DENIED", "results": [], "error_message": "The provided API key is invalid."}
                """;

        assertThat(cliente("chave-invalida").geocodificar("Rua das Flores")).isEmpty();
    }

    @Test
    void erroHttpDoGoogleNaoDerrubaOCadastro() {
        status = 500;
        respostaJson = "{}";

        assertThat(cliente("chave-teste").geocodificar("Rua das Flores")).isEmpty();
    }

    @Test
    void semChaveNemChamaOGoogle() {
        respostaJson = "{}";

        assertThat(cliente(" ").geocodificar("Rua das Flores")).isEmpty();
        assertThat(consultaRecebida.get()).isNull();
    }
}
