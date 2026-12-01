package br.org.edu.ifrn.LojaCarro.repository;

import br.org.edu.ifrn.LojaCarro.model.Agendamento;
import br.org.edu.ifrn.LojaCarro.model.enums.StatusAgendamento;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AgendamentoRepository
        extends JpaRepository<Agendamento, Long> {

    List<Agendamento>
    findAllByClienteIdOrderByInicioAsc(Long clienteId);

    List<Agendamento> findAllByOrderByInicioAsc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT a FROM Agendamento a
            WHERE a.id = :id
            """)
    Optional<Agendamento> buscarParaAlteracao(
            @Param("id") Long id
    );

    @Query("""
            SELECT COUNT(a)
            FROM Agendamento a
            WHERE a.carro.id = :carroId
              AND a.status = :status
              AND a.inicio < :fim
              AND a.fim > :inicio
            """)
    long contarConflitos(
            @Param("carroId") Long carroId,
            @Param("inicio") LocalDateTime inicio,
            @Param("fim") LocalDateTime fim,
            @Param("status") StatusAgendamento status
    );

    @Query("""
            SELECT a FROM Agendamento a
            WHERE a.carro.id = :carroId
              AND a.status = :status
              AND a.inicio < :fim
              AND a.fim > :inicio
            ORDER BY a.inicio
            """)
    List<Agendamento> buscarOcupados(
            @Param("carroId") Long carroId,
            @Param("inicio") LocalDateTime inicio,
            @Param("fim") LocalDateTime fim,
            @Param("status") StatusAgendamento status
    );

    @Query("""
            SELECT a FROM Agendamento a
            WHERE (:carroId IS NULL
                   OR a.carro.id = :carroId)
              AND a.inicio >= :inicio
              AND a.inicio < :fim
            ORDER BY a.inicio
            """)
    List<Agendamento> filtrarPorPeriodo(
            @Param("carroId") Long carroId,
            @Param("inicio") LocalDateTime inicio,
            @Param("fim") LocalDateTime fim
    );

    List<Agendamento>
    findAllByCarroIdOrderByInicioAsc(Long carroId);
}