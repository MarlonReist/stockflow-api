package com.marlondev.stockflow.repositories;

import com.marlondev.stockflow.domain.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    @Query("""
            select count(e) > 0 from Cliente e
            where replace(replace(trim(e.cpf), '.', ''), '-', '') = :documento
            and (:idAtual is null or e.id <> :idAtual)
            """)
    boolean existeOutroCpf(@Param("documento") String documento, @Param("idAtual") Long idAtual);

    @Query("""
            select count(e) > 0 from Cliente e
            where upper(replace(replace(replace(trim(e.cnpj), '.', ''), '/', ''), '-', '')) = :documento
            and (:idAtual is null or e.id <> :idAtual)
            """)
    boolean existeOutroCnpj(@Param("documento") String documento, @Param("idAtual") Long idAtual);
}
