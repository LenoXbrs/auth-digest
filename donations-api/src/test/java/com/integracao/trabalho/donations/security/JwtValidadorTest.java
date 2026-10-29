package com.integracao.trabalho.donations.security;

import com.integracao.trabalho.donations.exception.NaoAutenticadoException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtValidadorTest {

    private final JwtValidador validador = TokensDeTeste.validador();

    @Test
    void aceitaTokenAssinadoPelaAuthApi() {
        UsuarioAutenticado usuario = validador.validar(TokensDeTeste.token("maria.souza", "DOADOR"));

        assertThat(usuario.username()).isEqualTo("maria.souza");
        assertThat(usuario.perfil()).isEqualTo(TipoPerfil.DOADOR);
        assertThat(usuario.id()).isEqualTo(7L);
        assertThat(usuario.email()).isEqualTo("maria.souza@exemplo.com");
    }

    @Test
    void recusaTokenExpirado() {
        String token = TokensDeTeste.token("maria.souza", "DOADOR", "auth-api",
                Instant.now().minus(10, ChronoUnit.MINUTES), TokensDeTeste.SEGREDO_AUTH_API);

        assertThatThrownBy(() -> validador.validar(token))
                .isInstanceOf(NaoAutenticadoException.class)
                .hasMessageContaining("expirado");
    }

    @Test
    void recusaTokenAssinadoComOutroSegredo() {
        String token = TokensDeTeste.token("hacker", "ADMIN", "auth-api",
                Instant.now().plus(10, ChronoUnit.MINUTES), TokensDeTeste.OUTRO_SEGREDO);

        assertThatThrownBy(() -> validador.validar(token))
                .isInstanceOf(NaoAutenticadoException.class)
                .hasMessageContaining("Assinatura");
    }

    @Test
    void recusaTokenDeOutroEmissor() {
        String token = TokensDeTeste.token("maria.souza", "DOADOR", "outro-sistema",
                Instant.now().plus(10, ChronoUnit.MINUTES), TokensDeTeste.SEGREDO_AUTH_API);

        assertThatThrownBy(() -> validador.validar(token)).isInstanceOf(NaoAutenticadoException.class);
    }

    @Test
    void recusaTokenSemPerfil() {
        String token = TokensDeTeste.token("maria.souza", null);

        assertThatThrownBy(() -> validador.validar(token))
                .isInstanceOf(NaoAutenticadoException.class)
                .hasMessageContaining("perfil");
    }

    @Test
    void recusaTextoQueNaoEJwt() {
        assertThatThrownBy(() -> validador.validar("nao-sou-um-jwt"))
                .isInstanceOf(NaoAutenticadoException.class);
    }
}
