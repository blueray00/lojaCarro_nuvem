package br.org.edu.ifrn.LojaCarro.repository.specification;

import br.org.edu.ifrn.LojaCarro.model.Carro;
import br.org.edu.ifrn.LojaCarro.model.enums.Combustivel;
import br.org.edu.ifrn.LojaCarro.model.enums.Transmissao;
import br.org.edu.ifrn.LojaCarro.model.enums.SituacaoVeiculo;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CarroSpecification {

    public static Specification<Carro> filtrar(
            String marca,
            String modelo,
            Integer anoFabricacao,
            Integer anoModelo,
            String cor,
            Integer quilometragemMaxima,
            Combustivel combustivel,
            Transmissao transmissao,
            BigDecimal precoMinimo,
            BigDecimal precoMaximo,
            SituacaoVeiculo situacao
    ) {

        return (root, query, cb) -> {

            List<Predicate> filtros = new ArrayList<>();

            // Somente veiculos ativos
            filtros.add(cb.isTrue(root.get("ativo")));

            if (marca != null && !marca.isBlank()) {
                filtros.add(cb.like(
                        cb.lower(root.get("marca")),
                        padraoBusca(marca),
                        '\\'
                ));
            }

            if (modelo != null && !modelo.isBlank()) {
                filtros.add(cb.like(
                        cb.lower(root.get("modelo")),
                        padraoBusca(modelo),
                        '\\'
                ));
            }

            if (anoFabricacao != null) {
                filtros.add(cb.equal(
                        root.get("anoFabricacao"),
                        anoFabricacao
                ));
            }

            if (anoModelo != null) {
                filtros.add(cb.equal(
                        root.get("anoModelo"),
                        anoModelo
                ));
            }

            if (cor != null && !cor.isBlank()) {
                filtros.add(cb.like(
                        cb.lower(root.get("cor")),
                        padraoBusca(cor),
                        '\\'
                ));
            }

            if (quilometragemMaxima != null) {
                filtros.add(cb.lessThanOrEqualTo(
                        root.<Integer>get("quilometragem"),
                        quilometragemMaxima
                ));
            }

            if (combustivel != null) {
                filtros.add(cb.equal(
                        root.get("combustivel"),
                        combustivel
                ));
            }

            if (transmissao != null) {
                filtros.add(cb.equal(
                        root.get("transmissao"),
                        transmissao
                ));
            }

            if (precoMinimo != null) {
                filtros.add(cb.greaterThanOrEqualTo(
                        root.<BigDecimal>get("preco"),
                        precoMinimo
                ));
            }

            if (precoMaximo != null) {
                filtros.add(cb.lessThanOrEqualTo(
                        root.<BigDecimal>get("preco"),
                        precoMaximo
                ));
            }

            if (situacao != null) {
                filtros.add(cb.equal(
                        root.get("situacao"),
                        situacao
                ));
            }

            return cb.and(
                    filtros.toArray(new Predicate[0])
            );
        };
    }

    private static String padraoBusca(String texto) {

        String valor = texto.trim()
                .toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");

        return "%" + valor + "%";
    }
}
