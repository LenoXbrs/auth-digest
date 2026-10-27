package com.integracao.trabalho.donations.dto;

/**
 * Empresa responsável pela campanha. Username vem do banco local; e-mail e perfil vêm da Auth API.
 * Se a Auth API estiver fora do ar, só o username aparece e "fonte" indica isso.
 */
public record ResponsavelResponse(String username, String email, String perfil, String fonte) {

    public static ResponsavelResponse daAuthApi(String username, String email, String perfil) {
        return new ResponsavelResponse(username, email, perfil, "Auth API");
    }

    public static ResponsavelResponse indisponivel(String username) {
        return new ResponsavelResponse(username, null, null, "Auth API indisponível");
    }
}
