package com.integracao.trabalho.usuarios.repository;

import com.integracao.trabalho.usuarios.model.Notificacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificacaoRepository extends JpaRepository<Notificacao, Long> {

    /**
     * Cria uma notificação para cada seguidor da instituição em um único INSERT ... SELECT.
     * O ON CONFLICT torna o consumidor idempotente: se a mesma mensagem (eventoId) chegar de novo,
     * quem já foi avisado é ignorado e só os que faltaram recebem.
     * <p>
     * Os CASTs dizem ao PostgreSQL o tipo dos parâmetros que podem vir nulos.
     *
     * @return quantos seguidores foram avisados agora
     */
    @Modifying
    @Query(value = """
            INSERT INTO notificacoes (evento_id, doador_username, empresa_username, tipo, titulo, mensagem,
                                      campanha_id, local_entrega, horario_entrega, itens)
            SELECT :eventoId, i.doador_username, i.empresa_username, :tipo, :titulo,
                   CAST(:mensagem AS TEXT), CAST(:campanhaId AS BIGINT), CAST(:localEntrega AS VARCHAR),
                   CAST(:horarioEntrega AS VARCHAR), CAST(:itens AS TEXT)
            FROM inscricoes i
            WHERE i.empresa_username = :empresaUsername
            ON CONFLICT (evento_id, doador_username) DO NOTHING
            """, nativeQuery = true)
    int notificarSeguidores(@Param("eventoId") UUID eventoId,
                            @Param("empresaUsername") String empresaUsername,
                            @Param("tipo") String tipo,
                            @Param("titulo") String titulo,
                            @Param("mensagem") String mensagem,
                            @Param("campanhaId") Long campanhaId,
                            @Param("localEntrega") String localEntrega,
                            @Param("horarioEntrega") String horarioEntrega,
                            @Param("itens") String itens);

    List<Notificacao> findTop100ByDoadorUsernameOrderByCriadaEmDesc(String doadorUsername);

    List<Notificacao> findTop100ByDoadorUsernameAndLidaFalseOrderByCriadaEmDesc(String doadorUsername);

    long countByDoadorUsernameAndLidaFalse(String doadorUsername);

    Optional<Notificacao> findByIdAndDoadorUsername(Long id, String doadorUsername);

    @Modifying
    @Query("update Notificacao n set n.lida = true where n.doadorUsername = :doador and n.lida = false")
    int marcarTodasComoLidas(@Param("doador") String doadorUsername);
}
