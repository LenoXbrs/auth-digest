package com.integracao.trabalho.authdonation.service;

import com.integracao.trabalho.authdonation.dto.RegistroUsuarioRequest;
import com.integracao.trabalho.authdonation.dto.UsuarioResponse;
import com.integracao.trabalho.authdonation.exception.RegraNegocioException;
import com.integracao.trabalho.authdonation.model.Perfil;
import com.integracao.trabalho.authdonation.model.TipoPerfil;
import com.integracao.trabalho.authdonation.model.Usuario;
import com.integracao.trabalho.authdonation.repository.PerfilRepository;
import com.integracao.trabalho.authdonation.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PerfilRepository perfilRepository;
    private final DigestService digestService;

    public UsuarioService(UsuarioRepository usuarioRepository,
                          PerfilRepository perfilRepository,
                          DigestService digestService) {
        this.usuarioRepository = usuarioRepository;
        this.perfilRepository = perfilRepository;
        this.digestService = digestService;
    }

    /**
     * Cadastra o usuário guardando apenas o HA1; a senha em texto puro é descartada.
     */
    @Transactional
    public UsuarioResponse registrar(RegistroUsuarioRequest request) {
        if (request.perfil() == TipoPerfil.ADMIN) {
            throw new RegraNegocioException(HttpStatus.FORBIDDEN, "Perfil ADMIN não pode ser auto-cadastrado");
        }
        if (usuarioRepository.existsByUsername(request.username())) {
            throw new RegraNegocioException(HttpStatus.CONFLICT, "Username já cadastrado");
        }
        if (usuarioRepository.existsByEmail(request.email())) {
            throw new RegraNegocioException(HttpStatus.CONFLICT, "E-mail já cadastrado");
        }

        Perfil perfil = perfilRepository.findByNome(request.perfil())
                .orElseThrow(() -> new IllegalStateException("Perfil não encontrado: " + request.perfil()));

        String realm = digestService.getRealm();
        String ha1 = digestService.calcularHa1(request.username(), realm, request.senha());

        Usuario usuario = usuarioRepository.save(
                new Usuario(request.username(), request.email(), ha1, realm, perfil));
        return UsuarioResponse.de(usuario);
    }

    /** Usado pela Donations API para mostrar quem é o responsável por uma campanha. */
    @Transactional(readOnly = true)
    public UsuarioResponse buscarPorUsername(String username) {
        return usuarioRepository.findByUsername(username)
                .filter(Usuario::isAtivo)
                .map(UsuarioResponse::de)
                .orElseThrow(() -> new RegraNegocioException(HttpStatus.NOT_FOUND, "Usuário não encontrado: " + username));
    }
}
