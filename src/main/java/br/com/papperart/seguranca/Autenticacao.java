package br.com.papperart.seguranca;

import br.com.papperart.dao.FuncionarioDAO;
import br.com.papperart.exception.BancoDeDadosException;
import br.com.papperart.exception.LoginInvalidoException;
import br.com.papperart.model.Funcionario;

/**
 * O login da área de gestão. Fica fora da tela pra tela só mostrar e chamar.
 */
public final class Autenticacao {

    private static final String MENSAGEM = "E-mail ou senha inválidos."; // RN15: sempre a mesma

    /**
     * Hash de uma senha que ninguém usa. Quando o e-mail não existe, a senha digitada é
     * conferida contra ele mesmo assim: o login demora o mesmo tempo nos dois casos, e
     * ninguém descobre quais e-mails têm conta medindo o tempo da resposta.
     */
    private static final String HASH_FALSO = HashSenha.gerar("senha-que-nao-existe-1");

    private Autenticacao() {
        // Classe utilitária: só tem métodos estáticos
    }

    /**
     * Confere o e-mail e a senha do funcionário.
     *
     * @return o funcionário que entrou
     * @throws LoginInvalidoException se o e-mail não existir, a senha estiver errada ou o
     *                                funcionário estiver desativado (RN14), sempre com a mesma mensagem
     * @throws BancoDeDadosException  se o banco estiver fora do ar
     */
    public static Funcionario entrarNaGestao(String email, String senha)
            throws LoginInvalidoException, BancoDeDadosException {
        Funcionario funcionario = new FuncionarioDAO().buscarPorEmail(email);
        if (funcionario == null) {
            HashSenha.confere(senha == null ? "" : senha, HASH_FALSO); // gasta o mesmo tempo
            throw new LoginInvalidoException(MENSAGEM);
        }
        funcionario.autenticar(senha); // senha errada ou desativado: LoginInvalidoException
        return funcionario;
    }
}
