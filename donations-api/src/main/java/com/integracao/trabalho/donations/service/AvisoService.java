package com.integracao.trabalho.donations.service;

import com.integracao.trabalho.donations.dto.AvisoRequest;
import com.integracao.trabalho.donations.dto.AvisoResponse;
import com.integracao.trabalho.donations.exception.ApiException;
import com.integracao.trabalho.donations.mensageria.AvisoPublicadoEvento;
import com.integracao.trabalho.donations.mensageria.PublicadorEventos;
import com.integracao.trabalho.donations.model.Campanha;
import com.integracao.trabalho.donations.repository.CampanhaRepository;
import com.integracao.trabalho.donations.security.UsuarioAutenticado;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** A empresa avisa os seguidores do que está precisando (o "sininho"). */
@Service
public class AvisoService {

    private final CampanhaRepository campanhaRepository;
    private final PublicadorEventos publicador;

    public AvisoService(CampanhaRepository campanhaRepository, PublicadorEventos publicador) {
        this.campanhaRepository = campanhaRepository;
        this.publicador = publicador;
    }

    @Transactional(readOnly = true)
    public AvisoResponse publicar(AvisoRequest request, UsuarioAutenticado empresa) {
        Campanha campanha = request.campanhaId() == null ? null : campanhaDaEmpresa(request.campanhaId(), empresa);

        AvisoPublicadoEvento evento = AvisoPublicadoEvento.de(request, empresa, campanha);
        publicador.avisoPublicado(evento);
        return new AvisoResponse(evento.eventoId(), evento.routingKey(), evento.ocorridoEm());
    }

    private Campanha campanhaDaEmpresa(Long campanhaId, UsuarioAutenticado empresa) {
        Campanha campanha = campanhaRepository.findById(campanhaId)
                .orElseThrow(() -> ApiException.naoEncontrado("Campanha " + campanhaId + " não encontrada"));
        if (!campanha.pertenceA(empresa.username())) {
            throw ApiException.proibido("A campanha " + campanhaId + " não é da sua instituição");
        }
        return campanha;
    }
}
