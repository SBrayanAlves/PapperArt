package br.com.papperart.dao;

import br.com.papperart.exception.BancoDeDadosException;
import br.com.papperart.exception.EstoqueInsuficienteException;
import br.com.papperart.model.Cliente;
import br.com.papperart.model.ItemPedido;
import br.com.papperart.model.Pagamento;
import br.com.papperart.model.Pedido;
import br.com.papperart.model.StatusPedido;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Todo o SQL da tabela {@code pedido}, e o dono das transações.
 * <p>
 * O pedido é gravado junto com os itens e os pagamentos (composição). Por isso as
 * gravações aqui são <b>transações</b>: ou tudo dá certo e vai pro banco ({@code commit}),
 * ou um erro em qualquer passo desfaz os anteriores ({@code rollback}).
 */
public class PedidoDAO implements Dao<Pedido> {

    private final ItemPedidoDAO itemDAO = new ItemPedidoDAO();
    private final PagamentoDAO pagamentoDAO = new PagamentoDAO();

    // JOIN: traz o cliente junto com o pedido. Os apelidos (AS) evitam confundir os dois "id"
    private static final String SELECT_PEDIDO_E_CLIENTE =
            "SELECT pe.id AS pedido_id, pe.data AS pedido_data, pe.status, "
            + "c.id, c.nome, c.email, c.senha_hash, c.cpf, c.data_nascimento, c.telefone "
            + "FROM pedido pe JOIN cliente c ON c.id = pe.cliente_id";

    private static final String INSERIR =
            "INSERT INTO pedido (cliente_id, data, status) VALUES (?, ?, ?)";
    private static final String LISTAR =
            SELECT_PEDIDO_E_CLIENTE + " ORDER BY pe.data DESC, pe.id DESC";
    private static final String BUSCAR_POR_ID =
            SELECT_PEDIDO_E_CLIENTE + " WHERE pe.id = ?";
    private static final String BUSCAR_ABERTO_DO_CLIENTE =
            SELECT_PEDIDO_E_CLIENTE + " WHERE pe.cliente_id = ? AND pe.status = 'ABERTO'";
    private static final String ALTERAR_STATUS =
            "UPDATE pedido SET status = ? WHERE id = ?";
    private static final String MARCAR_COMO_PAGO =
            "UPDATE pedido SET status = 'PAGO' WHERE id = ? AND status = 'ABERTO'";
    private static final String BAIXAR_ESTOQUE =
            "UPDATE produto SET estoque = estoque - ? WHERE id = ? AND estoque >= ?";
    // RN16: só apaga pedido ABERTO ou CANCELADO. Os itens e os pagamentos vão junto (ON DELETE CASCADE)
    private static final String EXCLUIR =
            "DELETE FROM pedido WHERE id = ? AND status IN ('ABERTO', 'CANCELADO')";

    // E4: a lista da tela, com JOIN entre pedido, cliente e itens (o total é a soma dos itens)
    private static final String SELECT_RESUMO =
            "SELECT pe.id, c.nome AS cliente, pe.data, pe.status, "
            + "COALESCE(SUM(i.quantidade * i.preco_unitario), 0) AS total "
            + "FROM pedido pe "
            + "JOIN cliente c ON c.id = pe.cliente_id "
            + "LEFT JOIN item_pedido i ON i.pedido_id = pe.id ";
    private static final String AGRUPAR_RESUMO =
            "GROUP BY pe.id, c.nome, pe.data, pe.status ORDER BY pe.data DESC, pe.id DESC";
    private static final String LISTAR_RESUMO = SELECT_RESUMO + AGRUPAR_RESUMO;
    private static final String LISTAR_RESUMO_DO_CLIENTE =
            SELECT_RESUMO + "WHERE pe.cliente_id = ? " + AGRUPAR_RESUMO;

    // ---------- CRUD (interface Dao) ----------

    /** Grava o pedido novo com os itens e os pagamentos, numa transação. */
    @Override
    public void inserir(Pedido pedido) throws BancoDeDadosException {
        try (Connection conexao = Conexao.abrir()) {
            conexao.setAutoCommit(false); // começa a transação
            try {
                int id;
                try (PreparedStatement comando = conexao.prepareStatement(INSERIR, new String[] {"id"})) {
                    comando.setInt(1, pedido.getCliente().getId());
                    comando.setObject(2, pedido.getData());
                    comando.setString(3, pedido.getStatus().name());
                    comando.executeUpdate();
                    try (ResultSet chave = comando.getGeneratedKeys()) {
                        chave.next();
                        id = chave.getInt(1);
                    }
                }
                itemDAO.inserirTodos(conexao, id, pedido.getItens());
                pagamentoDAO.inserirTodos(conexao, id, pedido.getPagamentos());
                conexao.commit(); // deu tudo certo: grava de vez
                pedido.setId(id);
            } catch (SQLException | RuntimeException e) {
                conexao.rollback(); // deu erro: desfaz tudo
                throw e;
            }
        } catch (SQLException e) {
            throw Conexao.erro("salvar o pedido", e);
        }
    }

    @Override
    public List<Pedido> listar() throws BancoDeDadosException {
        List<Pedido> pedidos = new ArrayList<>();
        try (Connection conexao = Conexao.abrir();
             PreparedStatement comando = conexao.prepareStatement(LISTAR);
             ResultSet linhas = comando.executeQuery()) {
            while (linhas.next()) {
                pedidos.add(montar(conexao, linhas));
            }
        } catch (SQLException e) {
            throw Conexao.erro("listar os pedidos", e);
        }
        return pedidos;
    }

    @Override
    public Pedido buscarPorId(int id) throws BancoDeDadosException {
        try (Connection conexao = Conexao.abrir();
             PreparedStatement comando = conexao.prepareStatement(BUSCAR_POR_ID)) {
            comando.setInt(1, id);
            try (ResultSet linha = comando.executeQuery()) {
                return linha.next() ? montar(conexao, linha) : null;
            }
        } catch (SQLException e) {
            throw Conexao.erro("buscar o pedido", e);
        }
    }

    /**
     * Grava as mudanças do pedido: o status e os itens e pagamentos como estão no objeto.
     * É assim que a tela inclui, altera e exclui itens e pagamentos (eles só existem
     * dentro do pedido). Tudo numa transação.
     */
    @Override
    public void alterar(Pedido pedido) throws BancoDeDadosException {
        try (Connection conexao = Conexao.abrir()) {
            conexao.setAutoCommit(false);
            try {
                try (PreparedStatement comando = conexao.prepareStatement(ALTERAR_STATUS)) {
                    comando.setString(1, pedido.getStatus().name());
                    comando.setInt(2, pedido.getId());
                    if (comando.executeUpdate() == 0) {
                        throw new IllegalStateException("Pedido não encontrado. Ele pode ter sido excluído.");
                    }
                }
                regravarItensEPagamentos(conexao, pedido);
                conexao.commit();
            } catch (SQLException | RuntimeException e) {
                conexao.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw Conexao.erro("alterar o pedido", e);
        }
    }

    @Override
    public void excluir(int id) throws BancoDeDadosException {
        try (Connection conexao = Conexao.abrir();
             PreparedStatement comando = conexao.prepareStatement(EXCLUIR)) {
            comando.setInt(1, id);
            if (comando.executeUpdate() == 0) {
                throw new BancoDeDadosException("Esse pedido não pode ser excluído: "
                        + "só pedido aberto ou cancelado. Pedido pago ou entregue é histórico.");
            }
        } catch (SQLException e) {
            throw Conexao.erro("excluir o pedido", e);
        }
    }

    // ---------- Além do CRUD ----------

    /**
     * E5: grava o pedido finalizado, numa transação em 2 tabelas.
     * <ol>
     *   <li>{@code pedido}: muda o status pra PAGO;</li>
     *   <li>{@code produto}: baixa o estoque de cada item.</li>
     * </ol>
     * Se faltar estoque no banco (por exemplo, outra venda levou as últimas unidades),
     * o {@code rollback} desfaz também a mudança do pedido: nada fica pela metade.
     * <p>
     * As regras (RN07) ficam no model: antes de chamar este método, a tela chama
     * {@code pedido.finalizar()}. Aqui é só a gravação.
     */
    public void salvarFinalizacao(Pedido pedido) throws BancoDeDadosException, EstoqueInsuficienteException {
        if (pedido.getStatus() != StatusPedido.PAGO) {
            throw new IllegalStateException("Finalize o pedido (pedido.finalizar()) antes de salvar.");
        }
        try (Connection conexao = Conexao.abrir()) {
            conexao.setAutoCommit(false);
            try {
                // 1ª tabela: pedido
                try (PreparedStatement comando = conexao.prepareStatement(MARCAR_COMO_PAGO)) {
                    comando.setInt(1, pedido.getId());
                    if (comando.executeUpdate() == 0) {
                        throw new IllegalStateException("Esse pedido não está mais aberto.");
                    }
                }
                regravarItensEPagamentos(conexao, pedido);

                // 2ª tabela: produto. Se faltar estoque em qualquer item, desfaz tudo
                try (PreparedStatement comando = conexao.prepareStatement(BAIXAR_ESTOQUE)) {
                    for (ItemPedido item : pedido.getItens()) {
                        comando.setInt(1, item.getQuantidade());
                        comando.setInt(2, item.getProduto().getId());
                        comando.setInt(3, item.getQuantidade());
                        if (comando.executeUpdate() == 0) {
                            throw new EstoqueInsuficienteException("Estoque insuficiente de "
                                    + item.getProduto().getNome() + ". Nada foi gravado.");
                        }
                    }
                }
                conexao.commit();
            } catch (SQLException | EstoqueInsuficienteException | RuntimeException e) {
                conexao.rollback(); // um erro na 2ª tabela desfaz a 1ª
                throw e;
            }
        } catch (SQLException e) {
            throw Conexao.erro("finalizar o pedido", e);
        }
    }

    /** O pedido ABERTO (o carrinho) do cliente, ou {@code null} se ele não tiver (RN03). */
    public Pedido buscarAbertoDoCliente(int clienteId) throws BancoDeDadosException {
        try (Connection conexao = Conexao.abrir();
             PreparedStatement comando = conexao.prepareStatement(BUSCAR_ABERTO_DO_CLIENTE)) {
            comando.setInt(1, clienteId);
            try (ResultSet linha = comando.executeQuery()) {
                return linha.next() ? montar(conexao, linha) : null;
            }
        } catch (SQLException e) {
            throw Conexao.erro("buscar o pedido aberto", e);
        }
    }

    /** E4: a lista de pedidos da tela, com o nome do cliente e o total (JOIN). */
    public List<PedidoResumo> listarResumo() throws BancoDeDadosException {
        try (Connection conexao = Conexao.abrir();
             PreparedStatement comando = conexao.prepareStatement(LISTAR_RESUMO)) {
            return lerResumos(comando);
        } catch (SQLException e) {
            throw Conexao.erro("listar os pedidos", e);
        }
    }

    /** Os pedidos de um cliente só (os "Meus pedidos" da área de compras), com o mesmo JOIN. */
    public List<PedidoResumo> listarResumoDoCliente(int clienteId) throws BancoDeDadosException {
        try (Connection conexao = Conexao.abrir();
             PreparedStatement comando = conexao.prepareStatement(LISTAR_RESUMO_DO_CLIENTE)) {
            comando.setInt(1, clienteId);
            return lerResumos(comando);
        } catch (SQLException e) {
            throw Conexao.erro("listar os pedidos", e);
        }
    }

    private List<PedidoResumo> lerResumos(PreparedStatement comando) throws SQLException {
        List<PedidoResumo> resumos = new ArrayList<>();
        try (ResultSet linhas = comando.executeQuery()) {
            while (linhas.next()) {
                resumos.add(new PedidoResumo(
                        linhas.getInt("id"),
                        linhas.getString("cliente"),
                        linhas.getObject("data", LocalDateTime.class),
                        StatusPedido.valueOf(linhas.getString("status")),
                        linhas.getBigDecimal("total")));
            }
        }
        return resumos;
    }

    // ---------- Auxiliares ----------

    /** Troca os itens e os pagamentos do banco pelos que estão no objeto (dentro da transação de quem chama). */
    private void regravarItensEPagamentos(Connection conexao, Pedido pedido) throws SQLException {
        itemDAO.excluirPorPedido(conexao, pedido.getId());
        itemDAO.inserirTodos(conexao, pedido.getId(), pedido.getItens());
        pagamentoDAO.excluirPorPedido(conexao, pedido.getId());
        pagamentoDAO.inserirTodos(conexao, pedido.getId(), pedido.getPagamentos());
    }

    /** Monta o pedido com o cliente (que veio no JOIN), os itens e os pagamentos. */
    private Pedido montar(Connection conexao, ResultSet linha) throws SQLException {
        int id = linha.getInt("pedido_id");
        Cliente cliente = ClienteDAO.montar(linha);
        LocalDateTime data = linha.getObject("pedido_data", LocalDateTime.class);
        StatusPedido status = StatusPedido.valueOf(linha.getString("status"));
        List<ItemPedido> itens = itemDAO.listarPorPedido(conexao, id);
        List<Pagamento> pagamentos = pagamentoDAO.listarPorPedido(conexao, id);
        return new Pedido(id, cliente, data, status, itens, pagamentos);
    }
}
