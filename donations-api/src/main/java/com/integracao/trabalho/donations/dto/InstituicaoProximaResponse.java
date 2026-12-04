package com.integracao.trabalho.donations.dto;

import com.integracao.trabalho.donations.model.Instituicao;

public record InstituicaoProximaResponse(
        String username,
        String nome,
        String enderecoCompleto,
        String horarioAtendimento,
        double distanciaKm,
        Double latitude,
        Double longitude,
        String mapsUrl) {

    public static InstituicaoProximaResponse de(Instituicao i, double distanciaKm) {
        return new InstituicaoProximaResponse(i.getUsername(), i.getNome(), i.enderecoCompleto(),
                i.getHorarioAtendimento(), distanciaKm, i.getLatitude(), i.getLongitude(), i.mapsUrl());
    }
}
