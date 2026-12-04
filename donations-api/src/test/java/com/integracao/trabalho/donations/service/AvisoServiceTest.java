package com.integracao.trabalho.donations.service;

import com.integracao.trabalho.donations.dto.AvisoRequest;
import com.integracao.trabalho.donations.dto.AvisoResponse;
import com.integracao.trabalho.donations.exception.ApiException;
import com.integracao.trabalho.donations.mensageria.AvisoPublicadoEvento;
import com.integracao.trabalho.donations.mensageria.PublicadorEventos;
import com.integracao.trabalho.donations.model.Campanha;
import com.integracao.trabalho.donations.model.CategoriaCampanha;
import com.integracao.trabalho.donations.repository.CampanhaRepository;
import com.integracao.trabalho.donations.security.TipoPerfil;
import com.integracao.trabalho.donations.security.UsuarioAutenticado;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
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

/** A empresa só avisa sobre as próprias campanhas, e o aviso sai com a chave da empresa. */
class AvisoServiceTest {

    private static final UsuarioAutenticado IGREJA = new UsuarioAutenticado("igreja.sao.jose", 2L,
            "contato@igreja", TipoPerfil.EMPRESA, Instant.now().plusSeconds(900), "token");

    private CampanhaRepository campanhas;
    private PublicadorEventos publicador;
    private AvisoService service;

    @BeforeEach
    void preparar() {
        campanhas = mock(CampanhaRepository.class);
        publicador = mock(PublicadorEventos.class);
        service = new AvisoService(campanhas, publicador);
    }

    private static Campanha campanhaDe(String empresa) {
        return new Campanha("Agasalho", "Cobertores", CategoriaCampanha.ROUPAS, empresa,
                "Rua das Flores 120", "Sábados, 9h às 12h");
    }

    @Test
    void avisoSemCampanhaVaiComAChaveDaEmpresa() {
        AvisoResponse resposta = service.publicar(new AvisoRequest("Faltam cobertores", "Noite fria", null, null),
                IGREJA);

        ArgumentCaptor<AvisoPublicadoEvento> evento = ArgumentCaptor.forClass(AvisoPublicadoEvento.class);
        verify(publicador).avisoPublicado(evento.capture());
        assertThat(resposta.routingKey()).isEqualTo("empresa.2.aviso");
        assertThat(evento.getValue().empresaUsername()).isEqualTo("igreja.sao.jose");
        assertThat(evento.getValue().itens()).isEmpty();
        assertThat(evento.getValue().localEntrega()).isNull();
    }

    @Test
    void avisoDeUmaCampanhaPropriaLevaOLocalDeEntrega() {
        when(campanhas.findById(5L)).thenReturn(Optional.of(campanhaDe("igreja.sao.jose")));

        service.publicar(new AvisoRequest("Faltam cobertores", "Noite fria", 5L, null), IGREJA);

        ArgumentCaptor<AvisoPublicadoEvento> evento = ArgumentCaptor.forClass(AvisoPublicadoEvento.class);
        verify(publicador).avisoPublicado(evento.capture());
        assertThat(evento.getValue().localEntrega()).isEqualTo("Rua das Flores 120");
        assertThat(evento.getValue().horarioEntrega()).isEqualTo("Sábados, 9h às 12h");
    }

    @Test
    void naoAvisaSobreCampanhaDeOutraEmpresa() {
        when(campanhas.findById(5L)).thenReturn(Optional.of(campanhaDe("escola.esperanca")));

        assertThatThrownBy(() -> service.publicar(new AvisoRequest("T", "M", 5L, null), IGREJA))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
        verify(publicador, never()).avisoPublicado(any());
    }

    @Test
    void campanhaInexistenteDa404() {
        when(campanhas.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.publicar(new AvisoRequest("T", "M", 99L, null), IGREJA))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
        verify(publicador, never()).avisoPublicado(any());
    }
}
