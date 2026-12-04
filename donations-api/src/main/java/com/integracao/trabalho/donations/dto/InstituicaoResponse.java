package com.integracao.trabalho.donations.dto;

import com.integracao.trabalho.donations.model.Instituicao;
import com.integracao.trabalho.donations.service.Telefone;

import java.time.LocalDateTime;

public record InstituicaoResponse(
        String username,
        String nome,
        String cnpj,
        String telefone,
        Endereco endereco,
        String enderecoCompleto,
        String horarioAtendimento,
        Double latitude,
        Double longitude,
        String mapsUrl,
        LocalDateTime atualizadoEm) {

    public record Endereco(String cep, String logradouro, String numero, String complemento, String bairro,
                           String cidade, String uf) {
    }

    public static InstituicaoResponse de(Instituicao i) {
        String cep = i.getCep().substring(0, 5) + "-" + i.getCep().substring(5);
        return new InstituicaoResponse(i.getUsername(), i.getNome(), formatarCnpj(i.getCnpj()),
                i.getTelefone() == null ? null : Telefone.formatar(i.getTelefone()),
                new Endereco(cep, i.getLogradouro(), i.getNumero(), i.getComplemento(), i.getBairro(), i.getCidade(),
                        i.getUf()),
                i.enderecoCompleto(), i.getHorarioAtendimento(), i.getLatitude(), i.getLongitude(), i.mapsUrl(),
                i.getAtualizadoEm());
    }

    private static String formatarCnpj(String d) {
        if (d == null) {
            return null;
        }
        return d.substring(0, 2) + "." + d.substring(2, 5) + "." + d.substring(5, 8) + "/" + d.substring(8, 12)
                + "-" + d.substring(12);
    }
}
