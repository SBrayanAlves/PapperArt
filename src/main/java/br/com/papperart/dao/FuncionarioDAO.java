package br.com.papperart.dao;

import br.com.papperart.exception.BancoDeDadosException;
import br.com.papperart.model.Funcionario;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Todo o SQL da tabela {@code funcionario}. A senha nunca passa por aqui: só o hash.
 */
public class FuncionarioDAO implements Dao<Funcionario> {

    private static final String COLUNAS = "id, nome, email, senha_hash, cargo, ativo";

    private static final String INSERIR =
            "INSERT INTO funcionario (nome, email, senha_hash, cargo, ativo) VALUES (?, ?, ?, ?, ?)";
    private static final String LISTAR =
            "SELECT " + COLUNAS + " FROM funcionario ORDER BY nome";
    private static final String BUSCAR_POR_ID =
            "SELECT " + COLUNAS + " FROM funcionario WHERE id = ?";
    private static final String BUSCAR_POR_EMAIL =
            "SELECT " + COLUNAS + " FROM funcionario WHERE email = ?";
    private static final String ALTERAR =
            "UPDATE funcionario SET nome = ?, email = ?, senha_hash = ?, cargo = ?, ativo = ? WHERE id = ?";
    private static final String EXCLUIR =
            "DELETE FROM funcionario WHERE id = ?";

    @Override
    public void inserir(Funcionario funcionario) throws BancoDeDadosException {
        exigirSenha(funcionario);
        try (Connection conexao = Conexao.abrir();
             PreparedStatement comando = conexao.prepareStatement(INSERIR, new String[] {"id"})) {
            preencher(comando, funcionario);
            comando.executeUpdate();
            try (ResultSet chave = comando.getGeneratedKeys()) {
                if (chave.next()) {
                    funcionario.setId(chave.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw Conexao.erro("salvar o funcionário", e);
        }
    }

    @Override
    public List<Funcionario> listar() throws BancoDeDadosException {
        List<Funcionario> funcionarios = new ArrayList<>();
        try (Connection conexao = Conexao.abrir();
             PreparedStatement comando = conexao.prepareStatement(LISTAR);
             ResultSet linhas = comando.executeQuery()) {
            while (linhas.next()) {
                funcionarios.add(montar(linhas));
            }
        } catch (SQLException e) {
            throw Conexao.erro("listar os funcionários", e);
        }
        return funcionarios;
    }

    @Override
    public Funcionario buscarPorId(int id) throws BancoDeDadosException {
        try (Connection conexao = Conexao.abrir();
             PreparedStatement comando = conexao.prepareStatement(BUSCAR_POR_ID)) {
            comando.setInt(1, id);
            try (ResultSet linha = comando.executeQuery()) {
                return linha.next() ? montar(linha) : null;
            }
        } catch (SQLException e) {
            throw Conexao.erro("buscar o funcionário", e);
        }
    }

    /** Busca pelo e-mail (o login da área de gestão). Devolve {@code null} se não existir. */
    public Funcionario buscarPorEmail(String email) throws BancoDeDadosException {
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
            throw Conexao.erro("buscar o funcionário", e);
        }
    }

    @Override
    public void alterar(Funcionario funcionario) throws BancoDeDadosException {
        exigirSenha(funcionario);
        try (Connection conexao = Conexao.abrir();
             PreparedStatement comando = conexao.prepareStatement(ALTERAR)) {
            preencher(comando, funcionario);
            comando.setInt(6, funcionario.getId());
            if (comando.executeUpdate() == 0) {
                throw new BancoDeDadosException("Funcionário não encontrado. Ele pode ter sido excluído.");
            }
        } catch (SQLException e) {
            throw Conexao.erro("alterar o funcionário", e);
        }
    }

    @Override
    public void excluir(int id) throws BancoDeDadosException {
        try (Connection conexao = Conexao.abrir();
             PreparedStatement comando = conexao.prepareStatement(EXCLUIR)) {
            comando.setInt(1, id);
            comando.executeUpdate();
        } catch (SQLException e) {
            throw Conexao.erro("excluir o funcionário", e);
        }
    }

    /** O banco exige o hash (NOT NULL): a senha tem que ser definida antes de salvar. */
    private void exigirSenha(Funcionario funcionario) {
        if (funcionario.getSenhaHash() == null) {
            throw new IllegalStateException("Defina a senha do funcionário antes de salvar.");
        }
    }

    private void preencher(PreparedStatement comando, Funcionario funcionario) throws SQLException {
        comando.setString(1, funcionario.getNome());
        comando.setString(2, funcionario.getEmail());
        comando.setString(3, funcionario.getSenhaHash());
        comando.setString(4, funcionario.getCargo());
        comando.setBoolean(5, funcionario.isAtivo());
    }

    private static Funcionario montar(ResultSet linha) throws SQLException {
        Funcionario funcionario = new Funcionario(
                linha.getString("nome"),
                linha.getString("email"),
                linha.getString("cargo"));
        funcionario.carregarSenhaHash(linha.getString("senha_hash"));
        funcionario.setId(linha.getInt("id"));
        if (!linha.getBoolean("ativo")) {
            funcionario.desativar(); // RN14: desativado não entra
        }
        return funcionario;
    }
}
