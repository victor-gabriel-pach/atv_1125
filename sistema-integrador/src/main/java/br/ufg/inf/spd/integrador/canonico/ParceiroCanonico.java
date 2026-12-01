package br.ufg.inf.spd.integrador.canonico;

import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

@DatabaseTable(tableName = "parceiro_canonico")
public class ParceiroCanonico {

    @DatabaseField(id = true)
    private String idCanonico;

    @DatabaseField(canBeNull = false)
    private String primeiroNome;

    @DatabaseField
    private String sobrenome;

    @DatabaseField(canBeNull = false)
    private String nomeCompleto;

    @DatabaseField(canBeNull = false)
    private String documentoNormalizado;

    @DatabaseField
    private String documentoOriginal;

    @DatabaseField
    private String dataCadastro;

    @DatabaseField
    private String segmentoComercial;

    @DatabaseField
    private String statusComercial;

    @DatabaseField
    private boolean habilitadoExpedicao;

    @DatabaseField
    private String statusLogistico;

    public ParceiroCanonico() {
    }

    public String getIdCanonico() {
        return idCanonico;
    }

    public void setIdCanonico(String idCanonico) {
        this.idCanonico = idCanonico;
    }

    public String getPrimeiroNome() {
        return primeiroNome;
    }

    public void setPrimeiroNome(String primeiroNome) {
        this.primeiroNome = primeiroNome;
    }

    public String getSobrenome() {
        return sobrenome;
    }

    public void setSobrenome(String sobrenome) {
        this.sobrenome = sobrenome;
    }

    public String getNomeCompleto() {
        return nomeCompleto;
    }

    public void setNomeCompleto(String nomeCompleto) {
        this.nomeCompleto = nomeCompleto;
    }

    public String getDocumentoNormalizado() {
        return documentoNormalizado;
    }

    public void setDocumentoNormalizado(String documentoNormalizado) {
        this.documentoNormalizado = documentoNormalizado;
    }

    public String getDocumentoOriginal() {
        return documentoOriginal;
    }

    public void setDocumentoOriginal(String documentoOriginal) {
        this.documentoOriginal = documentoOriginal;
    }

    public String getDataCadastro() {
        return dataCadastro;
    }

    public void setDataCadastro(String dataCadastro) {
        this.dataCadastro = dataCadastro;
    }

    public String getSegmentoComercial() {
        return segmentoComercial;
    }

    public void setSegmentoComercial(String segmentoComercial) {
        this.segmentoComercial = segmentoComercial;
    }

    public String getStatusComercial() {
        return statusComercial;
    }

    public void setStatusComercial(String statusComercial) {
        this.statusComercial = statusComercial;
    }

    public boolean isHabilitadoExpedicao() {
        return habilitadoExpedicao;
    }

    public void setHabilitadoExpedicao(boolean habilitadoExpedicao) {
        this.habilitadoExpedicao = habilitadoExpedicao;
    }

    public String getStatusLogistico() {
        return statusLogistico;
    }

    public void setStatusLogistico(String statusLogistico) {
        this.statusLogistico = statusLogistico;
    }

    @Override
    public String toString() {
        return "ParceiroCanonico{idCanonico='" + idCanonico + "', nomeCompleto='" + nomeCompleto
                + "', documentoNormalizado='" + documentoNormalizado
                + "', statusComercial='" + statusComercial
                + "', habilitadoExpedicao=" + habilitadoExpedicao
                + ", statusLogistico='" + statusLogistico + "'}";
    }
}
