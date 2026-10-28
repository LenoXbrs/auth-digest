package com.integracao.trabalho.donations.security;

import com.integracao.trabalho.donations.exception.ApiException;
import com.integracao.trabalho.donations.exception.LimiteRequisicoesException;
import com.integracao.trabalho.donations.exception.NaoAutenticadoException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AutenticacaoInterceptorTest {

    /** Controller falso só para ter métodos com as anotações. */
    static class ControllerFalso {

        @PerfisPermitidos(TipoPerfil.ADMIN)
        public void soAdmin() {
        }

        public void qualquerAutenticado() {
        }

        @Publico
        public void publico() {
        }
    }

    /** Sessão sempre aberta: simula a Auth API respondendo 200 em /auth/sessao. */
    private static final VerificadorSessao SESSAO_ABERTA = usuario -> {
    };

    private AutenticacaoInterceptor interceptor(int limitePorMinuto) {
        return new AutenticacaoInterceptor(TokensDeTeste.validador(), new RateLimiter(limitePorMinuto), SESSAO_ABERTA);
    }

    private static HandlerMethod metodo(String nome) throws NoSuchMethodException {
        return new HandlerMethod(new ControllerFalso(), ControllerFalso.class.getMethod(nome));
    }

    private static MockHttpServletRequest comToken(String token) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);
        return request;
    }

    @Test
    void semTokenDa401() {
        assertThatThrownBy(() -> interceptor(60).preHandle(new MockHttpServletRequest(),
                new MockHttpServletResponse(), metodo("qualquerAutenticado")))
                .isInstanceOf(NaoAutenticadoException.class);
    }

    @Test
    void perfilErradoDa403() {
        MockHttpServletRequest request = comToken(TokensDeTeste.token("maria.souza", "DOADOR"));

        assertThatThrownBy(() -> interceptor(60).preHandle(request, new MockHttpServletResponse(), metodo("soAdmin")))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void perfilCertoPassaEGuardaUsuario() throws Exception {
        MockHttpServletRequest request = comToken(TokensDeTeste.token("admin", "ADMIN"));

        assertThat(interceptor(60).preHandle(request, new MockHttpServletResponse(), metodo("soAdmin"))).isTrue();
        UsuarioAutenticado usuario = (UsuarioAutenticado) request.getAttribute(AutenticacaoInterceptor.ATRIBUTO_USUARIO);
        assertThat(usuario.username()).isEqualTo("admin");
    }

    @Test
    void endpointPublicoNaoPedeToken() throws Exception {
        assertThat(interceptor(60).preHandle(new MockHttpServletRequest(), new MockHttpServletResponse(),
                metodo("publico"))).isTrue();
    }

    @Test
    void tokenEncerradoPorLogoutDa401() {
        VerificadorSessao sessaoEncerrada = usuario -> {
            throw new NaoAutenticadoException("invalid_token", "Sessão encerrada");
        };
        AutenticacaoInterceptor interceptor =
                new AutenticacaoInterceptor(TokensDeTeste.validador(), new RateLimiter(60), sessaoEncerrada);
        MockHttpServletRequest request = comToken(TokensDeTeste.token("maria.souza", "DOADOR"));

        assertThatThrownBy(() -> interceptor.preHandle(request, new MockHttpServletResponse(),
                metodo("qualquerAutenticado")))
                .isInstanceOf(NaoAutenticadoException.class)
                .hasMessageContaining("encerrada");
    }

    @Test
    void passarDoLimiteDa429() throws Exception {
        AutenticacaoInterceptor interceptor = interceptor(2);
        String token = TokensDeTeste.token("joao.lima", "DOADOR");
        HandlerMethod handler = metodo("qualquerAutenticado");

        interceptor.preHandle(comToken(token), new MockHttpServletResponse(), handler);
        interceptor.preHandle(comToken(token), new MockHttpServletResponse(), handler);

        assertThatThrownBy(() -> interceptor.preHandle(comToken(token), new MockHttpServletResponse(), handler))
                .isInstanceOf(LimiteRequisicoesException.class);
    }
}
