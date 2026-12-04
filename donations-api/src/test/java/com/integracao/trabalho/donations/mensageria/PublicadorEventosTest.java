package com.integracao.trabalho.donations.mensageria;

import com.integracao.trabalho.donations.model.Campanha;
import com.integracao.trabalho.donations.model.CategoriaCampanha;
import com.integracao.trabalho.donations.model.UnidadeMedida;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.net.ConnectException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/** O evento sai com os dados da campanha e a falha do RabbitMQ não derruba a criação da campanha. */
class PublicadorEventosTest {

    private static Campanha campanhaDeExemplo() {
        Campanha campanha = new Campanha("Cestas de Natal", "Alimentos para 50 famílias", CategoriaCampanha.ALIMENTOS,
                "igreja.sao.jose", "Igreja São José, Rua das Flores 120, Fortaleza-CE", "Seg a sex, 8h às 17h");
        campanha.adicionarItem("Arroz 5 kg", UnidadeMedida.PACOTE, 50, null);
        campanha.adicionarItem("Óleo 900 ml", UnidadeMedida.UNIDADE, 40, "Dentro da validade");
        return campanha;
    }

    @Test
    void eventoLevaOsDadosQueOConsumidorPrecisa() {
        CampanhaPublicadaEvento evento = CampanhaPublicadaEvento.de(campanhaDeExemplo());

        assertThat(evento.eventoId()).isNotNull();
        assertThat(evento.tipo()).isEqualTo("campanha.publicada");
        assertThat(evento.empresaUsername()).isEqualTo("igreja.sao.jose");
        assertThat(evento.localEntrega()).contains("Rua das Flores 120");
        assertThat(evento.categoria()).isEqualTo("ALIMENTOS");
        assertThat(evento.itens()).extracting(CampanhaPublicadaEvento.Item::nome)
                .containsExactly("Arroz 5 kg", "Óleo 900 ml");
        assertThat(evento.itens().get(0).unidade()).isEqualTo("PACOTE");
    }

    @Test
    void publicaNaExchangeComARoutingKeyDoEvento() {
        RabbitTemplate rabbit = mock(RabbitTemplate.class);
        PublicadorEventos publicador = new PublicadorEventos(rabbit, "doamais.eventos");
        CampanhaPublicadaEvento evento = CampanhaPublicadaEvento.de(campanhaDeExemplo());

        publicador.campanhaPublicada(evento);

        verify(rabbit).convertAndSend("doamais.eventos", "campanha.publicada", (Object) evento);
    }

    @Test
    void rabbitForaDoArNaoPropagaErro() {
        RabbitTemplate rabbit = mock(RabbitTemplate.class);
        doThrow(new AmqpConnectException(new ConnectException("Connection refused")))
                .when(rabbit).convertAndSend(anyString(), eq("campanha.publicada"), any(Object.class));
        PublicadorEventos publicador = new PublicadorEventos(rabbit, "doamais.eventos");

        assertThatCode(() -> publicador.campanhaPublicada(CampanhaPublicadaEvento.de(campanhaDeExemplo())))
                .doesNotThrowAnyException();
    }
}
