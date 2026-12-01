package br.ufg.inf.spd.odm.servico;

import br.ufg.inf.spd.odm.documento.Destinatario;
import br.ufg.inf.spd.odm.eventos.PublicadorRedisOdm;
import br.ufg.inf.spd.odm.repositorio.DestinatarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class DestinatarioService {

    private final DestinatarioRepository repository;
    private final PublicadorRedisOdm publicador;

    public DestinatarioService(DestinatarioRepository repository, PublicadorRedisOdm publicador) {
        this.repository = repository;
        this.publicador = publicador;
    }

    public List<Destinatario> listarTodos() {
        return repository.findAll();
    }

    public Destinatario buscarPorId(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Registro inexistente: " + id));
    }

    public Destinatario criar(Destinatario dados, boolean origemIntegrador) {
        if (dados.getOcorrenciaLogistica() == null || dados.getOcorrenciaLogistica().isBlank()) {
            dados.setOcorrenciaLogistica("SEM_OCORRENCIA");
        }
        if (dados.getDocumentoBase() != null && !dados.getDocumentoBase().isBlank()) {
            repository.findByDocumentoBase(dados.getDocumentoBase())
                    .ifPresent(existente -> dados.setId(existente.getId()));
        }

        Destinatario salvo = repository.save(dados);
        if (!origemIntegrador) {
            publicador.publicar("Destinatario", "CREATE", salvo);
        }
        return salvo;
    }

    public Destinatario atualizar(String id, Destinatario dados, boolean origemIntegrador) {
        Destinatario existente = buscarPorId(id);
        if (dados.getPrimeiroNome() != null) {
            existente.setPrimeiroNome(dados.getPrimeiroNome());
        }
        if (dados.getSobrenome() != null) {
            existente.setSobrenome(dados.getSobrenome());
        }
        if (dados.getDocumentoBase() != null && !dados.getDocumentoBase().isBlank()) {
            existente.setDocumentoBase(dados.getDocumentoBase());
        }
        if (dados.getModalidadeAtendimento() != null) {
            existente.setModalidadeAtendimento(dados.getModalidadeAtendimento());
        }
        existente.setAptoDespacho(dados.isAptoDespacho());
        if (dados.getOcorrenciaLogistica() != null && !dados.getOcorrenciaLogistica().isBlank()) {
            existente.setOcorrenciaLogistica(dados.getOcorrenciaLogistica());
        }

        Destinatario atualizado = repository.save(existente);
        if (!origemIntegrador) {
            publicador.publicar("Destinatario", "UPDATE", atualizado);
        }
        return atualizado;
    }

    public void remover(String id, boolean origemIntegrador) {
        repository.findById(id).ifPresent(existente -> {
            repository.deleteById(id);
            if (!origemIntegrador) {
                publicador.publicar("Destinatario", "DELETE", existente);
            }
        });
    }
}
