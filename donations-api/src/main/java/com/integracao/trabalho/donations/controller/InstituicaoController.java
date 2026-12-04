package com.integracao.trabalho.donations.controller;

import com.integracao.trabalho.donations.dto.InstituicaoProximaResponse;
import com.integracao.trabalho.donations.dto.InstituicaoRequest;
import com.integracao.trabalho.donations.dto.InstituicaoResponse;
import com.integracao.trabalho.donations.security.PerfisPermitidos;
import com.integracao.trabalho.donations.security.Publico;
import com.integracao.trabalho.donations.security.TipoPerfil;
import com.integracao.trabalho.donations.security.UsuarioAutenticado;
import com.integracao.trabalho.donations.service.InstituicaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Instituições", description = "Dados e endereço cadastrados pela própria instituição")
@RestController
@RequestMapping("/instituicoes")
public class InstituicaoController {

    private final InstituicaoService instituicaoService;

    public InstituicaoController(InstituicaoService instituicaoService) {
        this.instituicaoService = instituicaoService;
    }

    @Operation(summary = "Cadastra ou atualiza os dados e o endereço da própria instituição (EMPRESA)")
    @PerfisPermitidos(TipoPerfil.EMPRESA)
    @PutMapping("/minha")
    public InstituicaoResponse salvarMinha(@Valid @RequestBody InstituicaoRequest request,
                                           UsuarioAutenticado usuario) {
        return instituicaoService.salvarMinha(request, usuario);
    }

    @Operation(summary = "Dados da própria instituição (EMPRESA)")
    @PerfisPermitidos(TipoPerfil.EMPRESA)
    @GetMapping("/minha")
    public InstituicaoResponse minha(UsuarioAutenticado usuario) {
        return instituicaoService.buscar(usuario.username());
    }

    @Operation(summary = "Instituições num raio a partir de uma localização, mais perto primeiro (público)",
            description = "Usa as coordenadas obtidas no Google Geocoding quando a instituição salvou o endereço. "
                    + "Raio máximo de 50 km, até 50 resultados.")
    @Publico
    @GetMapping("/proximas")
    public List<InstituicaoProximaResponse> proximas(@RequestParam double lat, @RequestParam double lng,
                                                     @RequestParam(defaultValue = "5") double raioKm) {
        return instituicaoService.proximas(lat, lng, raioKm);
    }

    @Operation(summary = "Dados e endereço de uma instituição (público)")
    @Publico
    @GetMapping("/{username}")
    public InstituicaoResponse buscar(@PathVariable String username) {
        return instituicaoService.buscar(username);
    }
}
