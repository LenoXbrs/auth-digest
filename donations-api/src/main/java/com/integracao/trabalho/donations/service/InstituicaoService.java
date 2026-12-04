package com.integracao.trabalho.donations.service;

import com.integracao.trabalho.donations.dto.InstituicaoRequest;
import com.integracao.trabalho.donations.dto.InstituicaoResponse;
import com.integracao.trabalho.donations.exception.ApiException;
import com.integracao.trabalho.donations.model.Instituicao;
import com.integracao.trabalho.donations.repository.InstituicaoRepository;
import com.integracao.trabalho.donations.security.UsuarioAutenticado;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;

@Service
public class InstituicaoService {

    private final InstituicaoRepository instituicaoRepository;

    public InstituicaoService(InstituicaoRepository instituicaoRepository) {
        this.instituicaoRepository = instituicaoRepository;
    }

    @Transactional
    public InstituicaoResponse salvarMinha(InstituicaoRequest request, UsuarioAutenticado empresa) {
        String telefone = vazioComoNulo(request.telefone());
        if (telefone != null && !Telefone.valido(telefone)) {
            throw ApiException.invalido("Telefone deve ter DDD e 10 ou 11 dígitos");
        }
        Instituicao instituicao = instituicaoRepository.findByUsername(empresa.username())
                .orElseGet(() -> new Instituicao(empresa.username()));
        instituicao.atualizarDados(request.nome().trim(), digitosOuNulo(request.cnpj()),
                telefone == null ? null : Telefone.somenteDigitos(telefone),
                vazioComoNulo(request.horarioAtendimento()));
        instituicao.atualizarEndereco(Telefone.somenteDigitos(request.cep()), request.logradouro().trim(),
                request.numero().trim(), vazioComoNulo(request.complemento()), request.bairro().trim(),
                request.cidade().trim(), request.uf().toUpperCase(Locale.ROOT));
        return InstituicaoResponse.de(instituicaoRepository.saveAndFlush(instituicao));
    }

    @Transactional(readOnly = true)
    public InstituicaoResponse buscar(String username) {
        return instituicaoRepository.findByUsername(username)
                .map(InstituicaoResponse::de)
                .orElseThrow(() -> ApiException.naoEncontrado(
                        "Instituição " + username + " ainda não cadastrou seus dados"));
    }

    @Transactional(readOnly = true)
    public Optional<Instituicao> buscarEntidade(String username) {
        return instituicaoRepository.findByUsername(username);
    }

    private static String digitosOuNulo(String valor) {
        String digitos = Telefone.somenteDigitos(valor);
        return digitos.isEmpty() ? null : digitos;
    }

    private static String vazioComoNulo(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
