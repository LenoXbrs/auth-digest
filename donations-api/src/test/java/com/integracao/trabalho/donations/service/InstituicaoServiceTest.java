package com.integracao.trabalho.donations.service;

import com.integracao.trabalho.donations.dto.CampanhaRequest;
import com.integracao.trabalho.donations.dto.CampanhaResponse;
import com.integracao.trabalho.donations.dto.InstituicaoRequest;
import com.integracao.trabalho.donations.dto.InstituicaoResponse;
import com.integracao.trabalho.donations.dto.ItemRequest;
import com.integracao.trabalho.donations.exception.ApiException;
import com.integracao.trabalho.donations.model.CategoriaCampanha;
import com.integracao.trabalho.donations.model.Instituicao;
import com.integracao.trabalho.donations.model.UnidadeMedida;
import com.integracao.trabalho.donations.repository.CampanhaRepository;
import com.integracao.trabalho.donations.repository.DoacaoRepository;
import com.integracao.trabalho.donations.repository.InstituicaoRepository;
import com.integracao.trabalho.donations.security.TipoPerfil;
import com.integracao.trabalho.donations.security.UsuarioAutenticado;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class InstituicaoServiceTest {

    private static final UsuarioAutenticado IGREJA = new UsuarioAutenticado("igreja.sao.jose", 2L,
            "contato@igreja", TipoPerfil.EMPRESA, Instant.now().plusSeconds(900), "token");

    private InstituicaoRepository instituicoes;
    private CampanhaRepository campanhas;
    private InstituicaoService service;
    private CampanhaService campanhaService;

    @BeforeEach
    void preparar() {
        instituicoes = mock(InstituicaoRepository.class);
        campanhas = mock(CampanhaRepository.class);
        service = new InstituicaoService(instituicoes);
        campanhaService = new CampanhaService(campanhas, mock(DoacaoRepository.class),
                mock(ResponsavelService.class), mock(ApplicationEventPublisher.class), service);
        when(instituicoes.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));
        when(campanhas.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    private static InstituicaoRequest endereco(String telefone) {
        return new InstituicaoRequest(" Igreja São José ", "12.345.678/0001-90", telefone, "60010-000",
                "Rua das Flores", "120", "", "Centro", "Fortaleza", "ce", "Seg a sex, 8h às 17h");
    }

    private static Instituicao igrejaCadastrada() {
        Instituicao igreja = new Instituicao("igreja.sao.jose");
        igreja.atualizarDados("Igreja São José", null, null, "Seg a sex, 8h às 17h");
        igreja.atualizarEndereco("60010000", "Rua das Flores", "120", "Sala 2", "Centro", "Fortaleza", "CE");
        return igreja;
    }

    private static CampanhaRequest campanhaSemEndereco() {
        return new CampanhaRequest("Agasalho", "Cobertores", CategoriaCampanha.ROUPAS, null, " ",
                List.of(new ItemRequest("Cobertor", UnidadeMedida.UNIDADE, 30, null)));
    }

    @Test
    void cadastraOEnderecoNormalizadoNaPrimeiraVez() {
        when(instituicoes.findByUsername("igreja.sao.jose")).thenReturn(Optional.empty());

        InstituicaoResponse resposta = service.salvarMinha(endereco("(85) 3222-1100"), IGREJA);

        assertThat(resposta.username()).isEqualTo("igreja.sao.jose");
        assertThat(resposta.nome()).isEqualTo("Igreja São José");
        assertThat(resposta.cnpj()).isEqualTo("12.345.678/0001-90");
        assertThat(resposta.telefone()).isEqualTo("(85) 3222-1100");
        assertThat(resposta.endereco().cep()).isEqualTo("60010-000");
        assertThat(resposta.endereco().uf()).isEqualTo("CE");
        assertThat(resposta.endereco().complemento()).isNull();
        assertThat(resposta.enderecoCompleto()).isEqualTo("Rua das Flores, 120, Centro, Fortaleza-CE");
    }

    @Test
    void recusaTelefoneSemDdd() {
        assertThatThrownBy(() -> service.salvarMinha(endereco("3222-1100"), IGREJA))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void instituicaoSemCadastroDa404() {
        when(instituicoes.findByUsername("escola.esperanca")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.buscar("escola.esperanca"))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void campanhaSemLocalUsaOEnderecoDaInstituicao() {
        when(instituicoes.findByUsername("igreja.sao.jose")).thenReturn(Optional.of(igrejaCadastrada()));

        CampanhaResponse campanha = campanhaService.criar(campanhaSemEndereco(), IGREJA);

        assertThat(campanha.localEntrega())
                .isEqualTo("Igreja São José, Rua das Flores, 120 - Sala 2, Centro, Fortaleza-CE");
        assertThat(campanha.horarioEntrega()).isEqualTo("Seg a sex, 8h às 17h");
    }

    @Test
    void campanhaSemLocalESemCadastroDa422() {
        when(instituicoes.findByUsername("igreja.sao.jose")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> campanhaService.criar(campanhaSemEndereco(), IGREJA))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT));
    }
}
