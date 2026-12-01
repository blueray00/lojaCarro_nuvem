package br.org.edu.ifrn.LojaCarro.repository;

import br.org.edu.ifrn.LojaCarro.model.Carro;
import br.org.edu.ifrn.LojaCarro.model.enums.SituacaoVeiculo;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CarroRepository extends
        JpaRepository<Carro, Long>,
        JpaSpecificationExecutor<Carro> {

    List<Carro> findAllByAtivoTrue();

    Optional<Carro> findByIdAndAtivoTrue(Long id);

    Optional<Carro> findFirstByModeloIgnoreCaseAndAtivoTrue(
            String modelo
    );

    List<Carro> findAllBySituacaoAndAtivoTrue(
            SituacaoVeiculo situacao
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT c FROM Carro c
            WHERE c.id = :id
            AND c.ativo = true
            """)
    Optional<Carro> findByIdAndAtivoTrueForUpdate(
            @Param("id") Long id
    );
}