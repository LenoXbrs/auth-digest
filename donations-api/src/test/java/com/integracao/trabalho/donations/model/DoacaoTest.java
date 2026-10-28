package com.integracao.trabalho.donations.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Caminho do status: PROMETIDA → ENTREGUE ou CANCELADA, sem volta. */
class DoacaoTest {

    private Doacao novaDoacao() {
        Campanha campanha = new Campanha("Agasalho", "Cobertores", CategoriaCampanha.ROUPAS, "igreja.sao.jose",
                "Rua das Flores 120", "Sábados, 9h às 12h");
        ItemCampanha cobertor = campanha.adicionarItem("Cobertor", UnidadeMedida.UNIDADE, 30, null);
        return new Doacao(cobertor, "joao.lima", "João Lima", "85999991234", 2, null, false);
    }

    @Test
    void comecaPrometidaEPodeSerEntregue() {
        Doacao doacao = novaDoacao();
        assertThat(doacao.getStatus()).isEqualTo(StatusDoacao.PROMETIDA);

        doacao.marcarEntregue();

        assertThat(doacao.getStatus()).isEqualTo(StatusDoacao.ENTREGUE);
        assertThat(doacao.getEntregueEm()).isNotNull();
    }

    @Test
    void naoCancelaDoacaoJaEntregue() {
        Doacao doacao = novaDoacao();
        doacao.marcarEntregue();

        assertThatThrownBy(doacao::cancelar).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void naoEntregaDoacaoCancelada() {
        Doacao doacao = novaDoacao();
        doacao.cancelar();

        assertThatThrownBy(doacao::marcarEntregue).isInstanceOf(IllegalStateException.class);
    }
}
