package com.integracao.trabalho.donations.security;

import com.integracao.trabalho.donations.exception.LimiteRequisicoesException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rate limiting simples em memória: janela fixa de 1 minuto por chave (username ou IP).
 * Suficiente para uma instância; com várias instâncias o ideal seria guardar os contadores no Redis.
 */
@Component
public class RateLimiter {

    private static final long JANELA_MS = 60_000;

    private final int limitePorMinuto;
    private final Map<String, Janela> janelas = new ConcurrentHashMap<>();

    public RateLimiter(@Value("${rate-limit.requisicoes-por-minuto}") int limitePorMinuto) {
        this.limitePorMinuto = limitePorMinuto;
    }

    public void registrar(String chave) {
        long agora = System.currentTimeMillis();
        long inicioJanela = agora - (agora % JANELA_MS);

        Janela janela = janelas.compute(chave, (k, atual) ->
                atual == null || atual.inicio != inicioJanela ? new Janela(inicioJanela, 1) : atual.incrementar());

        if (janela.contagem > limitePorMinuto) {
            long segundosRestantes = Math.max(1, (inicioJanela + JANELA_MS - agora) / 1000);
            throw new LimiteRequisicoesException(segundosRestantes);
        }

        if (janelas.size() > 10_000) {
            janelas.values().removeIf(j -> j.inicio < inicioJanela);
        }
    }

    private record Janela(long inicio, int contagem) {

        Janela incrementar() {
            return new Janela(inicio, contagem + 1);
        }
    }
}
