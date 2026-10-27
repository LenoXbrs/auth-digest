package com.integracao.trabalho.donations.dto;

import java.time.Instant;
import java.util.List;

/** Mesmo formato de erro da Auth API, para o cliente tratar as duas do mesmo jeito. */
public record ErroResponse(Instant timestamp, int status, String erro, String mensagem, List<String> detalhes) {

    public static ErroResponse de(int status, String erro, String mensagem) {
        return new ErroResponse(Instant.now(), status, erro, mensagem, List.of());
    }

    public static ErroResponse de(int status, String erro, String mensagem, List<String> detalhes) {
        return new ErroResponse(Instant.now(), status, erro, mensagem, detalhes);
    }
}
