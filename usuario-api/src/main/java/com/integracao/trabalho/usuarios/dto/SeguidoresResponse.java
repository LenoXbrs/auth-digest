package com.integracao.trabalho.usuarios.dto;

/** Quantas pessoas recebem os avisos de uma instituição. */
public record SeguidoresResponse(String empresaUsername, long totalSeguidores) {
}
