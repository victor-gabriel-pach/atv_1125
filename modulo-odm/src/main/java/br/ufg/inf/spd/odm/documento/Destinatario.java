package br.ufg.inf.spd.odm.documento;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "destinatarios")
public class Destinatario {

    @Id
    private String id;

    private String primeiroNome;
    private String sobrenome;

    @Indexed(unique = true)
    private String documentoBase;

    private String modalidadeAtendimento;
    private boolean aptoDespacho;
    private String ocorrenciaLogistica;

    public Destinatario() {
    }

    public Destinatario(String primeiroNome, String sobrenome, String documentoBase,
                        String modalidadeAtendimento, boolean aptoDespacho, String ocorrenciaLogistica) {
        this.primeiroNome = primeiroNome;
        this.sobrenome = sobrenome;
        this.documentoBase = documentoBase;
        this.modalidadeAtendimento = modalidadeAtendimento;
        this.aptoDespacho = aptoDespacho;
        this.ocorrenciaLogistica = ocorrenciaLogistica != null ? ocorrenciaLogistica : "SEM_OCORRENCIA";
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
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

    public String getDocumentoBase() {
        return documentoBase;
    }

    public void setDocumentoBase(String documentoBase) {
        this.documentoBase = documentoBase;
    }

    public String getModalidadeAtendimento() {
        return modalidadeAtendimento;
    }

    public void setModalidadeAtendimento(String modalidadeAtendimento) {
        this.modalidadeAtendimento = modalidadeAtendimento;
    }

    public boolean isAptoDespacho() {
        return aptoDespacho;
    }

    public void setAptoDespacho(boolean aptoDespacho) {
        this.aptoDespacho = aptoDespacho;
    }

    public String getOcorrenciaLogistica() {
        return ocorrenciaLogistica;
    }

    public void setOcorrenciaLogistica(String ocorrenciaLogistica) {
        this.ocorrenciaLogistica = ocorrenciaLogistica;
    }

    @Override
    public String toString() {
        return "Destinatario{id='" + id + "', primeiroNome='" + primeiroNome
                + "', sobrenome='" + sobrenome + "', documentoBase='" + documentoBase
                + "', modalidadeAtendimento='" + modalidadeAtendimento
                + "', aptoDespacho=" + aptoDespacho
                + ", ocorrenciaLogistica='" + ocorrenciaLogistica + "'}";
    }
}
