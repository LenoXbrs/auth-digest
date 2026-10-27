package com.integracao.trabalho.donations.controller;

import com.integracao.trabalho.donations.dto.UsuarioLogadoResponse;
import com.integracao.trabalho.donations.security.ChavePublicaProvider;
import com.integracao.trabalho.donations.security.Publico;
import com.integracao.trabalho.donations.security.UsuarioAutenticado;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Tag(name = "Sessão")
@RestController
public class UsuarioController {

    private final ChavePublicaProvider chavePublicaProvider;

    public UsuarioController(ChavePublicaProvider chavePublicaProvider) {
        this.chavePublicaProvider = chavePublicaProvider;
    }

    @Operation(summary = "Quem sou eu: dados lidos do JWT e o que este perfil pode fazer")
    @GetMapping("/me")
    public UsuarioLogadoResponse me(UsuarioAutenticado usuario) {
        List<String> permissoes = switch (usuario.perfil()) {
            case ADMIN -> List.of("Ver todas as doações com nome e telefone dos doadores",
                    "Editar e excluir qualquer campanha", "Confirmar entrega ou cancelar qualquer doação");
            case EMPRESA -> List.of("Criar campanhas e a lista de itens pedidos", "Editar as próprias campanhas",
                    "Ver doações recebidas e confirmar entregas (doações anônimas sem nome e telefone)");
            case DOADOR -> List.of("Prometer doações de itens para campanhas ativas",
                    "Ver o próprio histórico de doações", "Cancelar doações ainda não entregues");
        };
        return new UsuarioLogadoResponse(usuario.username(), usuario.id(), usuario.email(), usuario.perfil(),
                usuario.expiraEm(), permissoes);
    }

    @Operation(summary = "Status do serviço (público)")
    @Publico
    @GetMapping("/status")
    public Map<String, Object> status() {
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("servico", "donations-api");
        status.put("status", "UP");
        status.put("chavePublicaAuthApiCarregada", chavePublicaProvider.carregada());
        status.put("horario", Instant.now());
        return status;
    }
}
