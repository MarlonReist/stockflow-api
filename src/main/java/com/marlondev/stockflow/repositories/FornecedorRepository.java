package com.marlondev.stockflow.repositories;

import com.marlondev.stockflow.domain.Fornecedor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FornecedorRepository extends JpaRepository<Fornecedor, Long> {

    @Query("""
            select count(e) > 0 from Fornecedor e
            where upper(replace(replace(replace(trim(e.cnpj), '.', ''), '/', ''), '-', '')) = :documento
            and (:idAtual is null or e.id <> :idAtual)
            """)
    boolean existeOutroCnpj(@Param("documento") String documento, @Param("idAtual") Long idAtual);
}
