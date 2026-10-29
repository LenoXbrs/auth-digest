package com.integracao.trabalho.donations.controller;

import com.integracao.trabalho.donations.dto.DoacaoRequest;
import com.integracao.trabalho.donations.dto.DoacaoResponse;
import com.integracao.trabalho.donations.security.PerfisPermitidos;
import com.integracao.trabalho.donations.security.TipoPerfil;
import com.integracao.trabalho.donations.security.UsuarioAutenticado;
import com.integracao.trabalho.donations.service.DoacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Doações")
@RestController
@RequestMapping("/doacoes")
public class DoacaoController {

    private final DoacaoService doacaoService;

    public DoacaoController(DoacaoService doacaoService) {
        this.doacaoService = doacaoService;
    }

    @Operation(summary = "Promete doar uma quantidade de um item pedido (DOADOR)")
    @PerfisPermitidos(TipoPerfil.DOADOR)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DoacaoResponse doar(@Valid @RequestBody DoacaoRequest request, UsuarioAutenticado usuario) {
        return doacaoService.doar(request, usuario);
    }

    @Operation(summary = "Histórico de doações do usuário logado (DOADOR)")
    @PerfisPermitidos(TipoPerfil.DOADOR)
    @GetMapping("/minhas")
    public List<DoacaoResponse> minhas(UsuarioAutenticado usuario) {
        return doacaoService.minhas(usuario);
    }

    @Operation(summary = "Todas as doações, com nome e telefone de todos os doadores (ADMIN)")
    @PerfisPermitidos(TipoPerfil.ADMIN)
    @GetMapping
    public List<DoacaoResponse> todas(UsuarioAutenticado usuario) {
        return doacaoService.todas(usuario);
    }

    @Operation(summary = "Detalha uma doação (doador, empresa responsável ou ADMIN)")
    @GetMapping("/{id}")
    public DoacaoResponse detalhar(@PathVariable Long id, UsuarioAutenticado usuario) {
        return doacaoService.detalhar(id, usuario);
    }

    @Operation(summary = "Confirma que os itens foram entregues no local (EMPRESA responsável ou ADMIN)")
    @PerfisPermitidos({TipoPerfil.EMPRESA, TipoPerfil.ADMIN})
    @PatchMapping("/{id}/entregue")
    public DoacaoResponse marcarEntregue(@PathVariable Long id, UsuarioAutenticado usuario) {
        return doacaoService.marcarEntregue(id, usuario);
    }

    @Operation(summary = "Cancela uma doação ainda não entregue (o próprio DOADOR ou ADMIN)")
    @PerfisPermitidos({TipoPerfil.DOADOR, TipoPerfil.ADMIN})
    @PatchMapping("/{id}/cancelar")
    public DoacaoResponse cancelar(@PathVariable Long id, UsuarioAutenticado usuario) {
        return doacaoService.cancelar(id, usuario);
    }
}
