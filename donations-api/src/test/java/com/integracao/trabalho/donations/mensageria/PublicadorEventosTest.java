package com.integracao.trabalho.donations.mensageria;

import com.integracao.trabalho.donations.exception.IntegracaoExternaException;
import com.integracao.trabalho.donations.dto.AvisoRequest;
import com.integracao.trabalho.donations.dto.ItemRequest;
import com.integracao.trabalho.donations.model.Campanha;
import com.integracao.trabalho.donations.model.CategoriaCampanha;
import com.integracao.trabalho.donations.model.UnidadeMedida;
import com.integracao.trabalho.donations.security.TipoPerfil;
import com.integracao.trabalho.donations.security.UsuarioAutenticado;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.net.ConnectException;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/** Os eventos saem com a routing key da empresa e a falha do RabbitMQ é tratada em cada caso. */
class PublicadorEventosTest {

    private static final UsuarioAutenticado IGREJA = new UsuarioAutenticado("igreja.sao.jose", 2L,
            "contato@igreja", TipoPerfil.EMPRESA, Instant.now().plusSeconds(900), "token");

    private static Campanha campanhaDeExemplo() {
        Campanha campanha = new Campanha("Cestas de Natal", "Alimentos para 50 famílias", CategoriaCampanha.ALIMENTOS,
                "igreja.sao.jose", "Igreja São José, Rua das Flores 120, Fortaleza-CE", "Seg a sex, 8h às 17h");
        campanha.adicionarItem("Arroz 5 kg", UnidadeMedida.PACOTE, 50, null);
        campanha.adicionarItem("Óleo 900 ml", UnidadeMedida.UNIDADE, 40, "Dentro da validade");
        return campanha;
    }

    private static AvisoPublicadoEvento avisoDeExemplo() {
        AvisoRequest request = new AvisoRequest("Faltam cobertores", "A noite vai ser fria", null,
                List.of(new ItemRequest("Cobertor", UnidadeMedida.UNIDADE, 20, null)));
        return AvisoPublicadoEvento.de(request, IGREJA, null);
    }

    @Test
    void eventoDaCampanhaLevaOsDadosQueOConsumidorPrecisa() {
        CampanhaPublicadaEvento evento = CampanhaPublicadaEvento.de(campanhaDeExemplo(), 2L);

        assertThat(evento.eventoId()).isNotNull();
        assertThat(evento.tipo()).isEqualTo("campanha.publicada");
        assertThat(evento.empresaId()).isEqualTo(2L);
        assertThat(evento.empresaUsername()).isEqualTo("igreja.sao.jose");
        assertThat(evento.localEntrega()).contains("Rua das Flores 120");
        assertThat(evento.categoria()).isEqualTo("ALIMENTOS");
        assertThat(evento.itens()).extracting(CampanhaPublicadaEvento.Item::nome)
                .containsExactly("Arroz 5 kg", "Óleo 900 ml");
        assertThat(evento.itens().get(0).unidade()).isEqualTo("PACOTE");
    }

    @Test
    void routingKeyUsaOIdDaEmpresaENaoOUsername() {
        assertThat(CampanhaPublicadaEvento.de(campanhaDeExemplo(), 2L).routingKey()).isEqualTo("empresa.2.campanha");
        assertThat(avisoDeExemplo().routingKey()).isEqualTo("empresa.2.aviso");
    }

    @Test
    void publicaACampanhaComARoutingKeyDaEmpresa() {
        RabbitTemplate rabbit = mock(RabbitTemplate.class);
        PublicadorEventos publicador = new PublicadorEventos(rabbit, "doamais.eventos");
        CampanhaPublicadaEvento evento = CampanhaPublicadaEvento.de(campanhaDeExemplo(), 2L);

        publicador.campanhaPublicada(evento);

        verify(rabbit).convertAndSend("doamais.eventos", "empresa.2.campanha", (Object) evento);
    }

    @Test
    void rabbitForaDoArNaoDerrubaACriacaoDaCampanha() {
        RabbitTemplate rabbit = mock(RabbitTemplate.class);
        doThrow(new AmqpConnectException(new ConnectException("Connection refused")))
                .when(rabbit).convertAndSend(anyString(), anyString(), any(Object.class));
        PublicadorEventos publicador = new PublicadorEventos(rabbit, "doamais.eventos");

        assertThatCode(() -> publicador.campanhaPublicada(CampanhaPublicadaEvento.de(campanhaDeExemplo(), 2L)))
                .doesNotThrowAnyException();
    }

    @Test
    void publicaOAvisoComARoutingKeyDaEmpresa() {
        RabbitTemplate rabbit = mock(RabbitTemplate.class);
        PublicadorEventos publicador = new PublicadorEventos(rabbit, "doamais.eventos");
        AvisoPublicadoEvento evento = avisoDeExemplo();

        publicador.avisoPublicado(evento);

        verify(rabbit).convertAndSend("doamais.eventos", "empresa.2.aviso", (Object) evento);
        assertThat(evento.itens()).extracting(CampanhaPublicadaEvento.Item::nome).containsExactly("Cobertor");
    }

    @Test
    void rabbitForaDoArNoAvisoViraErroParaAEmpresa() {
        RabbitTemplate rabbit = mock(RabbitTemplate.class);
        doThrow(new AmqpConnectException(new ConnectException("Connection refused")))
                .when(rabbit).convertAndSend(anyString(), anyString(), any(Object.class));
        PublicadorEventos publicador = new PublicadorEventos(rabbit, "doamais.eventos");

        assertThatThrownBy(() -> publicador.avisoPublicado(avisoDeExemplo()))
                .isInstanceOf(IntegracaoExternaException.class);
    }
}
