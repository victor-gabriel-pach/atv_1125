package br.ufg.inf.spd.odm.controller;

import br.ufg.inf.spd.odm.documento.Destinatario;
import br.ufg.inf.spd.odm.servico.DestinatarioService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/destinatarios")
public class DestinatarioController {

    private final DestinatarioService service;

    public DestinatarioController(DestinatarioService service) {
        this.service = service;
    }

    @GetMapping
    public List<Destinatario> listar() {
        return service.listarTodos();
    }

    @GetMapping("/{id}")
    public Destinatario buscar(@PathVariable("id") String id) {
        return service.buscarPorId(id);
    }

    @PostMapping
    public Destinatario salvar(
            @RequestBody Destinatario destinatario,
            @RequestParam(name = "sincronizado", defaultValue = "false") boolean sincronizado) {
        return service.criar(destinatario, sincronizado);
    }

    @PutMapping("/{id}")
    public Destinatario atualizar(
            @PathVariable("id") String id,
            @RequestBody Destinatario destinatario,
            @RequestParam(name = "sincronizado", defaultValue = "false") boolean sincronizado) {
        return service.atualizar(id, destinatario, sincronizado);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(
            @PathVariable("id") String id,
            @RequestParam(name = "sincronizado", defaultValue = "false") boolean sincronizado) {
        service.remover(id, sincronizado);
        return ResponseEntity.noContent().build();
    }
}
