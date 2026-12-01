package br.ufg.inf.spd.odm.repositorio;

import br.ufg.inf.spd.odm.documento.Destinatario;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface DestinatarioRepository extends MongoRepository<Destinatario, String> {
    Optional<Destinatario> findByDocumentoBase(String documentoBase);
}
