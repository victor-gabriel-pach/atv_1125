package br.ufg.inf.spd.odm.documento;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "ordens_despacho")
public class OrdemDespacho {

    @Id
    private String id;

    private String destinatarioId;
    private String centroDistribuicaoId;
    private String codigoRastreio;
    private String dataPrevistaEntrega;

    public OrdemDespacho() {
    }

    public OrdemDespacho(String destinatarioId, String centroDistribuicaoId,
                         String codigoRastreio, String dataPrevistaEntrega) {
        this.destinatarioId = destinatarioId;
        this.centroDistribuicaoId = centroDistribuicaoId;
        this.codigoRastreio = codigoRastreio;
        this.dataPrevistaEntrega = dataPrevistaEntrega;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getDestinatarioId() {
        return destinatarioId;
    }

    public void setDestinatarioId(String destinatarioId) {
        this.destinatarioId = destinatarioId;
    }

    public String getCentroDistribuicaoId() {
        return centroDistribuicaoId;
    }

    public void setCentroDistribuicaoId(String centroDistribuicaoId) {
        this.centroDistribuicaoId = centroDistribuicaoId;
    }

    public String getCodigoRastreio() {
        return codigoRastreio;
    }

    public void setCodigoRastreio(String codigoRastreio) {
        this.codigoRastreio = codigoRastreio;
    }

    public String getDataPrevistaEntrega() {
        return dataPrevistaEntrega;
    }

    public void setDataPrevistaEntrega(String dataPrevistaEntrega) {
        this.dataPrevistaEntrega = dataPrevistaEntrega;
    }
}
