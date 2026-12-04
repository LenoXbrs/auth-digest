package com.integracao.trabalho.donations.service;

import com.integracao.trabalho.donations.dto.CampanhaRequest;
import com.integracao.trabalho.donations.dto.CampanhaResponse;
import com.integracao.trabalho.donations.dto.InstituicaoRequest;
import com.integracao.trabalho.donations.dto.InstituicaoResponse;
import com.integracao.trabalho.donations.dto.ItemRequest;
import com.integracao.trabalho.donations.exception.ApiException;
import com.integracao.trabalho.donations.integration.GoogleGeocodingClient;
import com.integracao.trabalho.donations.integration.GoogleGeocodingClient.Coordenadas;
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
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InstituicaoServiceTest {

    private static final UsuarioAutenticado IGREJA = new UsuarioAutenticado("igreja.sao.jose", 2L,
            "contato@igreja", TipoPerfil.EMPRESA, Instant.now().plusSeconds(900), "token");

    private InstituicaoRepository instituicoes;
    private GoogleGeocodingClient geocoding;
    private CampanhaRepository campanhas;
    private InstituicaoService service;
    private CampanhaService campanhaService;

    @BeforeEach
    void preparar() {
        instituicoes = mock(InstituicaoRepository.class);
        campanhas = mock(CampanhaRepository.class);
        geocoding = mock(GoogleGeocodingClient.class);
        when(geocoding.geocodificar(anyString())).thenReturn(Optional.empty());
        service = new InstituicaoService(instituicoes, geocoding);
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
    void geocodificaOEnderecoNovoEGeraOLinkDeRota() {
        when(instituicoes.findByUsername("igreja.sao.jose")).thenReturn(Optional.empty());
        when(geocoding.geocodificar("Rua das Flores, 120, Centro, Fortaleza-CE, 60010000, Brasil"))
                .thenReturn(Optional.of(new Coordenadas(-3.7275, -38.5275)));

        InstituicaoResponse resposta = service.salvarMinha(endereco(null), IGREJA);

        assertThat(resposta.latitude()).isEqualTo(-3.7275);
        assertThat(resposta.longitude()).isEqualTo(-38.5275);
        assertThat(resposta.mapsUrl())
                .isEqualTo("https://www.google.com/maps/dir/?api=1&destination=-3.727500,-38.527500");
    }

    @Test
    void naoChamaOGoogleQuandoOEnderecoNaoMudou() {
        Instituicao igreja = igrejaCadastrada();
        igreja.atualizarEndereco("60010000", "Rua das Flores", "120", null, "Centro", "Fortaleza", "CE");
        igreja.definirCoordenadas(-3.7275, -38.5275);
        ReflectionTestUtils.setField(igreja, "id", 1L);
        when(instituicoes.findByUsername("igreja.sao.jose")).thenReturn(Optional.of(igreja));

        InstituicaoResponse resposta = service.salvarMinha(endereco(null), IGREJA);

        verify(geocoding, never()).geocodificar(anyString());
        assertThat(resposta.latitude()).isEqualTo(-3.7275);
    }

    @Test
    void enderecoNovoQueOGoogleNaoAchouApagaAsCoordenadasAntigas() {
        Instituicao igreja = igrejaCadastrada();
        igreja.definirCoordenadas(-3.7275, -38.5275);
        ReflectionTestUtils.setField(igreja, "id", 1L);
        when(instituicoes.findByUsername("igreja.sao.jose")).thenReturn(Optional.of(igreja));

        InstituicaoResponse resposta = service.salvarMinha(endereco(null), IGREJA);

        assertThat(resposta.latitude()).isNull();
        assertThat(resposta.mapsUrl()).startsWith("https://www.google.com/maps/dir/?api=1&destination=Rua+das+Flores");
    }

    @Test
    void buscaProximasComDistanciaEmKm() {
        Instituicao igreja = igrejaCadastrada();
        igreja.definirCoordenadas(-3.7275, -38.5275);
        when(instituicoes.buscarProximas(-3.7319, -38.5267, 5, 50)).thenReturn(List.of(igreja));

        var proximas = service.proximas(-3.7319, -38.5267, 5);

        assertThat(proximas).hasSize(1);
        assertThat(proximas.get(0).distanciaKm()).isBetween(0.45, 0.55);
        assertThat(proximas.get(0).username()).isEqualTo("igreja.sao.jose");
    }

    @Test
    void recusaRaioAcimaDoLimite() {
        assertThatThrownBy(() -> service.proximas(-3.73, -38.52, 500))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void distanciaEntreFortalezaESaoPauloPelaFormulaDeHaversine() {
        assertThat(InstituicaoService.distanciaKm(-3.7319, -38.5267, -23.5505, -46.6333)).isBetween(2360.0, 2380.0);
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
