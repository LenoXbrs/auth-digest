package com.integracao.trabalho.authdonation.controller;

import com.integracao.trabalho.authdonation.dto.SessaoResponse;
import com.integracao.trabalho.authdonation.dto.UsuarioResponse;
import com.integracao.trabalho.authdonation.service.SessaoService;
import com.integracao.trabalho.authdonation.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Rotas que usam o JWT emitido no login Digest. */
@Tag(name = "Sessão")
@RestController
@RequestMapping("/auth")
public class SessaoController {

    private final SessaoService sessaoService;
    private final UsuarioService usuarioService;

    public SessaoController(SessaoService sessaoService, UsuarioService usuarioService) {
        this.sessaoService = sessaoService;
        this.usuarioService = usuarioService;
    }

    @Operation(summary = "Logout: encerra o token enviado")
    @ApiResponse(responseCode = "204", description = "Sessão encerrada")
    @ApiResponse(responseCode = "401", description = "Token ausente, inválido, expirado ou já encerrado")
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        sessaoService.encerrar(authorization);
    }

    @Operation(summary = "Confere se o token ainda vale (usado pela Donations API a cada requisição)")
    @ApiResponse(responseCode = "200", description = "Sessão ativa")
    @ApiResponse(responseCode = "401", description = "Token inválido, expirado ou encerrado por logout")
    @GetMapping("/sessao")
    public SessaoResponse sessao(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return SessaoResponse.de(sessaoService.validar(authorization));
    }

    @Operation(summary = "Dados públicos de um usuário (usado pela Donations API para mostrar o responsável)")
    @ApiResponse(responseCode = "200", description = "Usuário encontrado")
    @ApiResponse(responseCode = "401", description = "Token ausente ou inválido")
    @ApiResponse(responseCode = "404", description = "Usuário não existe")
    @GetMapping("/usuarios/{username}")
    public UsuarioResponse usuario(@PathVariable String username,
                                   @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        sessaoService.validar(authorization);
        return usuarioService.buscarPorUsername(username);
    }
}
