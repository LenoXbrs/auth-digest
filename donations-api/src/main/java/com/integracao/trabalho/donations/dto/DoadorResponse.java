package com.integracao.trabalho.donations.dto;

/**
 * Dados do doador. ADMIN e o próprio doador sempre veem tudo; a empresa dona da campanha vê nome e
 * telefone para combinar a entrega, exceto quando a doação é anônima.
 */
public record DoadorResponse(String username, String nome, String telefone) {

    public static DoadorResponse anonimo() {
        return new DoadorResponse(null, "Doador anônimo", null);
    }
}
