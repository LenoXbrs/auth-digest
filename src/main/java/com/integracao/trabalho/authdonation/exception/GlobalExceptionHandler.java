package com.integracao.trabalho.authdonation.exception;

import com.integracao.trabalho.authdonation.dto.ErroResponse;
import com.integracao.trabalho.authdonation.service.DigestService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private final DigestService digestService;

    public GlobalExceptionHandler(DigestService digestService) {
        this.digestService = digestService;
    }

    /** Toda falha Digest devolve 401 com um novo desafio, como exige a RFC 7616. */
    @ExceptionHandler(AutenticacaoDigestException.class)
    public ResponseEntity<ErroResponse> autenticacaoDigest(AutenticacaoDigestException e) {
        HttpStatus status = HttpStatus.UNAUTHORIZED;
        return ResponseEntity.status(status)
                .header(HttpHeaders.WWW_AUTHENTICATE, digestService.criarDesafio(e.isStale()))
                .body(ErroResponse.de(status.value(), status.getReasonPhrase(), e.getMessage()));
    }

    @ExceptionHandler(RegraNegocioException.class)
    public ResponseEntity<ErroResponse> regraNegocio(RegraNegocioException e) {
        HttpStatus status = e.getStatus();
        return ResponseEntity.status(status)
                .body(ErroResponse.de(status.value(), status.getReasonPhrase(), e.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErroResponse> validacao(MethodArgumentNotValidException e) {
        HttpStatus status = HttpStatus.BAD_REQUEST;
        List<String> detalhes = e.getBindingResult().getFieldErrors().stream()
                .map(erro -> erro.getField() + ": " + erro.getDefaultMessage())
                .toList();
        return ResponseEntity.status(status)
                .body(ErroResponse.de(status.value(), status.getReasonPhrase(), "Dados inválidos", detalhes));
    }
}
