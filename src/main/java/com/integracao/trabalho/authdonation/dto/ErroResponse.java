package com.integracao.trabalho.authdonation.dto;

import java.time.Instant;
import java.util.List;

public record ErroResponse(Instant timestamp, int status, String erro, String mensagem, List<String> detalhes) {

    public static ErroResponse de(int status, String erro, String mensagem) {
        return new ErroResponse(Instant.now(), status, erro, mensagem, List.of());
    }

    public static ErroResponse de(int status, String erro, String mensagem, List<String> detalhes) {
        return new ErroResponse(Instant.now(), status, erro, mensagem, detalhes);
    }
}
