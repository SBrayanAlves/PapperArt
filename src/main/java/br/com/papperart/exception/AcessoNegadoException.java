package br.com.papperart.exception;

/**
 * Lançada quando alguém tenta fazer algo que o perfil dele não permite (RN17). Ex: um
 * atendente tentando desativar a gerente, a falha que o teste do Brayan achou
 * (OWASP A01: Broken Access Control).
 * <p>
 * Estende {@code RuntimeException}, ao contrário das outras exceções do projeto, de
 * propósito: numa tela certa ela nunca acontece, porque o atendente nem vê a seção
 * Funcionários. Se acontecer, é um erro de programação ou alguém burlando a tela, como a
 * {@code IllegalStateException}. O próprio Java faz assim com a {@code SecurityException}.
 */
public class AcessoNegadoException extends RuntimeException {

    public AcessoNegadoException(String mensagem) {
        super(mensagem);
    }
}
