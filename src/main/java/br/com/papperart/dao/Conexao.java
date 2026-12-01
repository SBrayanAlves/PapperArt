package br.com.papperart.dao;

import br.com.papperart.exception.BancoDeDadosException;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Abre a conexão com o banco, lendo os dados do arquivo {@code config.properties}.
 * <p>
 * A senha do banco fica nesse arquivo, que está no {@code .gitignore}: ela nunca vai pro Git.
 * No repositório vai só o {@code config.exemplo.properties}, sem dados reais.
 */
public final class Conexao {

    private static final String ARQUIVO = "config.properties";

    private Conexao() {
        // Classe utilitária: só tem métodos estáticos, não se cria objeto dela
    }

    /**
     * Abre uma conexão nova. Quem chama tem que fechar (os DAOs usam try-with-resources).
     *
     * @throws BancoDeDadosException se o arquivo de configuração faltar ou o banco estiver fora do ar
     */
    public static Connection abrir() throws BancoDeDadosException {
        Properties config = lerConfiguracao();
        try {
            return DriverManager.getConnection(
                    config.getProperty("db.url"),
                    config.getProperty("db.usuario"),
                    config.getProperty("db.senha"));
        } catch (SQLException e) {
            throw new BancoDeDadosException("Não foi possível conectar ao banco de dados. "
                    + "Confira se o PostgreSQL está ligado e se os dados do config.properties estão certos.", e);
        }
    }

    /** Lê o config.properties da pasta do projeto e confere se as 3 configurações estão lá. */
    private static Properties lerConfiguracao() throws BancoDeDadosException {
        Properties config = new Properties();
        try (Reader leitor = Files.newBufferedReader(Path.of(ARQUIVO), StandardCharsets.UTF_8)) {
            config.load(leitor);
        } catch (IOException e) {
            throw new BancoDeDadosException("Arquivo " + ARQUIVO + " não encontrado na pasta do projeto. "
                    + "Copie o config.exemplo.properties com esse nome e preencha com os dados do seu banco.", e);
        }
        for (String chave : new String[] {"db.url", "db.usuario", "db.senha"}) {
            String valor = config.getProperty(chave);
            if (valor == null || valor.isBlank()) {
                throw new BancoDeDadosException("Falta preencher \"" + chave + "\" no " + ARQUIVO + ".");
            }
        }
        return config;
    }

    /**
     * Traduz o erro do banco numa mensagem que o usuário entende.
     * O código {@code SQLState} diz qual regra do banco foi quebrada.
     *
     * @param acao o que o sistema estava tentando fazer, ex: "salvar o produto"
     */
    static BancoDeDadosException erro(String acao, SQLException e) {
        String estado = (e.getSQLState() == null) ? "" : e.getSQLState();
        String detalhe = (e.getMessage() == null) ? "" : e.getMessage();

        String mensagem;
        if (estado.equals("23505")) { // UNIQUE: valor repetido
            if (detalhe.contains("email")) {
                mensagem = "Esse e-mail já está cadastrado.";
            } else if (detalhe.contains("cpf")) {
                mensagem = "Esse CPF já está cadastrado.";
            } else if (detalhe.contains("um_pedido_aberto_por_cliente")) {
                mensagem = "Esse cliente já tem um pedido aberto.";
            } else {
                mensagem = "Esse registro já existe.";
            }
        } else if (estado.equals("23503")) { // FOREIGN KEY: o registro está sendo usado em outra tabela
            mensagem = "Não foi possível " + acao + ": ele está ligado a um pedido.";
        } else if (estado.equals("23514")) { // CHECK: valor fora das regras do banco
            mensagem = "Não foi possível " + acao + ": algum dado está fora das regras.";
        } else if (estado.equals("22001")) { // texto maior que a coluna, ex: nome com mais de 100 letras
            mensagem = "Não foi possível " + acao + ": algum texto passou do tamanho máximo.";
        } else if (estado.startsWith("08")) { // problema de conexão
            mensagem = "A conexão com o banco de dados caiu. Tente de novo.";
        } else {
            mensagem = "Erro no banco de dados ao " + acao + ".";
        }
        return new BancoDeDadosException(mensagem, e);
    }
}
