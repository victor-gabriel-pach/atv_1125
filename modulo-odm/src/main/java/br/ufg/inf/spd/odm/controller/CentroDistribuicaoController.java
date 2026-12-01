package br.ufg.inf.spd.odm.controller;

import br.ufg.inf.spd.odm.documento.CentroDistribuicao;
import br.ufg.inf.spd.odm.repositorio.CentroDistribuicaoRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/centros")
public class CentroDistribuicaoController {

    private final CentroDistribuicaoRepository repository;

    public CentroDistribuicaoController(CentroDistribuicaoRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<CentroDistribuicao> listar() {
        return repository.findAll();
    }

    @PostMapping
    public CentroDistribuicao cadastrar(@RequestBody CentroDistribuicao centro) {
        return repository.save(centro);
    }
}
