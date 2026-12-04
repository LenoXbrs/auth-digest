package com.integracao.trabalho.usuarios.service;

import com.integracao.trabalho.usuarios.exception.ApiException;
import com.integracao.trabalho.usuarios.mensageria.EventoEmpresa;
import com.integracao.trabalho.usuarios.repository.NotificacaoRepository;
import com.integracao.trabalho.usuarios.security.TipoPerfil;
import com.integracao.trabalho.usuarios.security.UsuarioAutenticado;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Eventos das instituições virando notificações, com o banco simulado. */
class NotificacaoServiceTest {

    private static final UUID EVENTO = UUID.fromString("2b1f0c9e-6a43-4c4f-9a59-0e5f1f6d8a10");
    private static final UsuarioAutenticado MARIA = new UsuarioAutenticado("maria.souza", 4L,
            "maria@email.exemplo", TipoPerfil.DOADOR, Instant.now().plusSeconds(900), "token");

    private NotificacaoRepository repository;
    private NotificacaoService service;

    @BeforeEach
    void preparar() {
        repository = mock(NotificacaoRepository.class);
        service = new NotificacaoService(repository);
    }

    private static EventoEmpresa campanha() {
        return new EventoEmpresa(EVENTO, "campanha.publicada", Instant.now(), 2L, "igreja.sao.jose", 5L,
                "Cestas de Natal", "Alimentos para 50 famílias", null, "Rua das Flores 120", "Seg a sex",
                List.of(new EventoEmpresa.Item("Arroz 5 kg", "PACOTE", 50, null),
                        new EventoEmpresa.Item("Óleo 900 ml", "UNIDADE", 40, "Dentro da validade")));
    }

    private static EventoEmpresa aviso() {
        return new EventoEmpresa(EVENTO, "aviso.publicado", Instant.now(), 2L, "igreja.sao.jose", null,
                "Faltam cobertores", null, "A noite vai ser fria", null, null, List.of());
    }

    @Test
    void campanhaNotificaOsSeguidoresComOsItensPedidos() {
        when(repository.notificarSeguidores(any(), anyString(), anyString(), anyString(), any(), any(), any(), any(),
                any())).thenReturn(2);

        int avisados = service.notificarSeguidores(campanha());

        assertThat(avisados).isEqualTo(2);
        verify(repository).notificarSeguidores(EVENTO, "igreja.sao.jose", "CAMPANHA", "Cestas de Natal",
                "Alimentos para 50 famílias", 5L, "Rua das Flores 120", "Seg a sex",
                "50 PACOTE · Arroz 5 kg\n40 UNIDADE · Óleo 900 ml (Dentro da validade)");
    }

    @Test
    void avisoUsaAMensagemESemItensGravaNulo() {
        service.notificarSeguidores(aviso());

        verify(repository).notificarSeguidores(eq(EVENTO), eq("igreja.sao.jose"), eq("AVISO"),
                eq("Faltam cobertores"), eq("A noite vai ser fria"), isNull(), isNull(), isNull(), isNull());
    }

    @Test
    void eventoSemDadosMinimosVaiDiretoParaAFilaDeErros() {
        EventoEmpresa semEmpresa = new EventoEmpresa(EVENTO, "aviso.publicado", Instant.now(), 2L, null, null,
                "Título", null, "Mensagem", null, null, null);

        assertThatThrownBy(() -> service.notificarSeguidores(semEmpresa))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class);
        verify(repository, never()).notificarSeguidores(any(), any(), any(), any(), any(), any(), any(), any(),
                any());
    }

    @Test
    void naoMarcaComoLidaANotificacaoDeOutroDoador() {
        when(repository.findByIdAndDoadorUsername(7L, "maria.souza")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.marcarComoLida(7L, MARIA))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void contaSoAsNaoLidasDoProprioDoador() {
        when(repository.countByDoadorUsernameAndLidaFalse("maria.souza")).thenReturn(3L);

        assertThat(service.contarNaoLidas(MARIA)).isEqualTo(3L);
    }
}
