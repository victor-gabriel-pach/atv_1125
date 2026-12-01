package br.ufg.inf.spd.orm.eventos;

import java.time.Instant;
import java.util.UUID;

public class EventoDominio {

    private String idEvento;
    private String entidade;
    private TipoOperacao operacao;
    private OrigemPersistencia origem;
    private String payloadJson;
    private String dataHora;

    public EventoDominio() {
    }

    public EventoDominio(String entidade, TipoOperacao operacao, OrigemPersistencia origem, String payloadJson) {
        this.idEvento = UUID.randomUUID().toString();
        this.entidade = entidade;
        this.operacao = operacao;
        this.origem = origem;
        this.payloadJson = payloadJson;
        this.dataHora = Instant.now().toString();
    }

    public String getIdEvento() {
        return idEvento;
    }

    public void setIdEvento(String idEvento) {
        this.idEvento = idEvento;
    }

    public String getEntidade() {
        return entidade;
    }

    public void setEntidade(String entidade) {
        this.entidade = entidade;
    }

    public TipoOperacao getOperacao() {
        return operacao;
    }

    public void setOperacao(TipoOperacao operacao) {
        this.operacao = operacao;
    }

    public OrigemPersistencia getOrigem() {
        return origem;
    }

    public void setOrigem(OrigemPersistencia origem) {
        this.origem = origem;
    }

    public String getPayloadJson() {
        return payloadJson;
    }

    public void setPayloadJson(String payloadJson) {
        this.payloadJson = payloadJson;
    }

    public String getDataHora() {
        return dataHora;
    }

    public void setDataHora(String dataHora) {
        this.dataHora = dataHora;
    }

    @Override
    public String toString() {
        return "EventoDominio{idEvento='" + idEvento + "', entidade='" + entidade
                + "', operacao=" + operacao + ", origem=" + origem
                + ", dataHora='" + dataHora + "'}";
    }
}
