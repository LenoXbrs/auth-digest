package com.integracao.trabalho.donations.service;

import com.integracao.trabalho.donations.dto.DoacaoRequest;
import com.integracao.trabalho.donations.dto.DoacaoResponse;
import com.integracao.trabalho.donations.dto.DoadorResponse;
import com.integracao.trabalho.donations.exception.ApiException;
import com.integracao.trabalho.donations.model.Campanha;
import com.integracao.trabalho.donations.model.Doacao;
import com.integracao.trabalho.donations.model.ItemCampanha;
import com.integracao.trabalho.donations.model.StatusDoacao;
import com.integracao.trabalho.donations.repository.DoacaoRepository;
import com.integracao.trabalho.donations.repository.ItemCampanhaRepository;
import com.integracao.trabalho.donations.security.TipoPerfil;
import com.integracao.trabalho.donations.security.UsuarioAutenticado;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DoacaoService {

    private final DoacaoRepository doacaoRepository;
    private final ItemCampanhaRepository itemRepository;
    private final CampanhaService campanhaService;

    public DoacaoService(DoacaoRepository doacaoRepository, ItemCampanhaRepository itemRepository,
                         CampanhaService campanhaService) {
        this.doacaoRepository = doacaoRepository;
        this.itemRepository = itemRepository;
        this.campanhaService = campanhaService;
    }

    /** DOADOR promete doar uma quantidade de um item pedido por uma campanha ativa. */
    @Transactional
    public DoacaoResponse doar(DoacaoRequest request, UsuarioAutenticado usuario) {
        if (!Telefone.valido(request.telefone())) {
            throw ApiException.invalido("Telefone inválido. Informe DDD + número, ex.: (85) 98888-7777");
        }
        ItemCampanha item = itemRepository.buscarComCampanha(request.itemId())
                .orElseThrow(() -> ApiException.naoEncontrado("Item " + request.itemId() + " não encontrado"));
        Campanha campanha = item.getCampanha();
        if (!campanha.aceitaDoacoes()) {
            throw ApiException.naoProcessavel("A campanha \"" + campanha.getTitulo()
                    + "\" não está aceitando doações (status " + campanha.getStatus() + ")");
        }

        long restante = quantidadeRestante(item);
        if (restante == 0) {
            throw ApiException.naoProcessavel("O item \"" + item.getNome() + "\" já atingiu a meta. Obrigado!");
        }
        if (request.quantidade() > restante) {
            throw ApiException.naoProcessavel("Faltam apenas " + restante + " " + item.getUnidade()
                    + " de \"" + item.getNome() + "\". Ajuste a quantidade");
        }

        Doacao doacao = new Doacao(item, usuario.username(), request.nomeCompleto().trim(),
                Telefone.somenteDigitos(request.telefone()), request.quantidade(), request.mensagem(),
                request.anonima());
        return paraResponse(doacaoRepository.save(doacao), usuario);
    }

    /** Histórico do próprio doador. */
    @Transactional(readOnly = true)
    public List<DoacaoResponse> minhas(UsuarioAutenticado usuario) {
        return doacaoRepository.findByDoadorUsernameOrderByCriadoEmDesc(usuario.username()).stream()
                .map(d -> paraResponse(d, usuario))
                .toList();
    }

    /** Todas as doações do sistema (ADMIN). */
    @Transactional(readOnly = true)
    public List<DoacaoResponse> todas(UsuarioAutenticado usuario) {
        return doacaoRepository.listarTodas().stream()
                .map(d -> paraResponse(d, usuario))
                .toList();
    }

    /** Doações de uma campanha (EMPRESA responsável ou ADMIN). */
    @Transactional(readOnly = true)
    public List<DoacaoResponse> daCampanha(Long campanhaId, UsuarioAutenticado usuario) {
        Campanha campanha = campanhaService.buscarEntidade(campanhaId);
        CampanhaService.exigirDonoOuAdmin(campanha, usuario);
        return doacaoRepository.listarDaCampanha(campanhaId).stream()
                .map(d -> paraResponse(d, usuario))
                .toList();
    }

    /** Uma doação: visível para o doador, a empresa responsável pela campanha e o ADMIN. */
    @Transactional(readOnly = true)
    public DoacaoResponse detalhar(Long id, UsuarioAutenticado usuario) {
        Doacao doacao = buscarEntidade(id);
        boolean doador = doacao.pertenceA(usuario.username());
        boolean empresaDona = usuario.is(TipoPerfil.EMPRESA) && doacao.getCampanha().pertenceA(usuario.username());
        if (!usuario.isAdmin() && !doador && !empresaDona) {
            throw ApiException.proibido("Você não tem acesso a esta doação");
        }
        return paraResponse(doacao, usuario);
    }

    /** O local confirma que recebeu os itens: EMPRESA responsável ou ADMIN. */
    @Transactional
    public DoacaoResponse marcarEntregue(Long id, UsuarioAutenticado usuario) {
        Doacao doacao = buscarEntidade(id);
        CampanhaService.exigirDonoOuAdmin(doacao.getCampanha(), usuario);
        mudarStatus(doacao::marcarEntregue);
        return paraResponse(doacaoRepository.saveAndFlush(doacao), usuario);
    }

    /** O próprio doador (ou um ADMIN) desiste de uma doação ainda não entregue. */
    @Transactional
    public DoacaoResponse cancelar(Long id, UsuarioAutenticado usuario) {
        Doacao doacao = buscarEntidade(id);
        if (!usuario.isAdmin() && !doacao.pertenceA(usuario.username())) {
            throw ApiException.proibido("Apenas o próprio doador ou um ADMIN pode cancelar esta doação");
        }
        mudarStatus(doacao::cancelar);
        return paraResponse(doacaoRepository.saveAndFlush(doacao), usuario);
    }

    private long quantidadeRestante(ItemCampanha item) {
        Long prometida = doacaoRepository.somarQuantidade(item.getId(), StatusDoacao.PROMETIDA);
        Long entregue = doacaoRepository.somarQuantidade(item.getId(), StatusDoacao.ENTREGUE);
        long ocupada = (prometida == null ? 0 : prometida) + (entregue == null ? 0 : entregue);
        return Math.max(0, item.getQuantidadeMeta() - ocupada);
    }

    private Doacao buscarEntidade(Long id) {
        return doacaoRepository.buscarCompleta(id)
                .orElseThrow(() -> ApiException.naoEncontrado("Doação " + id + " não encontrada"));
    }

    private static void mudarStatus(Runnable transicao) {
        try {
            transicao.run();
        } catch (IllegalStateException e) {
            throw ApiException.conflito(e.getMessage());
        }
    }

    /** Aplica as regras de privacidade sobre os dados pessoais do doador. */
    static DoacaoResponse paraResponse(Doacao d, UsuarioAutenticado quemPergunta) {
        DoadorResponse doador;
        if (quemPergunta.isAdmin() || d.pertenceA(quemPergunta.username()) || !d.isAnonima()) {
            doador = new DoadorResponse(d.getDoadorUsername(), d.getDoadorNome(),
                    Telefone.formatar(d.getDoadorTelefone()));
        } else {
            doador = DoadorResponse.anonimo();
        }

        ItemCampanha item = d.getItem();
        Campanha campanha = item.getCampanha();
        return new DoacaoResponse(d.getId(), campanha.getId(), campanha.getTitulo(), item.getId(), item.getNome(),
                d.getQuantidade(), item.getUnidade(), doador, d.getMensagem(), d.isAnonima(), d.getStatus(),
                campanha.getLocalEntrega(), campanha.getHorarioEntrega(), d.getCriadoEm(), d.getEntregueEm());
    }
}
