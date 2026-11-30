package br.com.papperart.dao;

import br.com.papperart.model.ItemPedido;
import br.com.papperart.model.Produto;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Todo o SQL da tabela {@code item_pedido}.
 * <p>
 * Não é {@code public} de propósito: o item só existe dentro do pedido (composição),
 * então só o {@link PedidoDAO} mexe nos itens. Os métodos recebem a conexão do
 * PedidoDAO pra fazer parte da mesma transação.
 */
class ItemPedidoDAO {

    private static final String INSERIR =
            "INSERT INTO item_pedido (pedido_id, produto_id, quantidade, preco_unitario) VALUES (?, ?, ?, ?)";

    // JOIN: traz o produto de cada item na mesma consulta
    private static final String LISTAR_POR_PEDIDO =
            "SELECT i.id AS item_id, i.quantidade, i.preco_unitario, "
            + "p.id, p.nome, p.descricao, p.preco, p.estoque, p.categoria "
            + "FROM item_pedido i JOIN produto p ON p.id = i.produto_id "
            + "WHERE i.pedido_id = ? ORDER BY i.id";

    private static final String EXCLUIR_POR_PEDIDO =
            "DELETE FROM item_pedido WHERE pedido_id = ?";

    void inserirTodos(Connection conexao, int pedidoId, List<ItemPedido> itens) throws SQLException {
        try (PreparedStatement comando = conexao.prepareStatement(INSERIR, new String[] {"id"})) {
            for (ItemPedido item : itens) {
                comando.setInt(1, pedidoId);
                comando.setInt(2, item.getProduto().getId());
                comando.setInt(3, item.getQuantidade());
                comando.setBigDecimal(4, item.getPrecoUnitario()); // RN05: o preço congelado
                comando.executeUpdate();
                try (ResultSet chave = comando.getGeneratedKeys()) {
                    if (chave.next()) {
                        item.setId(chave.getInt(1));
                    }
                }
            }
        }
    }

    List<ItemPedido> listarPorPedido(Connection conexao, int pedidoId) throws SQLException {
        List<ItemPedido> itens = new ArrayList<>();
        try (PreparedStatement comando = conexao.prepareStatement(LISTAR_POR_PEDIDO)) {
            comando.setInt(1, pedidoId);
            try (ResultSet linhas = comando.executeQuery()) {
                while (linhas.next()) {
                    Produto produto = ProdutoDAO.montar(linhas);
                    ItemPedido item = new ItemPedido(produto,
                            linhas.getInt("quantidade"),
                            linhas.getBigDecimal("preco_unitario")); // o preço da época da compra
                    item.setId(linhas.getInt("item_id"));
                    itens.add(item);
                }
            }
        }
        return itens;
    }

    void excluirPorPedido(Connection conexao, int pedidoId) throws SQLException {
        try (PreparedStatement comando = conexao.prepareStatement(EXCLUIR_POR_PEDIDO)) {
            comando.setInt(1, pedidoId);
            comando.executeUpdate();
        }
    }
}
