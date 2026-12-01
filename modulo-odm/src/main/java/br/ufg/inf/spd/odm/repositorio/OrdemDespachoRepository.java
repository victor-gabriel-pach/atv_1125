package br.ufg.inf.spd.odm.repositorio;

import br.ufg.inf.spd.odm.documento.OrdemDespacho;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface OrdemDespachoRepository extends MongoRepository<OrdemDespacho, String> {
}
