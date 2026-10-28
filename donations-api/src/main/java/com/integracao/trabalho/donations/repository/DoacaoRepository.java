package com.integracao.trabalho.donations.repository;

import com.integracao.trabalho.donations.model.Doacao;
import com.integracao.trabalho.donations.model.StatusDoacao;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DoacaoRepository extends JpaRepository<Doacao, Long> {

    @EntityGraph(attributePaths = {"item", "item.campanha"})
    @Query("select d from Doacao d where d.id = :id")
    Optional<Doacao> buscarCompleta(@Param("id") Long id);

    @EntityGraph(attributePaths = {"item", "item.campanha"})
    List<Doacao> findByDoadorUsernameOrderByCriadoEmDesc(String doadorUsername);

    @EntityGraph(attributePaths = {"item", "item.campanha"})
    @Query("select d from Doacao d where d.item.campanha.id = :campanhaId order by d.criadoEm desc")
    List<Doacao> listarDaCampanha(@Param("campanhaId") Long campanhaId);

    @EntityGraph(attributePaths = {"item", "item.campanha"})
    @Query("select d from Doacao d order by d.criadoEm desc")
    List<Doacao> listarTodas();

    /** Totais por item e status de uma campanha, numa consulta só. */
    @Query("""
            select new com.integracao.trabalho.donations.repository.TotalPorItem(d.item.id, d.status, sum(d.quantidade))
            from Doacao d
            where d.item.campanha.id = :campanhaId
            group by d.item.id, d.status
            """)
    List<TotalPorItem> totaisDaCampanha(@Param("campanhaId") Long campanhaId);

    /** Devolve null quando não há doações do item nesse status. */
    @Query("select sum(d.quantidade) from Doacao d where d.item.id = :itemId and d.status = :status")
    Long somarQuantidade(@Param("itemId") Long itemId, @Param("status") StatusDoacao status);

    boolean existsByItemId(Long itemId);

    @Query("select count(d) > 0 from Doacao d where d.item.campanha.id = :campanhaId")
    boolean existeDoacaoNaCampanha(@Param("campanhaId") Long campanhaId);
}
