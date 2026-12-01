package br.ufg.inf.spd.orm.dominio;

import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

@DatabaseTable(tableName = "clientes")
public class Cliente {

    @DatabaseField(generatedId = true)
    private Integer id;

    @DatabaseField(canBeNull = false)
    private String nomeCompleto;

    @DatabaseField(canBeNull = false, unique = true)
    private String codigoFiscal;

    @DatabaseField
    private String dataCadastro;

    @DatabaseField
    private String categoriaComercial;

    @DatabaseField(dataType = DataType.ENUM_STRING, canBeNull = false)
    private StatusConta statusConta = StatusConta.ATIVA;

    @DatabaseField(dataType = DataType.ENUM_STRING, canBeNull = false)
    private SituacaoEntrega situacaoEntrega = SituacaoEntrega.REGULAR;

    public Cliente() {
    }

    public Cliente(String nomeCompleto, String codigoFiscal, String dataCadastro,
                   String categoriaComercial, StatusConta statusConta) {
        this.nomeCompleto = nomeCompleto;
        this.codigoFiscal = codigoFiscal;
        this.dataCadastro = dataCadastro;
        this.categoriaComercial = categoriaComercial;
        this.statusConta = statusConta != null ? statusConta : StatusConta.ATIVA;
        this.situacaoEntrega = SituacaoEntrega.REGULAR;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getNomeCompleto() {
        return nomeCompleto;
    }

    public void setNomeCompleto(String nomeCompleto) {
        this.nomeCompleto = nomeCompleto;
    }

    public String getCodigoFiscal() {
        return codigoFiscal;
    }

    public void setCodigoFiscal(String codigoFiscal) {
        this.codigoFiscal = codigoFiscal;
    }

    public String getDataCadastro() {
        return dataCadastro;
    }

    public void setDataCadastro(String dataCadastro) {
        this.dataCadastro = dataCadastro;
    }

    public String getCategoriaComercial() {
        return categoriaComercial;
    }

    public void setCategoriaComercial(String categoriaComercial) {
        this.categoriaComercial = categoriaComercial;
    }

    public StatusConta getStatusConta() {
        return statusConta;
    }

    public void setStatusConta(StatusConta statusConta) {
        this.statusConta = statusConta;
    }

    public SituacaoEntrega getSituacaoEntrega() {
        return situacaoEntrega;
    }

    public void setSituacaoEntrega(SituacaoEntrega situacaoEntrega) {
        this.situacaoEntrega = situacaoEntrega;
    }

    @Override
    public String toString() {
        return "Cliente{id=" + id
                + ", nomeCompleto='" + nomeCompleto + '\''
                + ", codigoFiscal='" + codigoFiscal + '\''
                + ", categoriaComercial='" + categoriaComercial + '\''
                + ", statusConta=" + statusConta
                + ", situacaoEntrega=" + situacaoEntrega + '}';
    }
}
