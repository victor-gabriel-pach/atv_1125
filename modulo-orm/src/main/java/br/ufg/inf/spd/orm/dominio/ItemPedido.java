package br.ufg.inf.spd.orm.dominio;

import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

@DatabaseTable(tableName = "itens_pedido")
public class ItemPedido {

    @DatabaseField(generatedId = true)
    private Integer id;

    @DatabaseField(foreign = true, foreignAutoRefresh = true, columnName = "pedido_id", canBeNull = false)
    private PedidoVenda pedido;

    @DatabaseField(foreign = true, foreignAutoRefresh = true, columnName = "produto_id", canBeNull = false)
    private Produto produto;

    @DatabaseField(canBeNull = false)
    private int quantidade;

    public ItemPedido() {
    }

    public ItemPedido(PedidoVenda pedido, Produto produto, int quantidade) {
        this.pedido = pedido;
        this.produto = produto;
        this.quantidade = quantidade;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public PedidoVenda getPedido() {
        return pedido;
    }

    public void setPedido(PedidoVenda pedido) {
        this.pedido = pedido;
    }

    public Produto getProduto() {
        return produto;
    }

    public void setProduto(Produto produto) {
        this.produto = produto;
    }

    public int getQuantidade() {
        return quantidade;
    }

    public void setQuantidade(int quantidade) {
        this.quantidade = quantidade;
    }
}
