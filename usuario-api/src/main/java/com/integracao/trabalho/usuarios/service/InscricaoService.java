package com.integracao.trabalho.usuarios.service;

import com.integracao.trabalho.usuarios.dto.InscricaoRequest;
import com.integracao.trabalho.usuarios.dto.InscricaoResponse;
import com.integracao.trabalho.usuarios.dto.SeguidoresResponse;
import com.integracao.trabalho.usuarios.exception.ApiException;
import com.integracao.trabalho.usuarios.integration.AuthApiClient;
import com.integracao.trabalho.usuarios.integration.AuthApiClient.UsuarioAuthResponse;
import com.integracao.trabalho.usuarios.model.Inscricao;
import com.integracao.trabalho.usuarios.repository.InscricaoRepository;
import com.integracao.trabalho.usuarios.security.TipoPerfil;
import com.integracao.trabalho.usuarios.security.UsuarioAutenticado;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Regras de "seguir uma instituição". */
@Service
public class InscricaoService {

    private final InscricaoRepository inscricaoRepository;
    private final AuthApiClient authApiClient;

    public InscricaoService(InscricaoRepository inscricaoRepository, AuthApiClient authApiClient) {
        this.inscricaoRepository = inscricaoRepository;
        this.authApiClient = authApiClient;
    }

    /**
     * O doador passa a seguir a instituição. Antes, pergunta à Auth API se esse usuário existe
     * e se é mesmo uma instituição (perfil EMPRESA).
     */
    @Transactional
    public InscricaoResponse seguir(InscricaoRequest request, UsuarioAutenticado doador) {
        String empresa = request.empresaUsername().trim();

        if (inscricaoRepository.existsByDoadorUsernameAndEmpresaUsername(doador.username(), empresa)) {
            throw ApiException.conflito("Você já segue " + empresa);
        }

        UsuarioAuthResponse usuario = authApiClient.buscarUsuario(empresa, doador.token())
                .orElseThrow(() -> ApiException.naoEncontrado("Instituição " + empresa + " não encontrada"));
        if (!TipoPerfil.EMPRESA.name().equalsIgnoreCase(usuario.perfil())) {
            throw ApiException.naoProcessavel(empresa + " não é uma instituição (perfil EMPRESA). "
                    + "Só é possível seguir instituições");
        }

        try {
            return InscricaoResponse.de(inscricaoRepository.saveAndFlush(new Inscricao(doador.username(), empresa)));
        } catch (DataIntegrityViolationException e) {
            // Dois pedidos iguais ao mesmo tempo: a restrição única do banco segura o segundo.
            throw ApiException.conflito("Você já segue " + empresa);
        }
    }

    @Transactional(readOnly = true)
    public List<InscricaoResponse> minhas(UsuarioAutenticado doador) {
        return inscricaoRepository.findByDoadorUsernameOrderByCriadaEmDesc(doador.username()).stream()
                .map(InscricaoResponse::de)
                .toList();
    }

    @Transactional
    public void deixarDeSeguir(String empresaUsername, UsuarioAutenticado doador) {
        Inscricao inscricao = inscricaoRepository
                .findByDoadorUsernameAndEmpresaUsername(doador.username(), empresaUsername)
                .orElseThrow(() -> ApiException.naoEncontrado("Você não segue " + empresaUsername));
        inscricaoRepository.delete(inscricao);
    }

    /** A própria instituição ou um ADMIN veem quantas pessoas recebem os avisos. */
    @Transactional(readOnly = true)
    public SeguidoresResponse seguidores(String empresaUsername, UsuarioAutenticado usuario) {
        boolean propria = usuario.is(TipoPerfil.EMPRESA) && usuario.username().equals(empresaUsername);
        if (!usuario.isAdmin() && !propria) {
            throw ApiException.proibido("Apenas a própria instituição ou um ADMIN podem ver os seguidores");
        }
        return new SeguidoresResponse(empresaUsername, inscricaoRepository.countByEmpresaUsername(empresaUsername));
    }
}
