package br.org.edu.ifrn.LojaCarro.services;

import br.org.edu.ifrn.LojaCarro.CarroException;
import br.org.edu.ifrn.LojaCarro.model.Carro;
import br.org.edu.ifrn.LojaCarro.model.enums.SituacaoVeiculo;
import br.org.edu.ifrn.LojaCarro.repository.CarroRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import br.org.edu.ifrn.LojaCarro.model.enums.Combustivel;
import br.org.edu.ifrn.LojaCarro.model.enums.Transmissao;
import br.org.edu.ifrn.LojaCarro.repository.specification.CarroSpecification;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import br.org.edu.ifrn.LojaCarro.exception.VeiculoNaoEncontradoException;

@Service
public class CarroService {

    private final CarroRepository carroRepository;
    private final LogService logService;
    private final FotografiaService fotografiaService;

    public CarroService(
            CarroRepository carroRepository,
            LogService logService,
            FotografiaService fotografiaService
    ) {
        this.carroRepository = carroRepository;
        this.logService = logService;
        this.fotografiaService = fotografiaService;
    }

    // ============================
    // CADASTRO
    // ============================

    @Transactional
    public Carro save(Carro carro, MultipartFile arquivo) {

        validarCarro(carro);

        if (arquivo == null || arquivo.isEmpty()) {
            erroValidacao("A fotografia do veiculo e obrigatoria.");
        }

        carro.setId(null);
        carro.setAtivo(true);

        String fotografia = fotografiaService.salvar(arquivo);

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCompletion(int status) {

                        if (status == STATUS_ROLLED_BACK) {
                            excluirFotografiaComSeguranca(fotografia);
                        }
                    }
                }
        );

        carro.setFotografia(fotografia);

        Carro carroSalvo = carroRepository.save(carro);

        logService.info(
                "CADASTRO",
                "CARRO",
                carroSalvo.getId(),
                "SUCESSO",
                resumo(carroSalvo)
        );

        return carroSalvo;
    }


    // ============================
    // CONSULTA POR ID
    // ============================

    public Optional<Carro> findById(Long id) {

        validarId(id);

        Optional<Carro> carro =
                carroRepository.findByIdAndAtivoTrue(id);

        if (carro.isPresent()) {

            logService.info(
                    "CONSULTA",
                    "CARRO",
                    id,
                    "SUCESSO",
                    resumo(carro.get())
            );

        } else {

            logService.warn(
                    "CONSULTA",
                    "CARRO",
                    id,
                    "ERRO",
                    "CARRO NAO ENCONTRADO"
            );
        }

        return carro;
    }

    // ============================
    // LISTAGEM
    // ============================

    public List<Carro> findAll() {

        List<Carro> carros =
                carroRepository.findAllByAtivoTrue();

        logService.info(
                "LISTAGEM",
                "CARROS",
                null,
                "SUCESSO",
                "QUANTIDADE: " + carros.size()
        );

        return carros;
    }

    // ============================
    // CONSULTA POR MODELO
    // ============================

    public Optional<Carro> findByModelo(String modelo) {

        validarModelo(modelo);

        Optional<Carro> carro =
                carroRepository
                        .findFirstByModeloIgnoreCaseAndAtivoTrue(
                                modelo.trim()
                        );

        if (carro.isPresent()) {

            logService.info(
                    "CONSULTA",
                    "CARRO",
                    carro.get().getId(),
                    "SUCESSO",
                    resumo(carro.get())
            );

        } else {

            logService.warn(
                    "CONSULTA",
                    "CARRO",
                    null,
                    "ERRO",
                    "CARRO NAO ENCONTRADO | MODELO: "
                            + modelo
            );
        }

        return carro;
    }

    // ============================
    // CONSULTA POR SITUACAO
    // ============================

    public List<Carro> findBySituacao(
            SituacaoVeiculo situacao
    ) {

        List<Carro> carros = carroRepository
                .findAllBySituacaoAndAtivoTrue(situacao);

        logService.info(
                "LISTAGEM",
                "CARROS",
                null,
                "SUCESSO",
                "SITUACAO: " + situacao
                        + " | QUANTIDADE: " + carros.size()
        );

        return carros;
    }


    // ============================
    // FILTROS DINAMICOS
    // ============================

    @Transactional(readOnly = true)
    public List<Carro> filtrar(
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

        if (precoMinimo != null
                && precoMinimo.signum() < 0) {

            erroValidacao(
                    "O preco minimo nao pode ser negativo."
            );
        }

        if (precoMaximo != null
                && precoMaximo.signum() < 0) {

            erroValidacao(
                    "O preco maximo nao pode ser negativo."
            );
        }

        if (precoMinimo != null
                && precoMaximo != null
                && precoMinimo.compareTo(precoMaximo) > 0) {

            erroValidacao(
                    "O preco minimo nao pode ser maior "
                            + "que o preco maximo."
            );
        }

        if (quilometragemMaxima != null
                && quilometragemMaxima < 0) {

            erroValidacao(
                    "A quilometragem maxima nao pode "
                            + "ser negativa."
            );
        }

        int anoAtual = LocalDate.now().getYear();

        if (anoFabricacao != null
                && (anoFabricacao < 1886
                || anoFabricacao > anoAtual)) {

            erroValidacao(
                    "Ano de fabricacao invalido."
            );
        }

        if (anoModelo != null
                && (anoModelo < 1886
                || anoModelo > anoAtual + 1)) {

            erroValidacao(
                    "Ano do modelo invalido."
            );
        }

        List<Carro> carros = carroRepository.findAll(
                CarroSpecification.filtrar(
                        marca,
                        modelo,
                        anoFabricacao,
                        anoModelo,
                        cor,
                        quilometragemMaxima,
                        combustivel,
                        transmissao,
                        precoMinimo,
                        precoMaximo,
                        situacao
                )
        );

        logService.info(
                "FILTRAGEM",
                "CARROS",
                null,
                "SUCESSO",
                "QUANTIDADE: " + carros.size()
        );

        return carros;
    }

    // ============================
    // ATUALIZACAO
    // ============================

    @Transactional
    public Carro update(Carro dados) {

        validarId(dados.getId());

        Carro carro = localizarCarroPorIdParaAlteracao(dados.getId());

        validarCarro(dados);

        String dadosAnteriores = resumo(carro);

        carro.setMarca(dados.getMarca());
        carro.setModelo(dados.getModelo());
        carro.setAnoFabricacao(dados.getAnoFabricacao());
        carro.setAnoModelo(dados.getAnoModelo());
        carro.setCor(dados.getCor());
        carro.setQuilometragem(dados.getQuilometragem());
        carro.setCombustivel(dados.getCombustivel());
        carro.setTransmissao(dados.getTransmissao());
        carro.setPreco(dados.getPreco());
        carro.setDescricao(dados.getDescricao());
        carro.setSituacao(dados.getSituacao());

        Carro carroAtualizado =
                carroRepository.save(carro);

        logService.info(
                "ATUALIZACAO",
                "CARRO",
                carroAtualizado.getId(),
                "SUCESSO",
                "ANTES: " + dadosAnteriores
                        + " | DEPOIS: "
                        + resumo(carroAtualizado)
        );

        return carroAtualizado;
    }

    // ============================
    // EXCLUSAO LOGICA
    // ============================

    @Transactional
    public void deleteById(Long id) {

        validarId(id);

        Carro carro = localizarCarroPorIdParaAlteracao(id);

        carro.setAtivo(false);

        carroRepository.save(carro);

        logService.info(
                "EXCLUSAO",
                "CARRO",
                id,
                "SUCESSO",
                "EXCLUSAO LOGICA | " + resumo(carro)
        );
    }

    // ============================
    // METODOS LEGADOS
    // ============================

    public Carro saveFromLegacy(
            String modelo,
            double preco
    ) {

        throw new CarroException(
                "Cadastro simplificado desativado. "
                        + "Informe todos os dados obrigatorios "
                        + "do veiculo."
        );
    }

    @Transactional
    public Carro updateByModelo(
            String modelo,
            double preco
    ) {

        Carro carro = localizarCarroPorModelo(modelo);

        if (!Double.isFinite(preco)) {
            throw new CarroException("Preco invalido.");
        }

        BigDecimal novoPreco =
                BigDecimal.valueOf(preco);

        validarPreco(novoPreco);

        BigDecimal precoAnterior = carro.getPreco();

        carro.setPreco(novoPreco);

        Carro carroAtualizado =
                carroRepository.save(carro);

        logService.info(
                "ATUALIZACAO",
                "CARRO",
                carroAtualizado.getId(),
                "SUCESSO",
                "MODELO: " + carroAtualizado.getModelo()
                        + " | PRECO ANTERIOR: "
                        + precoAnterior
                        + " | PRECO NOVO: "
                        + novoPreco
        );

        return carroAtualizado;
    }

    @Transactional
    public Carro deleteByModelo(String modelo) {

        Carro carro = localizarCarroPorModelo(modelo);

        deleteById(carro.getId());

        return carro;
    }

    // ============================
    // METODOS AUXILIARES
    // ============================

    private Carro localizarCarroPorId(Long id) {

        return carroRepository.findByIdAndAtivoTrue(id)
                .orElseThrow(() ->
                        new VeiculoNaoEncontradoException(
                                "Veiculo nao encontrado com ID: " + id
                        )
                );
    }

    private Carro localizarCarroPorIdParaAlteracao(Long id) {

        return carroRepository
                .findByIdAndAtivoTrueForUpdate(id)
                .orElseThrow(() ->
                        new VeiculoNaoEncontradoException(
                                "Veiculo nao encontrado com ID: " + id
                        )
                );
    }

    private Carro localizarCarroPorModelo(String modelo) {

        return carroRepository
                .findFirstByModeloIgnoreCaseAndAtivoTrue(modelo)
                .orElseThrow(() ->
                        new VeiculoNaoEncontradoException(
                                "Veiculo nao encontrado com modelo: " + modelo
                        )
                );
    }

    // ============================
    // VALIDACOES
    // ============================

    private void validarId(Long id) {

        if (id == null || id <= 0) {
            erroValidacao("ID do carro invalido.");
        }
    }

    private void validarModelo(String modelo) {

        validarTexto(modelo, "Modelo", 100);
    }

    private void validarPreco(BigDecimal preco) {

        if (preco == null
                || preco.compareTo(BigDecimal.ZERO) <= 0) {

            erroValidacao(
                    "O preco deve ser maior que zero."
            );
        }

        if (preco.compareTo(
                new BigDecimal("9999999999.99")) > 0
                || preco.stripTrailingZeros().scale() > 2) {

            erroValidacao(
                    "Preco fora do limite permitido "
                            + "ou com mais de duas casas decimais."
            );
        }
    }

    private void validarCarro(Carro carro) {

        validarTexto(carro.getMarca(), "Marca", 100);

        validarModelo(carro.getModelo());

        validarTexto(carro.getCor(), "Cor", 50);

        validarTexto(
                carro.getDescricao(),
                "Descricao",
                2000
        );

        validarPreco(carro.getPreco());

        int anoAtual = LocalDate.now().getYear();

        if (carro.getAnoFabricacao() == null
                || carro.getAnoFabricacao() < 1886
                || carro.getAnoFabricacao() > anoAtual) {

            erroValidacao(
                    "Ano de fabricacao invalido."
            );
        }

        if (carro.getAnoModelo() == null
                || carro.getAnoModelo()
                < carro.getAnoFabricacao()
                || carro.getAnoModelo() > anoAtual + 1) {

            erroValidacao(
                    "Ano do modelo invalido."
            );
        }

        if (carro.getQuilometragem() == null
                || carro.getQuilometragem() < 0) {

            erroValidacao(
                    "Quilometragem invalida."
            );
        }

        if (carro.getCombustivel() == null) {

            erroValidacao(
                    "Informe o tipo de combustivel."
            );
        }

        if (carro.getTransmissao() == null) {

            erroValidacao(
                    "Informe o tipo de transmissao."
            );
        }

        if (carro.getSituacao() == null) {

            erroValidacao(
                    "Informe a situacao do veiculo."
            );
        }
    }

    private void validarTexto(
            String valor,
            String campo,
            int tamanhoMaximo
    ) {

        if (valor == null || valor.isBlank()) {

            erroValidacao(
                    campo + " nao pode estar vazio."
            );
        }

        if (valor.length() > tamanhoMaximo) {

            erroValidacao(
                    campo + " deve ter no maximo "
                            + tamanhoMaximo
                            + " caracteres."
            );
        }
    }

    private void erroValidacao(String mensagem) {

        logService.error(
                "VALIDACAO",
                "CARRO",
                null,
                "ERRO",
                mensagem
        );

        throw new CarroException(mensagem);
    }

    // ============================
    // RESUMO PARA LOGS
    // ============================

    private String resumo(Carro carro) {

        return "MARCA: " + carro.getMarca()
                + " | MODELO: " + carro.getModelo()
                + " | ANO FABRICACAO: "
                + carro.getAnoFabricacao()
                + " | ANO MODELO: "
                + carro.getAnoModelo()
                + " | PRECO: " + carro.getPreco()
                + " | SITUACAO: " + carro.getSituacao()
                + " | ATIVO: " + carro.isAtivo();
    }


    // ============================
    // UPLOAD DE FOTOGRAFIA
    // ============================

    @Transactional
    public Carro salvarFotografia(
            Long id,
            MultipartFile arquivo
    ) {

        validarId(id);

        Carro carro = localizarCarroPorIdParaAlteracao(id);

        String fotografiaAnterior = carro.getFotografia();

        String novaFotografia = fotografiaService.salvar(arquivo);

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCompletion(int status) {

                        if (status == STATUS_COMMITTED) {

                            // Remove a fotografia anterior
                            // somente apos confirmar a transacao.
                            excluirFotografiaComSeguranca(
                                    fotografiaAnterior
                            );

                        } else if (status == STATUS_ROLLED_BACK) {

                            // Remove o novo arquivo caso
                            // a transacao seja desfeita.
                            excluirFotografiaComSeguranca(
                                    novaFotografia
                            );
                        }
                    }
                }
        );

        carro.setFotografia(novaFotografia);

        Carro atualizado = carroRepository.save(carro);

        logService.info(
                "UPLOAD_FOTOGRAFIA",
                "CARRO",
                id,
                "SUCESSO",
                "Fotografia associada: " + novaFotografia
        );

        return atualizado;
    }

    private void excluirFotografiaComSeguranca(
            String nomeArquivo
    ) {

        try {
            fotografiaService.excluir(nomeArquivo);

        } catch (RuntimeException e) {

            org.slf4j.LoggerFactory
                    .getLogger(CarroService.class)
                    .warn(
                            "Nao foi possivel excluir a fotografia: {}",
                            nomeArquivo,
                            e
                    );
        }
    }


    // ============================
    // RECUPERAR FOTOGRAFIA
    // ============================

    @Transactional(readOnly = true)
    public Resource recuperarFotografia(Long id) {

        validarId(id);

        Carro carro = localizarCarroPorId(id);

        String nomeArquivo = carro.getFotografia();

        if (nomeArquivo == null || nomeArquivo.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Este veiculo nao possui fotografia."
            );
        }

        return fotografiaService.recuperar(nomeArquivo);
    }

    public String identificarContentTypeFotografia(
            String nomeArquivo
    ) {
        return fotografiaService.identificarContentType(
                nomeArquivo
        );
    }
}