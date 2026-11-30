package br.com.papperart.dao;

import br.com.papperart.model.Pagamento;
import br.com.papperart.model.PagamentoCartao;
import br.com.papperart.model.PagamentoDinheiro;
import br.com.papperart.model.PagamentoPix;
import br.com.papperart.model.TipoCartao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Todo o SQL da tabela {@code pagamento}.
 * <p>
 * Os 3 tipos de pagamento (a herança) ficam numa tabela só, com a coluna {@code tipo}.
 * Cada tipo preenche as colunas dele e deixa as outras vazias ({@code NULL}).
 * <p>
 * Não é {@code public} pelo mesmo motivo do {@link ItemPedidoDAO}: o pagamento só
 * existe dentro do pedido (composição), então só o {@link PedidoDAO} mexe nele.
 */
class PagamentoDAO {

    private static final String INSERIR =
            "INSERT INTO pagamento (pedido_id, tipo, valor, data, tipo_cartao, parcelas, valor_recebido) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?)";

    private static final String LISTAR_POR_PEDIDO =
            "SELECT id, tipo, valor, data, tipo_cartao, parcelas, valor_recebido "
            + "FROM pagamento WHERE pedido_id = ? ORDER BY id";

    private static final String EXCLUIR_POR_PEDIDO =
            "DELETE FROM pagamento WHERE pedido_id = ?";

    void inserirTodos(Connection conexao, int pedidoId, List<Pagamento> pagamentos) throws SQLException {
        try (PreparedStatement comando = conexao.prepareStatement(INSERIR, new String[] {"id"})) {
            for (Pagamento pagamento : pagamentos) {
                comando.setInt(1, pedidoId);
                comando.setBigDecimal(3, pagamento.getValor());
                comando.setObject(4, pagamento.getData());

                // Cada subclasse vira uma linha com o seu "tipo" e as colunas dela
                if (pagamento instanceof PagamentoCartao cartao) {
                    comando.setString(2, "CARTAO");
                    comando.setString(5, cartao.getTipo().name());
                    comando.setInt(6, cartao.getParcelas());
                    comando.setNull(7, Types.NUMERIC);
                } else if (pagamento instanceof PagamentoDinheiro dinheiro) {
                    comando.setString(2, "DINHEIRO");
                    comando.setNull(5, Types.VARCHAR);
                    comando.setNull(6, Types.INTEGER);
                    comando.setBigDecimal(7, dinheiro.getValorRecebido());
                } else if (pagamento instanceof PagamentoPix) {
                    comando.setString(2, "PIX");
                    comando.setNull(5, Types.VARCHAR);
                    comando.setNull(6, Types.INTEGER);
                    comando.setNull(7, Types.NUMERIC);
                } else {
                    throw new IllegalArgumentException("Tipo de pagamento desconhecido: " + pagamento.getClass());
                }

                comando.executeUpdate();
                try (ResultSet chave = comando.getGeneratedKeys()) {
                    if (chave.next()) {
                        pagamento.setId(chave.getInt(1));
                    }
                }
            }
        }
    }

    List<Pagamento> listarPorPedido(Connection conexao, int pedidoId) throws SQLException {
        List<Pagamento> pagamentos = new ArrayList<>();
        try (PreparedStatement comando = conexao.prepareStatement(LISTAR_POR_PEDIDO)) {
            comando.setInt(1, pedidoId);
            try (ResultSet linhas = comando.executeQuery()) {
                while (linhas.next()) {
                    pagamentos.add(montar(linhas));
                }
            }
        }
        return pagamentos;
    }

    void excluirPorPedido(Connection conexao, int pedidoId) throws SQLException {
        try (PreparedStatement comando = conexao.prepareStatement(EXCLUIR_POR_PEDIDO)) {
            comando.setInt(1, pedidoId);
            comando.executeUpdate();
        }
    }

    /** A coluna "tipo" diz qual subclasse criar. */
    private Pagamento montar(ResultSet linha) throws SQLException {
        String tipo = linha.getString("tipo");
        BigDecimal valor = linha.getBigDecimal("valor");
        LocalDateTime data = linha.getObject("data", LocalDateTime.class);

        Pagamento pagamento = switch (tipo) {
            case "PIX" -> new PagamentoPix(valor, data);
            case "CARTAO" -> new PagamentoCartao(valor, data,
                    TipoCartao.valueOf(linha.getString("tipo_cartao")),
                    linha.getInt("parcelas"));
            case "DINHEIRO" -> new PagamentoDinheiro(valor, data, linha.getBigDecimal("valor_recebido"));
            default -> throw new SQLException("Tipo de pagamento desconhecido no banco: " + tipo);
        };
        pagamento.setId(linha.getInt("id"));
        return pagamento;
    }
}
