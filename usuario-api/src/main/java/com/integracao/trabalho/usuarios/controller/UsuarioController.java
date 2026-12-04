package com.integracao.trabalho.usuarios.controller;

import com.integracao.trabalho.usuarios.dto.UsuarioLogadoResponse;
import com.integracao.trabalho.usuarios.security.Publico;
import com.integracao.trabalho.usuarios.security.UsuarioAutenticado;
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

    @Operation(summary = "Quem sou eu: dados lidos do JWT e o que este perfil pode fazer")
    @GetMapping("/me")
    public UsuarioLogadoResponse me(UsuarioAutenticado usuario) {
        List<String> permissoes = switch (usuario.perfil()) {
            case ADMIN -> List.of("Ver quantos seguidores qualquer instituição tem");
            case EMPRESA -> List.of("Ver quantas pessoas seguem a sua instituição");
            case DOADOR -> List.of("Seguir e deixar de seguir instituições",
                    "Receber notificação quando uma instituição seguida publicar uma campanha ou um aviso",
                    "Ver e marcar como lidas as próprias notificações");
        };
        return new UsuarioLogadoResponse(usuario.username(), usuario.id(), usuario.email(), usuario.perfil(),
                usuario.expiraEm(), permissoes);
    }

    @Operation(summary = "Status do serviço (público)")
    @Publico
    @GetMapping("/status")
    public Map<String, Object> status() {
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("servico", "usuario-api");
        status.put("status", "UP");
        status.put("horario", Instant.now());
        return status;
    }
}
