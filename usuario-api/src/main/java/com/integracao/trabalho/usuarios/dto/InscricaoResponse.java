package com.integracao.trabalho.usuarios.dto;

import com.integracao.trabalho.usuarios.model.Inscricao;

import java.time.LocalDateTime;

/** Uma instituição que o doador segue. */
public record InscricaoResponse(Long id, String empresaUsername, LocalDateTime seguindoDesde) {

    public static InscricaoResponse de(Inscricao inscricao) {
        return new InscricaoResponse(inscricao.getId(), inscricao.getEmpresaUsername(), inscricao.getCriadaEm());
    }
}
