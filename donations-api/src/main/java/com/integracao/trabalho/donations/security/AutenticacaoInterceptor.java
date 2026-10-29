package com.integracao.trabalho.donations.security;

import com.integracao.trabalho.donations.exception.ApiException;
import com.integracao.trabalho.donations.exception.NaoAutenticadoException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Roda antes de todo endpoint:
 * 1. Lê "Authorization: Bearer &lt;jwt&gt;" e valida o token (401 se ausente/ inválido/ expirado).
 * 2. Aplica rate limiting por usuário (429).
 * 3. Pergunta à Auth API se a sessão continua aberta (401 depois de um logout).
 * 4. Confere @PerfisPermitidos (403 se o perfil não puder acessar).
 * Exceções lançadas aqui são convertidas em JSON pelo GlobalExceptionHandler.
 */
@Component
public class AutenticacaoInterceptor implements HandlerInterceptor {

    public static final String ATRIBUTO_USUARIO = "usuarioAutenticado";
    private static final String PREFIXO = "Bearer ";

    private final JwtValidador jwtValidador;
    private final RateLimiter rateLimiter;
    private final VerificadorSessao verificadorSessao;

    public AutenticacaoInterceptor(JwtValidador jwtValidador, RateLimiter rateLimiter,
                                   VerificadorSessao verificadorSessao) {
        this.jwtValidador = jwtValidador;
        this.rateLimiter = rateLimiter;
        this.verificadorSessao = verificadorSessao;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod metodo) || ehPublico(metodo)) {
            return true;
        }

        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authorization == null || authorization.isBlank()) {
            rateLimiter.registrar("ip:" + request.getRemoteAddr());
            throw new NaoAutenticadoException("invalid_request",
                    "Envie o JWT obtido no login Digest da Auth API no cabeçalho Authorization: Bearer <token>");
        }
        if (!authorization.regionMatches(true, 0, PREFIXO, 0, PREFIXO.length())) {
            rateLimiter.registrar("ip:" + request.getRemoteAddr());
            throw new NaoAutenticadoException("invalid_request", "Formato esperado: Authorization: Bearer <token>");
        }

        UsuarioAutenticado usuario;
        try {
            usuario = jwtValidador.validar(authorization.substring(PREFIXO.length()).trim());
        } catch (NaoAutenticadoException e) {
            rateLimiter.registrar("ip:" + request.getRemoteAddr());
            throw e;
        }

        rateLimiter.registrar("user:" + usuario.username());
        verificadorSessao.verificar(usuario);
        request.setAttribute(ATRIBUTO_USUARIO, usuario);

        PerfisPermitidos permitidos = buscarAnotacao(metodo, PerfisPermitidos.class);
        if (permitidos != null && Arrays.stream(permitidos.value()).noneMatch(usuario::is)) {
            String esperados = Arrays.stream(permitidos.value()).map(Enum::name).collect(Collectors.joining(", "));
            throw ApiException.proibido("Perfil " + usuario.perfil() + " não tem permissão para este recurso. "
                    + "Perfis permitidos: " + esperados);
        }
        return true;
    }

    private static boolean ehPublico(HandlerMethod metodo) {
        return buscarAnotacao(metodo, Publico.class) != null;
    }

    private static <A extends java.lang.annotation.Annotation> A buscarAnotacao(HandlerMethod metodo, Class<A> tipo) {
        A noMetodo = AnnotatedElementUtils.findMergedAnnotation(metodo.getMethod(), tipo);
        return noMetodo != null ? noMetodo : AnnotatedElementUtils.findMergedAnnotation(metodo.getBeanType(), tipo);
    }
}
