package com.integracao.trabalho.donations.service;

import com.integracao.trabalho.donations.dto.CampanhaAtualizacaoRequest;
import com.integracao.trabalho.donations.dto.CampanhaRequest;
import com.integracao.trabalho.donations.dto.CampanhaResponse;
import com.integracao.trabalho.donations.dto.ItemRequest;
import com.integracao.trabalho.donations.dto.ItemResponse;
import com.integracao.trabalho.donations.dto.ResponsavelResponse;
import com.integracao.trabalho.donations.exception.ApiException;
import com.integracao.trabalho.donations.mensageria.CampanhaPublicadaEvento;
import com.integracao.trabalho.donations.model.Campanha;
import com.integracao.trabalho.donations.model.CategoriaCampanha;
import com.integracao.trabalho.donations.model.Instituicao;
import com.integracao.trabalho.donations.model.ItemCampanha;
import com.integracao.trabalho.donations.model.StatusCampanha;
import com.integracao.trabalho.donations.model.StatusDoacao;
import com.integracao.trabalho.donations.repository.CampanhaRepository;
import com.integracao.trabalho.donations.repository.DoacaoRepository;
import com.integracao.trabalho.donations.repository.TotalPorItem;
import com.integracao.trabalho.donations.security.TipoPerfil;
import com.integracao.trabalho.donations.security.UsuarioAutenticado;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class CampanhaService {

    private final CampanhaRepository campanhaRepository;
    private final DoacaoRepository doacaoRepository;
    private final ResponsavelService responsavelService;
    private final ApplicationEventPublisher eventos;
    private final InstituicaoService instituicaoService;

    public CampanhaService(CampanhaRepository campanhaRepository, DoacaoRepository doacaoRepository,
                           ResponsavelService responsavelService, ApplicationEventPublisher eventos,
                           InstituicaoService instituicaoService) {
        this.campanhaRepository = campanhaRepository;
        this.doacaoRepository = doacaoRepository;
        this.responsavelService = responsavelService;
        this.eventos = eventos;
        this.instituicaoService = instituicaoService;
    }

    @Transactional(readOnly = true)
    public List<CampanhaResponse> listar(StatusCampanha status, CategoriaCampanha categoria,
                                         UsuarioAutenticado usuario) {
        // Filtro em memória: poucas campanhas e evita parâmetro nulo de enum na query (problema comum no PostgreSQL).
        return campanhaRepository.findAllByOrderByIdAsc().stream()
                .filter(c -> status == null || c.getStatus() == status)
                .filter(c -> categoria == null || c.getCategoria() == categoria)
                .map(c -> paraResponse(c, usuario))
                .toList();
    }

    @Transactional(readOnly = true)
    public CampanhaResponse detalhar(Long id, UsuarioAutenticado usuario) {
        return paraResponse(buscarEntidade(id), usuario);
    }

    /**
     * EMPRESA cria a campanha já com a lista de itens pedidos.
     * Depois do commit, o evento "campanha.publicada" vai para o RabbitMQ com a chave empresa.{id}.campanha
     * (ver PublicadorEventos), e quem segue a empresa é avisado pela API Usuário.
     */
    @Transactional
    public CampanhaResponse criar(CampanhaRequest request, UsuarioAutenticado usuario) {
        Optional<Instituicao> instituicao = instituicaoService.buscarEntidade(usuario.username());
        String localEntrega = preenchido(request.localEntrega())
                .or(() -> instituicao.map(Instituicao::localEntregaPadrao))
                .orElseThrow(() -> ApiException.naoProcessavel("Informe localEntrega ou cadastre o endereço da "
                        + "instituição em PUT /instituicoes/minha"));
        String horarioEntrega = preenchido(request.horarioEntrega())
                .or(() -> instituicao.map(Instituicao::getHorarioAtendimento))
                .orElseThrow(() -> ApiException.naoProcessavel("Informe horarioEntrega ou cadastre o horário de "
                        + "atendimento da instituição em PUT /instituicoes/minha"));
        Campanha campanha = new Campanha(request.titulo(), request.descricao(), request.categoria(),
                usuario.username(), localEntrega, horarioEntrega);
        for (ItemRequest item : request.itens()) {
            campanha.adicionarItem(item.nome(), item.unidade(), item.quantidadeMeta(), item.observacao());
        }
        Campanha salva = campanhaRepository.save(campanha);
        eventos.publishEvent(CampanhaPublicadaEvento.de(salva, usuario.id()));
        return paraResponse(salva, usuario);
    }

    /** ADMIN edita qualquer campanha; EMPRESA só as suas. */
    @Transactional
    public CampanhaResponse atualizar(Long id, CampanhaAtualizacaoRequest request, UsuarioAutenticado usuario) {
        Campanha campanha = buscarEntidade(id);
        exigirDonoOuAdmin(campanha, usuario);
        campanha.atualizarDados(request.titulo(), request.descricao(), request.categoria(), request.status(),
                request.localEntrega(), request.horarioEntrega());
        return paraResponse(campanhaRepository.saveAndFlush(campanha), usuario);
    }

    /** Só ADMIN. Campanhas com doações não são apagadas (o histórico é dado protegido): encerre-as. */
    @Transactional
    public void excluir(Long id) {
        Campanha campanha = buscarEntidade(id);
        if (doacaoRepository.existeDoacaoNaCampanha(id)) {
            throw ApiException.conflito("Campanha possui doações e não pode ser excluída. "
                    + "Altere o status para ENCERRADA");
        }
        campanhaRepository.delete(campanha);
    }

    /** Acrescenta um item à lista de pedidos da campanha (EMPRESA dona ou ADMIN). */
    @Transactional
    public CampanhaResponse adicionarItem(Long campanhaId, ItemRequest request, UsuarioAutenticado usuario) {
        Campanha campanha = buscarEntidade(campanhaId);
        exigirDonoOuAdmin(campanha, usuario);
        campanha.adicionarItem(request.nome(), request.unidade(), request.quantidadeMeta(), request.observacao());
        return paraResponse(campanhaRepository.saveAndFlush(campanha), usuario);
    }

    /** Remove um item que ainda não recebeu nenhuma doação (EMPRESA dona ou ADMIN). */
    @Transactional
    public CampanhaResponse removerItem(Long campanhaId, Long itemId, UsuarioAutenticado usuario) {
        Campanha campanha = buscarEntidade(campanhaId);
        exigirDonoOuAdmin(campanha, usuario);
        ItemCampanha item = campanha.getItens().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> ApiException.naoEncontrado(
                        "Item " + itemId + " não encontrado na campanha " + campanhaId));
        if (doacaoRepository.existsByItemId(itemId)) {
            throw ApiException.conflito("Item já recebeu doações e não pode ser removido");
        }
        campanha.getItens().remove(item);
        return paraResponse(campanhaRepository.saveAndFlush(campanha), usuario);
    }

    private static Optional<String> preenchido(String valor) {
        return valor == null || valor.isBlank() ? Optional.empty() : Optional.of(valor.trim());
    }

    Campanha buscarEntidade(Long id) {
        return campanhaRepository.findById(id)
                .orElseThrow(() -> ApiException.naoEncontrado("Campanha " + id + " não encontrada"));
    }

    static void exigirDonoOuAdmin(Campanha campanha, UsuarioAutenticado usuario) {
        boolean dono = usuario.is(TipoPerfil.EMPRESA) && campanha.pertenceA(usuario.username());
        if (!usuario.isAdmin() && !dono) {
            throw ApiException.proibido("Apenas a empresa responsável pela campanha ou um ADMIN pode fazer isso");
        }
    }

    /** Junta campanha + itens + progresso (banco local) com o responsável (Auth API). */
    private CampanhaResponse paraResponse(Campanha c, UsuarioAutenticado usuario) {
        Map<Long, long[]> totais = new HashMap<>(); // itemId -> [prometida, entregue]
        for (TotalPorItem total : doacaoRepository.totaisDaCampanha(c.getId())) {
            long[] valores = totais.computeIfAbsent(total.itemId(), k -> new long[2]);
            if (total.status() == StatusDoacao.PROMETIDA) {
                valores[0] = total.quantidade();
            } else if (total.status() == StatusDoacao.ENTREGUE) {
                valores[1] = total.quantidade();
            }
        }

        List<ItemResponse> itens = c.getItens().stream()
                .map(i -> paraItemResponse(i, totais.getOrDefault(i.getId(), new long[2])))
                .toList();

        ResponsavelResponse responsavel = responsavelService.buscar(c.getEmpresaUsername(), usuario);

        return new CampanhaResponse(c.getId(), c.getTitulo(), c.getDescricao(), c.getCategoria(), c.getStatus(),
                c.aceitaDoacoes(), c.getLocalEntrega(), c.getHorarioEntrega(), responsavel, itens,
                c.getCriadoEm(), c.getAtualizadoEm());
    }

    private static ItemResponse paraItemResponse(ItemCampanha item, long[] totais) {
        long prometida = totais[0];
        long entregue = totais[1];
        long restante = Math.max(0, item.getQuantidadeMeta() - prometida - entregue);
        int percentual = (int) Math.min(100, entregue * 100 / item.getQuantidadeMeta());
        return new ItemResponse(item.getId(), item.getNome(), item.getUnidade(), item.getObservacao(),
                item.getQuantidadeMeta(), prometida, entregue, restante, percentual);
    }
}
