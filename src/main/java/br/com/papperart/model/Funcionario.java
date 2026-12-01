package br.com.papperart.model;

/**
 * Funcionário da Paper Art: entra na área de gestão (pedidos, produtos e clientes).
 * <p>
 * O que ele pode fazer lá depende do {@link Perfil} (D31): o gerente pode tudo; o atendente
 * não mexe em funcionários (RN17).
 */
public class Funcionario extends Usuario {

    private Perfil perfil;
    private boolean ativo = true;

    public Funcionario(String nome, String email, Perfil perfil) {
        super(nome, email); // A3: a superclasse cuida do nome e do e-mail
        setPerfil(perfil);
    }

    /** Funcionário ativo gerencia a loja. */
    @Override
    public boolean podeGerenciarLoja() {
        return ativo;
    }

    /**
     * RN17: só o gerente ATIVO cadastra, altera, desativa e exclui funcionários.
     * Quem confere isso antes de cada operação é o {@code FuncionarioDAOProtegido}.
     */
    public boolean podeGerenciarFuncionarios() {
        return ativo && perfil.podeGerenciarFuncionarios();
    }

    /** RN14: funcionário desativado não entra no sistema. */
    @Override
    protected boolean podeEntrar() {
        return ativo;
    }

    /** RN14: quem sai da loja perde o acesso, sem apagar o histórico. */
    public void desativar() {
        ativo = false;
    }

    public void ativar() {
        ativo = true;
    }

    public void setPerfil(Perfil perfil) {
        if (perfil == null) {
            throw new IllegalArgumentException("O perfil é obrigatório.");
        }
        this.perfil = perfil;
    }

    // ---------- Getters ----------

    public Perfil getPerfil() { return perfil; }

    public boolean isAtivo() { return ativo; }
}
