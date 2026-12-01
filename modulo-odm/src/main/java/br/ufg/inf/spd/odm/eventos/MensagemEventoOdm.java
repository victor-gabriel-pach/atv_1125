package br.ufg.inf.spd.odm.eventos;

import java.time.Instant;
import java.util.UUID;

public class MensagemEventoOdm {

    private String idEvento;
    private String entidade;
    private String operacao;
    private String origem;
    private String payloadJson;
    private String dataHora;

    public MensagemEventoOdm() {
    }

    public MensagemEventoOdm(String entidade, String operacao, String payloadJson) {
        this.idEvento = UUID.randomUUID().toString();
        this.entidade = entidade;
        this.operacao = operacao;
        this.origem = "ODM";
        this.payloadJson = payloadJson;
        this.dataHora = Instant.now().toString();
    }

    public String getIdEvento() {
        return idEvento;
    }

    public String getEntidade() {
        return entidade;
    }

    public String getOperacao() {
        return operacao;
    }

    public String getOrigem() {
        return origem;
    }

    public String getPayloadJson() {
        return payloadJson;
    }

    public String getDataHora() {
        return dataHora;
    }
}
