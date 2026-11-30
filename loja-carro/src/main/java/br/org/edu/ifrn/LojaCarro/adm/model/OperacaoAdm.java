package br.org.edu.ifrn.LojaCarro.adm.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "operacoes_adm")
public class OperacaoAdm {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, length = 36)
    private String eventoId;

    private Long usuarioId;

    private String modulo;

    private String acao;

    @Column(length = 1000)
    private String descricao;

    private String status;

    private LocalDateTime dataHora;

    public OperacaoAdm() {
    }

    public OperacaoAdm(String eventoId, Long usuarioId, String modulo,
                       String acao, String descricao, String status,
                       LocalDateTime dataHora) {
        this.eventoId = eventoId;
        this.usuarioId = usuarioId;
        this.modulo = modulo;
        this.acao = acao;
        this.descricao = descricao;
        this.status = status;
        this.dataHora = dataHora;
    }

    public Long getId() {
        return id;
    }

    public String getEventoId() {
        return eventoId;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public String getModulo() {
        return modulo;
    }

    public String getAcao() {
        return acao;
    }

    public String getDescricao() {
        return descricao;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getDataHora() {
        return dataHora;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void confirmar() {
        this.status = "CONFIRMADO";
    }
}