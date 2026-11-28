package com.integracao.trabalho.usuarios.repository;

import com.integracao.trabalho.usuarios.model.Inscricao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InscricaoRepository extends JpaRepository<Inscricao, Long> {

    boolean existsByDoadorUsernameAndEmpresaUsername(String doadorUsername, String empresaUsername);

    Optional<Inscricao> findByDoadorUsernameAndEmpresaUsername(String doadorUsername, String empresaUsername);

    List<Inscricao> findByDoadorUsernameOrderByCriadaEmDesc(String doadorUsername);

    /** Quem segue a instituição: é a lista de quem deve ser avisado de uma campanha nova. */
    List<Inscricao> findByEmpresaUsername(String empresaUsername);

    long countByEmpresaUsername(String empresaUsername);
}
