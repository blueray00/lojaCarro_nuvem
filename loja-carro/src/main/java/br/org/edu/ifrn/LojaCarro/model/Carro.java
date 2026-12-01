package br.org.edu.ifrn.LojaCarro.model;

import br.org.edu.ifrn.LojaCarro.model.enums.Combustivel;
import br.org.edu.ifrn.LojaCarro.model.enums.Transmissao;
import br.org.edu.ifrn.LojaCarro.model.enums.SituacaoVeiculo;
import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "carro")
public class Carro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 100)
    private String marca;

    @Column(length = 100)
    private String modelo;

    private Integer anoFabricacao;

    private Integer anoModelo;

    @Column(length = 50)
    private String cor;

    private Integer quilometragem;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private Combustivel combustivel;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private Transmissao transmissao;

    @Column(precision = 12, scale = 2)
    private BigDecimal preco;

    @Column(length = 2000)
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private SituacaoVeiculo situacao =
            SituacaoVeiculo.DISPONIVEL;

    @Column(length = 255)
    private String fotografia;

    @Column(nullable = false)
    private boolean ativo = true;

    // Construtor padrao
    public Carro() {
    }

    // Construtores mantidos para compatibilidade
    public Carro(String modelo, int ano) {
        this(modelo, ano, 0.0);
    }

    public Carro(String modelo, int ano, double preco) {
        this.modelo = modelo;
        this.anoFabricacao = ano;
        this.anoModelo = ano;
        this.preco = BigDecimal.valueOf(preco);
    }

    // Getters e setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getMarca() {
        return marca;
    }

    public void setMarca(String marca) {
        this.marca = marca;
    }

    public String getModelo() {
        return modelo;
    }

    public void setModelo(String modelo) {
        this.modelo = modelo;
    }

    public Integer getAnoFabricacao() {
        return anoFabricacao;
    }

    public void setAnoFabricacao(Integer anoFabricacao) {
        this.anoFabricacao = anoFabricacao;
    }

    public Integer getAnoModelo() {
        return anoModelo;
    }

    public void setAnoModelo(Integer anoModelo) {
        this.anoModelo = anoModelo;
    }

    public String getCor() {
        return cor;
    }

    public void setCor(String cor) {
        this.cor = cor;
    }

    public Integer getQuilometragem() {
        return quilometragem;
    }

    public void setQuilometragem(Integer quilometragem) {
        this.quilometragem = quilometragem;
    }

    public Combustivel getCombustivel() {
        return combustivel;
    }

    public void setCombustivel(Combustivel combustivel) {
        this.combustivel = combustivel;
    }

    public Transmissao getTransmissao() {
        return transmissao;
    }

    public void setTransmissao(Transmissao transmissao) {
        this.transmissao = transmissao;
    }

    public BigDecimal getPreco() {
        return preco;
    }

    public void setPreco(BigDecimal preco) {
        this.preco = preco;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public SituacaoVeiculo getSituacao() {
        return situacao;
    }

    public void setSituacao(SituacaoVeiculo situacao) {
        this.situacao = situacao;
    }

    public String getFotografia() {
        return fotografia;
    }

    public void setFotografia(String fotografia) {
        this.fotografia = fotografia;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }
}