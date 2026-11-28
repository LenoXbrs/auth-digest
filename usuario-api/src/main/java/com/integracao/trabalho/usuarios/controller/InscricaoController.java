package com.integracao.trabalho.usuarios.controller;

import com.integracao.trabalho.usuarios.dto.InscricaoRequest;
import com.integracao.trabalho.usuarios.dto.InscricaoResponse;
import com.integracao.trabalho.usuarios.dto.SeguidoresResponse;
import com.integracao.trabalho.usuarios.security.PerfisPermitidos;
import com.integracao.trabalho.usuarios.security.TipoPerfil;
import com.integracao.trabalho.usuarios.security.UsuarioAutenticado;
import com.integracao.trabalho.usuarios.service.InscricaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Inscrições", description = "Seguir instituições para ser avisado das campanhas novas")
@RestController
public class InscricaoController {

    private final InscricaoService inscricaoService;

    public InscricaoController(InscricaoService inscricaoService) {
        this.inscricaoService = inscricaoService;
    }

    @Operation(summary = "Seguir uma instituição (DOADOR)")
    @PerfisPermitidos(TipoPerfil.DOADOR)
    @PostMapping("/inscricoes")
    @ResponseStatus(HttpStatus.CREATED)
    public InscricaoResponse seguir(@Valid @RequestBody InscricaoRequest request, UsuarioAutenticado usuario) {
        return inscricaoService.seguir(request, usuario);
    }

    @Operation(summary = "Instituições que eu sigo (DOADOR)")
    @PerfisPermitidos(TipoPerfil.DOADOR)
    @GetMapping("/inscricoes/minhas")
    public List<InscricaoResponse> minhas(UsuarioAutenticado usuario) {
        return inscricaoService.minhas(usuario);
    }

    @Operation(summary = "Deixar de seguir uma instituição (DOADOR)")
    @PerfisPermitidos(TipoPerfil.DOADOR)
    @DeleteMapping("/inscricoes/{empresaUsername}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deixarDeSeguir(@PathVariable String empresaUsername, UsuarioAutenticado usuario) {
        inscricaoService.deixarDeSeguir(empresaUsername, usuario);
    }

    @Operation(summary = "Quantas pessoas seguem a instituição (a própria EMPRESA ou ADMIN)")
    @PerfisPermitidos({TipoPerfil.EMPRESA, TipoPerfil.ADMIN})
    @GetMapping("/empresas/{username}/seguidores")
    public SeguidoresResponse seguidores(@PathVariable String username, UsuarioAutenticado usuario) {
        return inscricaoService.seguidores(username, usuario);
    }
}
