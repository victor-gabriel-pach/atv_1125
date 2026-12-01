package br.ufg.inf.spd.odm.repositorio;

import br.ufg.inf.spd.odm.documento.CentroDistribuicao;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface CentroDistribuicaoRepository extends MongoRepository<CentroDistribuicao, String> {
}
