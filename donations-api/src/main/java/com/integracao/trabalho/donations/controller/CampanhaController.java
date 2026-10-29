package com.integracao.trabalho.donations.controller;

import com.integracao.trabalho.donations.dto.CampanhaAtualizacaoRequest;
import com.integracao.trabalho.donations.dto.CampanhaRequest;
import com.integracao.trabalho.donations.dto.CampanhaResponse;
import com.integracao.trabalho.donations.dto.DoacaoResponse;
import com.integracao.trabalho.donations.dto.ItemRequest;
import com.integracao.trabalho.donations.model.CategoriaCampanha;
import com.integracao.trabalho.donations.model.StatusCampanha;
import com.integracao.trabalho.donations.security.PerfisPermitidos;
import com.integracao.trabalho.donations.security.TipoPerfil;
import com.integracao.trabalho.donations.security.UsuarioAutenticado;
import com.integracao.trabalho.donations.service.CampanhaService;
import com.integracao.trabalho.donations.service.DoacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Campanhas")
@RestController
@RequestMapping("/campanhas")
public class CampanhaController {

    private final CampanhaService campanhaService;
    private final DoacaoService doacaoService;

    public CampanhaController(CampanhaService campanhaService, DoacaoService doacaoService) {
        this.campanhaService = campanhaService;
        this.doacaoService = doacaoService;
    }

    @Operation(summary = "Lista campanhas com itens e progresso (qualquer usuário autenticado)")
    @GetMapping
    public List<CampanhaResponse> listar(@RequestParam(required = false) StatusCampanha status,
                                         @RequestParam(required = false) CategoriaCampanha categoria,
                                         UsuarioAutenticado usuario) {
        return campanhaService.listar(status, categoria, usuario);
    }

    @Operation(summary = "Detalha uma campanha: itens, progresso e responsável (dados da Auth API)")
    @GetMapping("/{id}")
    public CampanhaResponse detalhar(@PathVariable Long id, UsuarioAutenticado usuario) {
        return campanhaService.detalhar(id, usuario);
    }

    @Operation(summary = "Cria campanha com a lista de itens pedidos (EMPRESA)")
    @PerfisPermitidos(TipoPerfil.EMPRESA)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CampanhaResponse criar(@Valid @RequestBody CampanhaRequest request, UsuarioAutenticado usuario) {
        return campanhaService.criar(request, usuario);
    }

    @Operation(summary = "Edita os dados da campanha (EMPRESA responsável ou ADMIN)")
    @PerfisPermitidos({TipoPerfil.EMPRESA, TipoPerfil.ADMIN})
    @PutMapping("/{id}")
    public CampanhaResponse atualizar(@PathVariable Long id, @Valid @RequestBody CampanhaAtualizacaoRequest request,
                                      UsuarioAutenticado usuario) {
        return campanhaService.atualizar(id, request, usuario);
    }

    @Operation(summary = "Exclui campanha sem doações (ADMIN)")
    @PerfisPermitidos(TipoPerfil.ADMIN)
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id) {
        campanhaService.excluir(id);
    }

    @Operation(summary = "Adiciona um item pedido (EMPRESA responsável ou ADMIN)")
    @PerfisPermitidos({TipoPerfil.EMPRESA, TipoPerfil.ADMIN})
    @PostMapping("/{id}/itens")
    @ResponseStatus(HttpStatus.CREATED)
    public CampanhaResponse adicionarItem(@PathVariable Long id, @Valid @RequestBody ItemRequest request,
                                          UsuarioAutenticado usuario) {
        return campanhaService.adicionarItem(id, request, usuario);
    }

    @Operation(summary = "Remove um item sem doações (EMPRESA responsável ou ADMIN)")
    @PerfisPermitidos({TipoPerfil.EMPRESA, TipoPerfil.ADMIN})
    @DeleteMapping("/{id}/itens/{itemId}")
    public CampanhaResponse removerItem(@PathVariable Long id, @PathVariable Long itemId,
                                        UsuarioAutenticado usuario) {
        return campanhaService.removerItem(id, itemId, usuario);
    }

    @Operation(summary = "Doações recebidas pela campanha (EMPRESA responsável ou ADMIN)")
    @PerfisPermitidos({TipoPerfil.EMPRESA, TipoPerfil.ADMIN})
    @GetMapping("/{id}/doacoes")
    public List<DoacaoResponse> doacoes(@PathVariable Long id, UsuarioAutenticado usuario) {
        return doacaoService.daCampanha(id, usuario);
    }
}
