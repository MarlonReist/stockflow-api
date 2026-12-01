package com.marlondev.stockflow.repositories;

import com.marlondev.stockflow.domain.Colaborador;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ColaboradorRepository extends JpaRepository<Colaborador, Long> {

    @Query("""
            select count(e) > 0 from Colaborador e
            where replace(replace(trim(e.cpf), '.', ''), '-', '') = :documento
            and (:idAtual is null or e.id <> :idAtual)
            """)
    boolean existeOutroCpf(@Param("documento") String documento, @Param("idAtual") Long idAtual);
}
