package br.com.papperart.dao;

import br.com.papperart.exception.BancoDeDadosException;
import br.com.papperart.model.Cliente;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Todo o SQL da tabela {@code cliente}. A senha nunca passa por aqui: só o hash.
 */
public class ClienteDAO implements Dao<Cliente> {

    private static final String COLUNAS = "id, nome, email, senha_hash, cpf, data_nascimento, telefone";

    private static final String INSERIR =
            "INSERT INTO cliente (nome, email, senha_hash, cpf, data_nascimento, telefone) VALUES (?, ?, ?, ?, ?, ?)";
    private static final String LISTAR =
            "SELECT " + COLUNAS + " FROM cliente ORDER BY nome";
    private static final String BUSCAR_POR_ID =
            "SELECT " + COLUNAS + " FROM cliente WHERE id = ?";
    private static final String BUSCAR_POR_EMAIL =
            "SELECT " + COLUNAS + " FROM cliente WHERE email = ?";
    private static final String ALTERAR =
            "UPDATE cliente SET nome = ?, email = ?, senha_hash = ?, cpf = ?, data_nascimento = ?, telefone = ? WHERE id = ?";
    private static final String EXCLUIR =
            "DELETE FROM cliente WHERE id = ?";

    @Override
    public void inserir(Cliente cliente) throws BancoDeDadosException {
        exigirSenha(cliente);
        try (Connection conexao = Conexao.abrir();
             PreparedStatement comando = conexao.prepareStatement(INSERIR, new String[] {"id"})) {
            preencher(comando, cliente);
            comando.executeUpdate();
            try (ResultSet chave = comando.getGeneratedKeys()) {
                if (chave.next()) {
                    cliente.setId(chave.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw Conexao.erro("salvar o cliente", e);
        }
    }

    @Override
    public List<Cliente> listar() throws BancoDeDadosException {
        List<Cliente> clientes = new ArrayList<>();
        try (Connection conexao = Conexao.abrir();
             PreparedStatement comando = conexao.prepareStatement(LISTAR);
             ResultSet linhas = comando.executeQuery()) {
            while (linhas.next()) {
                clientes.add(montar(linhas));
            }
        } catch (SQLException e) {
            throw Conexao.erro("listar os clientes", e);
        }
        return clientes;
    }

    @Override
    public Cliente buscarPorId(int id) throws BancoDeDadosException {
        try (Connection conexao = Conexao.abrir();
             PreparedStatement comando = conexao.prepareStatement(BUSCAR_POR_ID)) {
            comando.setInt(1, id);
            try (ResultSet linha = comando.executeQuery()) {
                return linha.next() ? montar(linha) : null;
            }
        } catch (SQLException e) {
            throw Conexao.erro("buscar o cliente", e);
        }
    }

    /** Busca pelo e-mail (o login). Devolve {@code null} se não existir. */
    public Cliente buscarPorEmail(String email) throws BancoDeDadosException {
        if (email == null) {
            return null;
        }
        try (Connection conexao = Conexao.abrir();
             PreparedStatement comando = conexao.prepareStatement(BUSCAR_POR_EMAIL)) {
            comando.setString(1, email.trim().toLowerCase()); // o e-mail é guardado em minúsculas
            try (ResultSet linha = comando.executeQuery()) {
                return linha.next() ? montar(linha) : null;
            }
        } catch (SQLException e) {
            throw Conexao.erro("buscar o cliente", e);
        }
    }

    @Override
    public void alterar(Cliente cliente) throws BancoDeDadosException {
        exigirSenha(cliente);
        try (Connection conexao = Conexao.abrir();
             PreparedStatement comando = conexao.prepareStatement(ALTERAR)) {
            preencher(comando, cliente);
            comando.setInt(7, cliente.getId());
            if (comando.executeUpdate() == 0) {
                throw new BancoDeDadosException("Cliente não encontrado. Ele pode ter sido excluído.");
            }
        } catch (SQLException e) {
            throw Conexao.erro("alterar o cliente", e);
        }
    }

    @Override
    public void excluir(int id) throws BancoDeDadosException {
        try (Connection conexao = Conexao.abrir();
             PreparedStatement comando = conexao.prepareStatement(EXCLUIR)) {
            comando.setInt(1, id);
            comando.executeUpdate();
        } catch (SQLException e) {
            // Cliente com pedido não pode ser apagado (chave estrangeira pedido → cliente)
            throw Conexao.erro("excluir o cliente", e);
        }
    }

    /** O banco exige o hash (NOT NULL): a senha tem que ser definida antes de salvar. */
    private void exigirSenha(Cliente cliente) {
        if (cliente.getSenhaHash() == null) {
            throw new IllegalStateException("Defina a senha do cliente antes de salvar.");
        }
    }

    private void preencher(PreparedStatement comando, Cliente cliente) throws SQLException {
        comando.setString(1, cliente.getNome());
        comando.setString(2, cliente.getEmail());
        comando.setString(3, cliente.getSenhaHash());
        comando.setString(4, cliente.getCpf());
        comando.setObject(5, cliente.getDataNascimento());
        comando.setString(6, cliente.getTelefone());
    }

    /**
     * Transforma a linha do banco num objeto. Também é usado pelo {@link PedidoDAO},
     * que traz o cliente junto com o pedido (JOIN).
     */
    static Cliente montar(ResultSet linha) throws SQLException {
        Cliente cliente = new Cliente(
                linha.getString("nome"),
                linha.getString("email"),
                linha.getString("cpf"),
                linha.getObject("data_nascimento", LocalDate.class),
                linha.getString("telefone"));
        cliente.carregarSenhaHash(linha.getString("senha_hash"));
        cliente.setId(linha.getInt("id"));
        return cliente;
    }
}
