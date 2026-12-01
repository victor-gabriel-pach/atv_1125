package br.ufg.inf.spd.odm.documento;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "centros_distribuicao")
public class CentroDistribuicao {

    @Id
    private String id;

    @Indexed(unique = true)
    private String codigoUnidade;

    private String cidade;
    private int capacidadeDiaria;

    public CentroDistribuicao() {
    }

    public CentroDistribuicao(String codigoUnidade, String cidade, int capacidadeDiaria) {
        this.codigoUnidade = codigoUnidade;
        this.cidade = cidade;
        this.capacidadeDiaria = capacidadeDiaria;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCodigoUnidade() {
        return codigoUnidade;
    }

    public void setCodigoUnidade(String codigoUnidade) {
        this.codigoUnidade = codigoUnidade;
    }

    public String getCidade() {
        return cidade;
    }

    public void setCidade(String cidade) {
        this.cidade = cidade;
    }

    public int getCapacidadeDiaria() {
        return capacidadeDiaria;
    }

    public void setCapacidadeDiaria(int capacidadeDiaria) {
        this.capacidadeDiaria = capacidadeDiaria;
    }
}
