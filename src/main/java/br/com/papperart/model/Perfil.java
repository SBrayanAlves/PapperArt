package br.com.papperart.model;

/**
 * O perfil de acesso do funcionário: o que ele pode fazer na área de gestão (D31 e D32).
 * <p>
 * É um enum, e não um texto livre: só existem estes 2 valores, e o compilador garante.
 * O banco também confere ({@code CHECK}).
 */
public enum Perfil {

    /** Pode tudo, inclusive cadastrar, alterar, desativar e excluir funcionários (RN17). */
    GERENTE("Gerente"),

    /** Cuida de pedidos, produtos e clientes. Não vê a seção Funcionários. */
    ATENDENTE("Atendente");

    private final String nome; // como aparece na tela

    Perfil(String nome) {
        this.nome = nome;
    }

    /** RN17: só o gerente mexe em funcionários. */
    public boolean podeGerenciarFuncionarios() {
        return this == GERENTE;
    }

    public String getNome() {
        return nome;
    }

    /**
     * A caixa de opções da tela mostra o {@code toString()}: "Gerente", e não "GERENTE".
     * No banco vai o {@code name()} ("GERENTE"), que nunca muda.
     */
    @Override
    public String toString() {
        return nome;
    }
}
