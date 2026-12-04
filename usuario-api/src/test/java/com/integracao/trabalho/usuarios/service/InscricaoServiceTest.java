package com.integracao.trabalho.usuarios.service;

import com.integracao.trabalho.usuarios.dto.InscricaoRequest;
import com.integracao.trabalho.usuarios.dto.InscricaoResponse;
import com.integracao.trabalho.usuarios.exception.ApiException;
import com.integracao.trabalho.usuarios.integration.AuthApiClient;
import com.integracao.trabalho.usuarios.integration.AuthApiClient.UsuarioAuthResponse;
import com.integracao.trabalho.usuarios.model.Inscricao;
import com.integracao.trabalho.usuarios.repository.InscricaoRepository;
import com.integracao.trabalho.usuarios.security.TipoPerfil;
import com.integracao.trabalho.usuarios.security.UsuarioAutenticado;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Regras de seguir instituições, com o banco e a Auth API simulados. */
class InscricaoServiceTest {

    private InscricaoRepository repository;
    private AuthApiClient authApi;
    private InscricaoService service;

    private static UsuarioAutenticado usuario(String username, TipoPerfil perfil) {
        return new UsuarioAutenticado(username, 1L, username + "@email.exemplo", perfil,
                Instant.now().plusSeconds(900), "token-de-teste");
    }

    private static final UsuarioAutenticado MARIA = usuario("maria.souza", TipoPerfil.DOADOR);

    @BeforeEach
    void preparar() {
        repository = mock(InscricaoRepository.class);
        authApi = mock(AuthApiClient.class);
        service = new InscricaoService(repository, authApi);
        when(repository.saveAndFlush(any(Inscricao.class))).thenAnswer(chamada -> chamada.getArgument(0));
    }

    private static void assertStatus(Throwable erro, HttpStatus esperado) {
        assertThat(erro).isInstanceOf(ApiException.class);
        assertThat(((ApiException) erro).getStatus()).isEqualTo(esperado);
    }

    @Test
    void doadorSegueInstituicaoQueExisteNaAuthApi() {
        when(authApi.buscarUsuario("igreja.sao.jose", "token-de-teste"))
                .thenReturn(Optional.of(new UsuarioAuthResponse(2L, "igreja.sao.jose", "c@igreja", "EMPRESA")));

        InscricaoResponse resposta = service.seguir(new InscricaoRequest(" igreja.sao.jose "), MARIA);

        assertThat(resposta.empresaUsername()).isEqualTo("igreja.sao.jose");
        verify(repository).saveAndFlush(any(Inscricao.class));
    }

    @Test
    void instituicaoInexistenteDa404() {
        when(authApi.buscarUsuario("nao.existe", "token-de-teste")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.seguir(new InscricaoRequest("nao.existe"), MARIA))
                .satisfies(e -> assertStatus(e, HttpStatus.NOT_FOUND));
        verify(repository, never()).saveAndFlush(any(Inscricao.class));
    }

    @Test
    void naoDaParaSeguirOutroDoador() {
        when(authApi.buscarUsuario("joao.lima", "token-de-teste"))
                .thenReturn(Optional.of(new UsuarioAuthResponse(5L, "joao.lima", "j@email", "DOADOR")));

        assertThatThrownBy(() -> service.seguir(new InscricaoRequest("joao.lima"), MARIA))
                .satisfies(e -> assertStatus(e, HttpStatus.UNPROCESSABLE_CONTENT));
    }

    @Test
    void seguirDuasVezesDa409SemConsultarAAuthApi() {
        when(repository.existsByDoadorUsernameAndEmpresaUsername("maria.souza", "igreja.sao.jose")).thenReturn(true);

        assertThatThrownBy(() -> service.seguir(new InscricaoRequest("igreja.sao.jose"), MARIA))
                .satisfies(e -> assertStatus(e, HttpStatus.CONFLICT));
        verify(authApi, never()).buscarUsuario(any(), any());
    }

    @Test
    void deixarDeSeguirQuemNaoSegueDa404() {
        when(repository.findByDoadorUsernameAndEmpresaUsername("maria.souza", "escola.esperanca"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deixarDeSeguir("escola.esperanca", MARIA))
                .satisfies(e -> assertStatus(e, HttpStatus.NOT_FOUND));
    }

    @Test
    void instituicaoVeSeusSeguidoresMasNaoOsDeOutra() {
        UsuarioAutenticado igreja = usuario("igreja.sao.jose", TipoPerfil.EMPRESA);
        when(repository.countByEmpresaUsername("igreja.sao.jose")).thenReturn(2L);

        assertThat(service.seguidores("igreja.sao.jose", igreja).totalSeguidores()).isEqualTo(2L);
        assertThatThrownBy(() -> service.seguidores("escola.esperanca", igreja))
                .satisfies(e -> assertStatus(e, HttpStatus.FORBIDDEN));
    }

    @Test
    void adminVeSeguidoresDeQualquerInstituicao() {
        when(repository.countByEmpresaUsername("escola.esperanca")).thenReturn(1L);

        assertThat(service.seguidores("escola.esperanca", usuario("admin", TipoPerfil.ADMIN)).totalSeguidores())
                .isEqualTo(1L);
    }
}
