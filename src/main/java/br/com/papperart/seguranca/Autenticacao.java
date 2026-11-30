package br.com.papperart.seguranca;

import br.com.papperart.dao.ClienteDAO;
import br.com.papperart.dao.FuncionarioDAO;
import br.com.papperart.exception.BancoDeDadosException;
import br.com.papperart.exception.LoginInvalidoException;
import br.com.papperart.model.Cliente;
import br.com.papperart.model.Funcionario;
import br.com.papperart.model.Usuario;

/**
 * O login das 2 áreas: a de compras (cliente) e a de gestão (funcionário).
 * Fica fora da tela pra tela só mostrar e chamar.
 * <p>
 * Cada área procura o e-mail só na tabela dela: um cliente nunca entra na gestão.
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
     * Login da área de gestão.
     *
     * @throws LoginInvalidoException se o e-mail não existir, a senha estiver errada ou o
     *                                funcionário estiver desativado (RN14), sempre com a mesma mensagem
     * @throws BancoDeDadosException  se o banco estiver fora do ar
     */
    public static Funcionario entrarNaGestao(String email, String senha)
            throws LoginInvalidoException, BancoDeDadosException {
        return conferir(new FuncionarioDAO().buscarPorEmail(email), senha);
    }

    /**
     * Login da área de compras.
     *
     * @throws LoginInvalidoException se o e-mail não existir ou a senha estiver errada
     * @throws BancoDeDadosException  se o banco estiver fora do ar
     */
    public static Cliente entrarNaLoja(String email, String senha)
            throws LoginInvalidoException, BancoDeDadosException {
        return conferir(new ClienteDAO().buscarPorEmail(email), senha);
    }

    /**
     * A conferência é a mesma pras 2 áreas. Recebe um {@code Usuario}, e o {@code autenticar()}
     * de cada filho decide (polimorfismo: o Funcionario desativado não entra).
     */
    private static <T extends Usuario> T conferir(T usuario, String senha) throws LoginInvalidoException {
        if (usuario == null) {
            HashSenha.confere(senha == null ? "" : senha, HASH_FALSO); // gasta o mesmo tempo
            throw new LoginInvalidoException(MENSAGEM);
        }
        usuario.autenticar(senha); // senha errada ou desativado: LoginInvalidoException
        return usuario;
    }
}
