package com.integracao.trabalho.donations.service;

import com.integracao.trabalho.donations.dto.DoacaoResponse;
import com.integracao.trabalho.donations.model.Campanha;
import com.integracao.trabalho.donations.model.CategoriaCampanha;
import com.integracao.trabalho.donations.model.Doacao;
import com.integracao.trabalho.donations.model.ItemCampanha;
import com.integracao.trabalho.donations.model.UnidadeMedida;
import com.integracao.trabalho.donations.security.TipoPerfil;
import com.integracao.trabalho.donations.security.UsuarioAutenticado;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/** Quem vê o quê dos dados pessoais do doador. */
class PrivacidadeDoadorTest {

    private final Campanha campanha = new Campanha("Cestas de Natal", "Alimentos não perecíveis",
            CategoriaCampanha.ALIMENTOS, "igreja.sao.jose", "Rua das Flores 120", "Seg a sex, 8h às 17h");
    private final ItemCampanha arroz = campanha.adicionarItem("Arroz 5 kg", UnidadeMedida.PACOTE, 50, null);

    private static UsuarioAutenticado usuario(String username, TipoPerfil perfil) {
        return new UsuarioAutenticado(username, 1L, null, perfil, Instant.now().plusSeconds(600), "token");
    }

    private Doacao doacao(boolean anonima) {
        return new Doacao(arroz, "maria.souza", "Maria Souza", "85988887777", 5, null, anonima);
    }

    @Test
    void adminVeTudoMesmoEmDoacaoAnonima() {
        DoacaoResponse r = DoacaoService.paraResponse(doacao(true), usuario("admin", TipoPerfil.ADMIN));
        assertThat(r.doador().telefone()).isEqualTo("(85) 98888-7777");
        assertThat(r.doador().nome()).isEqualTo("Maria Souza");
    }

    @Test
    void doadorVeOsPropriosDados() {
        DoacaoResponse r = DoacaoService.paraResponse(doacao(true), usuario("maria.souza", TipoPerfil.DOADOR));
        assertThat(r.doador().telefone()).isEqualTo("(85) 98888-7777");
    }

    @Test
    void empresaVeTelefoneParaCombinarEntrega() {
        DoacaoResponse r = DoacaoService.paraResponse(doacao(false), usuario("igreja.sao.jose", TipoPerfil.EMPRESA));
        assertThat(r.doador().telefone()).isEqualTo("(85) 98888-7777");
        assertThat(r.itemNome()).isEqualTo("Arroz 5 kg");
        assertThat(r.localEntrega()).isEqualTo("Rua das Flores 120");
    }

    @Test
    void empresaNaoVeDoadorAnonimo() {
        DoacaoResponse r = DoacaoService.paraResponse(doacao(true), usuario("igreja.sao.jose", TipoPerfil.EMPRESA));
        assertThat(r.doador().username()).isNull();
        assertThat(r.doador().telefone()).isNull();
        assertThat(r.doador().nome()).isEqualTo("Doador anônimo");
    }
}
