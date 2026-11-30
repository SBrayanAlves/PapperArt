package br.com.papperart.dao;

import br.com.papperart.exception.BancoDeDadosException;

import java.util.List;

/**
 * O contrato de todo DAO: as 4 operações do cadastro (CRUD) de uma tabela.
 * <p>
 * A tela só conhece esta interface. Todo o SQL fica nas classes que a implementam,
 * sempre com {@code PreparedStatement}.
 *
 * @param <T> a classe do model que o DAO grava (Produto, Cliente...)
 */
public interface Dao<T> {

    /** Grava um objeto novo e preenche o id que o banco gerou. */
    void inserir(T objeto) throws BancoDeDadosException;

    /** Lista todos os registros da tabela. */
    List<T> listar() throws BancoDeDadosException;

    /** Busca pelo id. Devolve {@code null} se não existir. */
    T buscarPorId(int id) throws BancoDeDadosException;

    /** Grava as mudanças de um objeto que já está no banco. */
    void alterar(T objeto) throws BancoDeDadosException;

    /** Apaga o registro com esse id. */
    void excluir(int id) throws BancoDeDadosException;
}
