package br.org.edu.ifrn.LojaCarro.adm.controller;

import br.org.edu.ifrn.LojaCarro.adm.dto.OperacaoAdmRequest;
import br.org.edu.ifrn.LojaCarro.adm.dto.OperacaoAdmResponse;
import br.org.edu.ifrn.LojaCarro.adm.service.AdmService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/adm")
public class AdmController {

    private final AdmService admService;

    public AdmController(AdmService admService) {
        this.admService = admService;
    }

    @GetMapping("/teste")
    public String testar() {
        return admService.verificarAcesso();
    }

    @PostMapping("/operacoes")
    @ResponseStatus(HttpStatus.CREATED)
    public OperacaoAdmResponse registrarOperacao(
            @RequestBody OperacaoAdmRequest request) {

        return admService.registrarOperacao(request);
    }

    @GetMapping("/operacoes")
    public List<OperacaoAdmResponse> listarOperacoes() {
        return admService.listarOperacoes();
    }

    @GetMapping("/operacoes/{id}")
    public OperacaoAdmResponse buscarOperacaoPorId(@PathVariable Long id) {
        return admService.buscarOperacaoPorId(id);
    }
}
