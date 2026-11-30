package br.com.papperart.exception;

/**
 * Lançada quando algo dá errado no banco de dados: o banco fora do ar, um e-mail
 * repetido, um produto que não pode ser excluído porque já foi vendido...
 * <p>
 * Os DAOs trocam a {@code SQLException} (que é um detalhe técnico, cheio de SQL)
 * por esta exceção, com uma mensagem que o usuário entende. Assim a tela mostra
 * o aviso sem fechar o sistema e sem expor detalhes do banco.
 */
public class BancoDeDadosException extends Exception {

    public BancoDeDadosException(String mensagem) {
        super(mensagem);
    }

    public BancoDeDadosException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
