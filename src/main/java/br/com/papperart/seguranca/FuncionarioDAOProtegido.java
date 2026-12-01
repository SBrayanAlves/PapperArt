package br.com.papperart.seguranca;

import br.com.papperart.dao.Dao;
import br.com.papperart.dao.FuncionarioDAO;
import br.com.papperart.exception.AcessoNegadoException;
import br.com.papperart.exception.BancoDeDadosException;
import br.com.papperart.model.Funcionario;

import java.util.List;

/**
 * O cadastro de funcionários com a AUTORIZAÇÃO na frente (RN17).
 * <p>
 * Autenticação é provar QUEM você é: é o login, na {@link Autenticacao}. Autorização é o
 * que você PODE fazer: é aqui. O teste do Brayan mostrou que qualquer funcionário logado
 * desativava qualquer outro, até a gerente (OWASP A01: Broken Access Control).
 * <p>
 * Esta classe implementa a mesma interface {@link Dao} do {@link FuncionarioDAO} e repassa
 * cada operação pra ele, mas só depois de conferir a permissão. A tela recebe um
 * {@code Dao<Funcionario>} e nem percebe a troca (polimorfismo, A4).
 * <p>
 * Por que não basta esconder a seção da tela? Porque a regra tem que valer mesmo se alguém
 * chegar na operação por outro caminho. A tela é a 1ª barreira, esta classe é a 2ª.
 */
public class FuncionarioDAOProtegido implements Dao<Funcionario> {

    private final FuncionarioDAO dao = new FuncionarioDAO();
    private final int idDoLogado; // só o id: o resto (perfil, ativo) é conferido no banco

    /** @param logado quem está usando o sistema agora (o funcionário que fez o login) */
    public FuncionarioDAOProtegido(Funcionario logado) {
        this.idDoLogado = (logado == null) ? 0 : logado.getId();
    }

    @Override
    public void inserir(Funcionario funcionario) throws BancoDeDadosException {
        exigirGerente();
        dao.inserir(funcionario);
    }

    @Override
    public List<Funcionario> listar() throws BancoDeDadosException {
        exigirGerente();
        return dao.listar();
    }

    @Override
    public Funcionario buscarPorId(int id) throws BancoDeDadosException {
        exigirGerente();
        return dao.buscarPorId(id);
    }

    @Override
    public void alterar(Funcionario funcionario) throws BancoDeDadosException {
        exigirGerente();
        Funcionario antes = dao.buscarPorId(funcionario.getId());
        boolean deixaDeSerGerente = antes != null && antes.podeGerenciarFuncionarios()
                && !funcionario.podeGerenciarFuncionarios(); // foi desativado ou virou atendente
        if (deixaDeSerGerente) {
            exigirOutroGerenteAtivo();
        }
        dao.alterar(funcionario);
    }

    @Override
    public void excluir(int id) throws BancoDeDadosException {
        exigirGerente();
        Funcionario alvo = dao.buscarPorId(id);
        if (alvo != null && alvo.podeGerenciarFuncionarios()) {
            exigirOutroGerenteAtivo();
        }
        dao.excluir(id);
    }

    /**
     * RN17: só o gerente ativo mexe em funcionários.
     * <p>
     * Confere NO BANCO, e não no objeto que a tela guardou no login: se a gerente rebaixou
     * ou desativou alguém, vale na hora, mesmo com a pessoa ainda logada.
     */
    private void exigirGerente() throws BancoDeDadosException {
        Funcionario logado = dao.buscarPorId(idDoLogado);
        if (logado == null || !logado.podeGerenciarFuncionarios()) {
            throw new AcessoNegadoException("Acesso negado: só o gerente pode ver e alterar os funcionários.");
        }
    }

    /** RN17: a loja nunca fica sem gerente ativo (senão ninguém mais cadastraria funcionários). */
    private void exigirOutroGerenteAtivo() throws BancoDeDadosException {
        if (dao.contarGerentesAtivos() <= 1) {
            throw new IllegalStateException("A loja precisa de pelo menos 1 gerente ativo.");
        }
    }
}
