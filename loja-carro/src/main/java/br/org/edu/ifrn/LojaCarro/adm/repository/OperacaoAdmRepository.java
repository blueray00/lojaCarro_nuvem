package br.org.edu.ifrn.LojaCarro.adm.repository;

import br.org.edu.ifrn.LojaCarro.adm.model.OperacaoAdm;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OperacaoAdmRepository extends JpaRepository<OperacaoAdm, Long> {

    List<OperacaoAdm> findAllByOrderByDataHoraDesc();

    Optional<OperacaoAdm> findByEventoId(String eventoId);
}