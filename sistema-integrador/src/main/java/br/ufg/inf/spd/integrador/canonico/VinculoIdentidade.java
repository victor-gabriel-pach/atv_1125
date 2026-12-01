package br.ufg.inf.spd.integrador.canonico;

import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

@DatabaseTable(tableName = "vinculo_identidade")
public class VinculoIdentidade {

    @DatabaseField(id = true)
    private String idCanonico;

    @DatabaseField(index = true)
    private String idOrm;

    @DatabaseField(index = true)
    private String idOdm;

    @DatabaseField(index = true)
    private String documentoNormalizado;

    @DatabaseField(canBeNull = false)
    private String ultimaSincronizacao;

    public VinculoIdentidade() {
    }

    public VinculoIdentidade(String idCanonico, String idOrm, String idOdm,
                             String documentoNormalizado, String ultimaSincronizacao) {
        this.idCanonico = idCanonico;
        this.idOrm = idOrm;
        this.idOdm = idOdm;
        this.documentoNormalizado = documentoNormalizado;
        this.ultimaSincronizacao = ultimaSincronizacao;
    }

    public String getIdCanonico() {
        return idCanonico;
    }

    public void setIdCanonico(String idCanonico) {
        this.idCanonico = idCanonico;
    }

    public String getIdOrm() {
        return idOrm;
    }

    public void setIdOrm(String idOrm) {
        this.idOrm = idOrm;
    }

    public String getIdOdm() {
        return idOdm;
    }

    public void setIdOdm(String idOdm) {
        this.idOdm = idOdm;
    }

    public String getDocumentoNormalizado() {
        return documentoNormalizado;
    }

    public void setDocumentoNormalizado(String documentoNormalizado) {
        this.documentoNormalizado = documentoNormalizado;
    }

    public String getUltimaSincronizacao() {
        return ultimaSincronizacao;
    }

    public void setUltimaSincronizacao(String ultimaSincronizacao) {
        this.ultimaSincronizacao = ultimaSincronizacao;
    }

    @Override
    public String toString() {
        return "VinculoIdentidade{idCanonico='" + idCanonico
                + "', idOrm='" + idOrm + "', idOdm='" + idOdm
                + "', ultimaSincronizacao='" + ultimaSincronizacao + "'}";
    }
}
