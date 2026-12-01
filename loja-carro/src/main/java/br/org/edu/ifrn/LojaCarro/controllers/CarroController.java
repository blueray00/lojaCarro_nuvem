package br.org.edu.ifrn.LojaCarro.controllers;

import br.org.edu.ifrn.LojaCarro.model.Carro;
import br.org.edu.ifrn.LojaCarro.model.enums.Combustivel;
import br.org.edu.ifrn.LojaCarro.model.enums.Transmissao;
import br.org.edu.ifrn.LojaCarro.model.enums.SituacaoVeiculo;
import br.org.edu.ifrn.LojaCarro.services.CarroService;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/carro")
public class CarroController {

    private final CarroService carroService;

    public CarroController(CarroService carroService) {
        this.carroService = carroService;
    }

    // CADASTRAR VEICULO

    @PostMapping({"", "/salvar"})
    public ResponseEntity<Carro> salvarCarro(
            @RequestBody Carro carro
    ) {

        Carro carroSalvo = carroService.save(carro);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(carroSalvo);
    }

    // LISTAR VEICULOS ATIVOS

    @GetMapping({"", "/listarCarros"})
    public ResponseEntity<List<Carro>> listarCarros() {

        return ResponseEntity.ok(
                carroService.findAll()
        );
    }

    // CONSULTAR VEICULO POR ID

    @GetMapping("/{id}")
    public ResponseEntity<Carro> pesquisarCarroPorId(
            @PathVariable Long id
    ) {

        Optional<Carro> carro =
                carroService.findById(id);

        return carro
                .map(ResponseEntity::ok)
                .orElseGet(() ->
                        ResponseEntity.notFound().build()
                );
    }

    // ATUALIZAR VEICULO

    @PutMapping("/{id}")
    public ResponseEntity<Carro> atualizarCarro(
            @PathVariable Long id,
            @RequestBody Carro carro
    ) {

        carro.setId(id);

        return ResponseEntity.ok(
                carroService.update(carro)
        );
    }

    // EXCLUSAO LOGICA

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletarCarro(
            @PathVariable Long id
    ) {

        carroService.deleteById(id);

        return ResponseEntity.noContent().build();
    }

    // CONSULTAR POR SITUACAO

    @GetMapping("/situacao/{situacao}")
    public ResponseEntity<List<Carro>> pesquisarPorSituacao(
            @PathVariable SituacaoVeiculo situacao
    ) {

        return ResponseEntity.ok(
                carroService.findBySituacao(situacao)
        );
    }

    // FILTRAR VEICULOS

    @GetMapping("/filtrar")
    public ResponseEntity<List<Carro>> filtrarCarros(

            @RequestParam(required = false)
            String marca,

            @RequestParam(required = false)
            String modelo,

            @RequestParam(required = false)
            Integer anoFabricacao,

            @RequestParam(required = false)
            Integer anoModelo,

            @RequestParam(required = false)
            String cor,

            @RequestParam(required = false)
            Integer quilometragemMaxima,

            @RequestParam(required = false)
            Combustivel combustivel,

            @RequestParam(required = false)
            Transmissao transmissao,

            @RequestParam(required = false)
            BigDecimal precoMinimo,

            @RequestParam(required = false)
            BigDecimal precoMaximo,

            @RequestParam(required = false)
            SituacaoVeiculo situacao
    ) {

        List<Carro> carros = carroService.filtrar(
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
        );

        return ResponseEntity.ok(carros);
    }

    // ============================
    // ENDPOINT DE TESTE
    // ============================

    @PostMapping(
            value = "/teste",
            consumes = MediaType.TEXT_PLAIN_VALUE,
            produces = MediaType.TEXT_PLAIN_VALUE
    )
    public ResponseEntity<String> bomDia(
            @RequestBody String nome
    ) {

        return ResponseEntity.ok(
                "Bom dia, " + nome.trim()
        );
    }

    // UPLOAD DE FOTOGRAFIA

    @PostMapping(
            value = "/{id}/fotografia",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<Carro> salvarFotografia(

            @PathVariable Long id,

            @RequestParam("arquivo")
            MultipartFile arquivo
    ) {

        Carro carro = carroService.salvarFotografia(
                id,
                arquivo
        );

        return ResponseEntity.ok(carro);
    }

    // RECUPERAR FOTOGRAFIA

    @GetMapping("/{id}/fotografia")
    public ResponseEntity<Resource> recuperarFotografia(
            @PathVariable Long id
    ) {

        Resource fotografia =
                carroService.recuperarFotografia(id);

        String contentType =
                carroService.identificarContentTypeFotografia(
                        fotografia.getFilename()
                );

        return ResponseEntity.ok()
                .contentType(
                        MediaType.parseMediaType(contentType)
                )
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "inline"
                )
                .header(
                        "X-Content-Type-Options",
                        "nosniff"
                )
                .body(fotografia);
    }
}
