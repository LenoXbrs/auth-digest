package com.integracao.trabalho.authdonation.controller;

import com.integracao.trabalho.authdonation.dto.RegistroUsuarioRequest;
import com.integracao.trabalho.authdonation.dto.TokenResponse;
import com.integracao.trabalho.authdonation.dto.UsuarioResponse;
import com.integracao.trabalho.authdonation.model.Usuario;
import com.integracao.trabalho.authdonation.service.DigestService;
import com.integracao.trabalho.authdonation.service.JwtService;
import com.integracao.trabalho.authdonation.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Autenticação")
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final DigestService digestService;
    private final JwtService jwtService;
    private final UsuarioService usuarioService;

    public AuthController(DigestService digestService, JwtService jwtService, UsuarioService usuarioService) {
        this.digestService = digestService;
        this.jwtService = jwtService;
        this.usuarioService = usuarioService;
    }



    private static String uriDaRequisicao(HttpServletRequest request) {
        String query = request.getQueryString();
        return query == null ? request.getRequestURI() : request.getRequestURI() + "?" + query;
    }
}
