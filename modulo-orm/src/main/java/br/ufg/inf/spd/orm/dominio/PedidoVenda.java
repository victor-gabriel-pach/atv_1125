package br.ufg.inf.spd.orm.dominio;

import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

@DatabaseTable(tableName = "pedidos_venda")
public class PedidoVenda {

    @DatabaseField(generatedId = true)
    private Integer id;

    @DatabaseField(foreign = true, foreignAutoRefresh = true, columnName = "cliente_id", canBeNull = false)
    private Cliente cliente;

    @DatabaseField(canBeNull = false)
    private String dataEmissao;

    @DatabaseField(canBeNull = false)
    private double valorTotal;

    public PedidoVenda() {
    }

    public PedidoVenda(Cliente cliente, String dataEmissao, double valorTotal) {
        this.cliente = cliente;
        this.dataEmissao = dataEmissao;
        this.valorTotal = valorTotal;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
    }

    public String getDataEmissao() {
        return dataEmissao;
    }

    public void setDataEmissao(String dataEmissao) {
        this.dataEmissao = dataEmissao;
    }

    public double getValorTotal() {
        return valorTotal;
    }

    public void setValorTotal(double valorTotal) {
        this.valorTotal = valorTotal;
    }
}
