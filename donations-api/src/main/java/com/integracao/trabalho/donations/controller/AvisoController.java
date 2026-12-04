package com.integracao.trabalho.donations.controller;

import com.integracao.trabalho.donations.dto.AvisoRequest;
import com.integracao.trabalho.donations.dto.AvisoResponse;
import com.integracao.trabalho.donations.security.PerfisPermitidos;
import com.integracao.trabalho.donations.security.TipoPerfil;
import com.integracao.trabalho.donations.security.UsuarioAutenticado;
import com.integracao.trabalho.donations.service.AvisoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Avisos", description = "A instituição avisa os seguidores do que está precisando")
@RestController
public class AvisoController {

    private final AvisoService avisoService;

    public AvisoController(AvisoService avisoService) {
        this.avisoService = avisoService;
    }

    @Operation(summary = "Envia um aviso a todos os seguidores da instituição (EMPRESA)",
            description = "Publica no RabbitMQ com a routing key empresa.{id}.aviso. "
                    + "A API Usuário cria uma notificação para cada seguidor.")
    @PerfisPermitidos(TipoPerfil.EMPRESA)
    @PostMapping("/avisos")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public AvisoResponse publicar(@Valid @RequestBody AvisoRequest request, UsuarioAutenticado usuario) {
        return avisoService.publicar(request, usuario);
    }
}
