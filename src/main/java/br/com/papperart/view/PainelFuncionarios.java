package br.com.papperart.view;

import br.com.papperart.dao.FuncionarioDAO;
import br.com.papperart.model.Funcionario;

import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Component;
import java.awt.Font;
import java.util.List;

/**
 * Seção de funcionários. Além do cadastro, controla quem pode entrar no sistema (RN14):
 * quem saiu da loja é desativado, sem apagar o histórico.
 */
public class PainelFuncionarios extends PainelCadastro<Funcionario> {

    private final Funcionario logado; // quem está usando o sistema agora

    private final JTextField campoNome = Estilo.campo();
    private final JTextField campoEmail = Estilo.campo();
    private final JTextField campoCargo = Estilo.campo();
    private final JPasswordField campoSenha = Estilo.campoSenha();
    private final JCheckBox campoAtivo = new JCheckBox("Ativo: pode entrar no sistema");

    public PainelFuncionarios(Funcionario logado) {
        super("Funcionários", "funcionário", new String[] {"Código", "Nome", "E-mail", "Cargo", "Situação"},
                new FuncionarioDAO(), "Buscar funcionário pelo nome");
        this.logado = logado;
        campoAtivo.setOpaque(false);
        campoAtivo.setFont(Estilo.fonte(Font.BOLD, 13));
        campoAtivo.setFocusPainted(false);
        montarTela();
    }

    @Override
    protected List<JComponent> linhasDoFormulario() {
        return List.of(
                Estilo.campoComRotulo("Nome", campoNome),
                Estilo.campoComRotulo("E-mail (é o login)", campoEmail),
                PainelClientes.ladoALado(Estilo.campoComRotulo("Cargo", campoCargo),
                        Estilo.campoComRotulo("Senha", campoSenha)),
                campoAtivo);
    }

    @Override
    protected Funcionario montarObjeto() {
        Funcionario atual = emEdicao();
        boolean ehVoceMesmo = atual != null && atual.getId() == logado.getId();
        if (ehVoceMesmo && !campoAtivo.isSelected()) {
            throw new IllegalArgumentException("Você não pode desativar a sua própria conta.");
        }

        Funcionario funcionario = new Funcionario(campoNome.getText(), campoEmail.getText(), campoCargo.getText());

        String senha = new String(campoSenha.getPassword());
        if (!senha.isEmpty()) {
            funcionario.definirSenha(senha); // RN13: confere se é forte e guarda só o hash
        } else if (atual != null) {
            funcionario.carregarSenhaHash(atual.getSenhaHash()); // mantém a senha que já existia
        } else {
            throw new IllegalArgumentException("Defina uma senha pro funcionário.");
        }

        if (!campoAtivo.isSelected()) {
            funcionario.desativar(); // RN14: perde o acesso
        }
        return funcionario;
    }

    @Override
    protected void conferirAntesDeExcluir(Funcionario funcionario) {
        if (funcionario.getId() == logado.getId()) {
            throw new IllegalArgumentException("Você não pode excluir a sua própria conta.");
        }
    }

    @Override
    protected String perguntaDeExclusao(Funcionario funcionario) {
        return "Excluir o funcionário \"" + funcionario.getNome() + "\"?\n\n"
                + "Se a pessoa saiu da loja, prefira desmarcar \"Ativo\": ela perde o acesso e o histórico fica.";
    }

    @Override
    protected void preencherCampos(Funcionario funcionario) {
        campoNome.setText(funcionario.getNome());
        campoEmail.setText(funcionario.getEmail());
        campoCargo.setText(funcionario.getCargo());
        campoSenha.setText("");
        campoSenha.putClientProperty(Estilo.DICA, "mantém a atual"); // vazia = não muda a senha
        campoSenha.repaint();
        campoAtivo.setSelected(funcionario.isAtivo());
    }

    @Override
    protected void limparCampos() {
        campoNome.setText("");
        campoEmail.setText("");
        campoCargo.setText("");
        campoSenha.setText("");
        campoSenha.putClientProperty(Estilo.DICA, null); // funcionário novo: a senha é obrigatória
        campoSenha.repaint();
        campoAtivo.setSelected(true);
    }

    @Override
    protected Object valorDaColuna(Funcionario funcionario, int coluna) {
        return switch (coluna) {
            case 0 -> funcionario.getId();
            case 1 -> funcionario.getNome();
            case 2 -> funcionario.getEmail();
            case 3 -> funcionario.getCargo();
            default -> funcionario.isAtivo() ? "Ativo" : "Desativado";
        };
    }

    @Override
    protected void configurarColunas(JTable tabela) {
        int[] larguras = {70, 220, 240, 150, 120};
        for (int i = 0; i < larguras.length; i++) {
            tabela.getColumnModel().getColumn(i).setPreferredWidth(larguras[i]);
        }
        // Desativado aparece em rosa
        tabela.getColumnModel().getColumn(4).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object valor, boolean selecionada,
                                                           boolean foco, int linha, int coluna) {
                super.getTableCellRendererComponent(t, valor, selecionada, false, linha, coluna);
                boolean desativado = "Desativado".equals(valor);
                setForeground(desativado ? Estilo.ROSA_FORTE : Estilo.PRETO);
                setFont(Estilo.fonte(desativado ? Font.BOLD : Font.PLAIN, 14));
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                return this;
            }
        });
    }

    @Override
    protected int idDe(Funcionario funcionario) {
        return funcionario.getId();
    }

    @Override
    protected void definirId(Funcionario funcionario, int id) {
        funcionario.setId(id);
    }

    @Override
    protected String descricaoDe(Funcionario funcionario) {
        return funcionario.getNome();
    }
}
