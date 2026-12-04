package com.integracao.trabalho.usuarios.controller;

import com.integracao.trabalho.usuarios.dto.NotificacaoResponse;
import com.integracao.trabalho.usuarios.security.PerfisPermitidos;
import com.integracao.trabalho.usuarios.security.TipoPerfil;
import com.integracao.trabalho.usuarios.security.UsuarioAutenticado;
import com.integracao.trabalho.usuarios.service.NotificacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "Notificações", description = "Campanhas e avisos das instituições que o doador segue")
@RestController
@RequestMapping("/notificacoes")
@PerfisPermitidos(TipoPerfil.DOADOR)
public class NotificacaoController {

    private final NotificacaoService notificacaoService;

    public NotificacaoController(NotificacaoService notificacaoService) {
        this.notificacaoService = notificacaoService;
    }

    @Operation(summary = "Minhas notificações, mais recentes primeiro (até 100) (DOADOR)")
    @GetMapping
    public List<NotificacaoResponse> minhas(@RequestParam(defaultValue = "false") boolean naoLidas,
                                            UsuarioAutenticado usuario) {
        return notificacaoService.minhas(usuario, naoLidas);
    }

    @Operation(summary = "Quantas notificações não lidas (o número do sininho) (DOADOR)")
    @GetMapping("/nao-lidas")
    public Map<String, Long> naoLidas(UsuarioAutenticado usuario) {
        return Map.of("naoLidas", notificacaoService.contarNaoLidas(usuario));
    }

    @Operation(summary = "Marca uma notificação como lida (DOADOR)")
    @PatchMapping("/{id}/lida")
    public NotificacaoResponse marcarComoLida(@PathVariable Long id, UsuarioAutenticado usuario) {
        return notificacaoService.marcarComoLida(id, usuario);
    }

    @Operation(summary = "Marca todas as notificações como lidas (DOADOR)")
    @PatchMapping("/lidas")
    public Map<String, Integer> marcarTodasComoLidas(UsuarioAutenticado usuario) {
        return Map.of("marcadas", notificacaoService.marcarTodasComoLidas(usuario));
    }
}
