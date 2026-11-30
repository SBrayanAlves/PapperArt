package br.com.papperart.dao;

import br.com.papperart.exception.BancoDeDadosException;
import br.com.papperart.model.Categoria;
import br.com.papperart.model.Produto;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Todo o SQL da tabela {@code produto}.
 * <p>
 * Os valores sempre vão pelos {@code ?} do {@code PreparedStatement}, separados do
 * comando: o que o usuário digita nunca vira código SQL (proteção contra SQL Injection).
 */
public class ProdutoDAO implements Dao<Produto> {

    private static final String COLUNAS = "id, nome, descricao, preco, estoque, categoria";

    private static final String INSERIR =
            "INSERT INTO produto (nome, descricao, preco, estoque, categoria) VALUES (?, ?, ?, ?, ?)";
    private static final String LISTAR =
            "SELECT " + COLUNAS + " FROM produto ORDER BY nome";
    private static final String BUSCAR_POR_ID =
            "SELECT " + COLUNAS + " FROM produto WHERE id = ?";
    private static final String ALTERAR =
            "UPDATE produto SET nome = ?, descricao = ?, preco = ?, estoque = ?, categoria = ? WHERE id = ?";
    private static final String EXCLUIR =
            "DELETE FROM produto WHERE id = ?";

    @Override
    public void inserir(Produto produto) throws BancoDeDadosException {
        try (Connection conexao = Conexao.abrir();
             PreparedStatement comando = conexao.prepareStatement(INSERIR, new String[] {"id"})) {
            preencher(comando, produto);
            comando.executeUpdate();
            try (ResultSet chave = comando.getGeneratedKeys()) {
                if (chave.next()) {
                    produto.setId(chave.getInt(1)); // o id que o banco gerou (SERIAL)
                }
            }
        } catch (SQLException e) {
            throw Conexao.erro("salvar o produto", e);
        }
    }

    @Override
    public List<Produto> listar() throws BancoDeDadosException {
        List<Produto> produtos = new ArrayList<>();
        try (Connection conexao = Conexao.abrir();
             PreparedStatement comando = conexao.prepareStatement(LISTAR);
             ResultSet linhas = comando.executeQuery()) {
            while (linhas.next()) {
                produtos.add(montar(linhas));
            }
        } catch (SQLException e) {
            throw Conexao.erro("listar os produtos", e);
        }
        return produtos;
    }

    @Override
    public Produto buscarPorId(int id) throws BancoDeDadosException {
        try (Connection conexao = Conexao.abrir();
             PreparedStatement comando = conexao.prepareStatement(BUSCAR_POR_ID)) {
            comando.setInt(1, id);
            try (ResultSet linha = comando.executeQuery()) {
                return linha.next() ? montar(linha) : null;
            }
        } catch (SQLException e) {
            throw Conexao.erro("buscar o produto", e);
        }
    }

    @Override
    public void alterar(Produto produto) throws BancoDeDadosException {
        try (Connection conexao = Conexao.abrir();
             PreparedStatement comando = conexao.prepareStatement(ALTERAR)) {
            preencher(comando, produto);
            comando.setInt(6, produto.getId());
            if (comando.executeUpdate() == 0) {
                throw new BancoDeDadosException("Produto não encontrado. Ele pode ter sido excluído.");
            }
        } catch (SQLException e) {
            throw Conexao.erro("alterar o produto", e);
        }
    }

    @Override
    public void excluir(int id) throws BancoDeDadosException {
        try (Connection conexao = Conexao.abrir();
             PreparedStatement comando = conexao.prepareStatement(EXCLUIR)) {
            comando.setInt(1, id);
            comando.executeUpdate();
        } catch (SQLException e) {
            // Produto que já está em algum pedido não pode ser apagado (chave estrangeira)
            throw Conexao.erro("excluir o produto", e);
        }
    }

    /** Preenche os 5 primeiros "?" do INSERT e do UPDATE, na mesma ordem. */
    private void preencher(PreparedStatement comando, Produto produto) throws SQLException {
        comando.setString(1, produto.getNome());
        comando.setString(2, produto.getDescricao());
        comando.setBigDecimal(3, produto.getPreco());
        comando.setInt(4, produto.getEstoque());
        comando.setString(5, produto.getCategoria().name());
    }

    /**
     * Transforma a linha do banco num objeto. O construtor do Produto valida tudo de novo.
     * Também é usado pelo {@link ItemPedidoDAO}, que traz o produto junto com o item (JOIN).
     */
    static Produto montar(ResultSet linha) throws SQLException {
        Produto produto = new Produto(
                linha.getString("nome"),
                linha.getString("descricao"),
                linha.getBigDecimal("preco"),
                linha.getInt("estoque"),
                Categoria.valueOf(linha.getString("categoria")));
        produto.setId(linha.getInt("id"));
        return produto;
    }
}
