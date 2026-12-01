package br.com.papperart.view;

import br.com.papperart.model.Funcionario;
import br.com.papperart.model.Perfil;
import br.com.papperart.seguranca.FuncionarioDAOProtegido;

import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Component;
import java.awt.Font;
import java.util.List;

/**
 * Seção de funcionários, só do gerente (RN17). Além do cadastro, controla quem pode entrar
 * no sistema (RN14: quem saiu da loja é desativado, sem apagar o histórico) e o que cada um
 * pode fazer lá dentro (o {@link Perfil}).
 * <p>
 * Grava pelo {@link FuncionarioDAOProtegido}, que confere no banco se quem está logado é
 * gerente antes de cada operação.
 */
public class PainelFuncionarios extends PainelCadastro<Funcionario> {

    private final Funcionario logado; // quem está usando o sistema agora

    private final JTextField campoNome = Estilo.campo();
    private final JTextField campoEmail = Estilo.campo();
    private final JComboBox<Perfil> campoPerfil = Estilo.combo(Perfil.values());
    private final JPasswordField campoSenha = Estilo.campoSenha();
    private final JCheckBox campoAtivo = new JCheckBox("Ativo: pode entrar no sistema");

    public PainelFuncionarios(Funcionario logado) {
        super("Funcionários", "funcionário", new String[] {"Código", "Nome", "E-mail", "Perfil", "Situação"},
                new FuncionarioDAOProtegido(logado), "Buscar funcionário pelo nome");
        this.logado = logado;
        campoAtivo.setOpaque(false);
        campoAtivo.setFont(Estilo.fonte(Font.BOLD, 13));
        campoAtivo.setFocusPainted(false);
        Mascara.limite(campoNome, 100);
        Mascara.limite(campoEmail, 150);
        montarTela();
    }

    @Override
    protected List<JComponent> linhasDoFormulario() {
        return List.of(
                Estilo.campoComRotulo("Nome", campoNome),
                Estilo.campoComRotulo("E-mail (é o login)", campoEmail),
                PainelClientes.ladoALado(Estilo.campoComRotulo("Perfil", campoPerfil),
                        Estilo.campoComRotulo("Senha", campoSenha)),
                campoAtivo);
    }

    @Override
    protected Funcionario montarObjeto() {
        Funcionario atual = emEdicao();
        Perfil perfil = (Perfil) campoPerfil.getSelectedItem();
        boolean ehVoceMesmo = atual != null && atual.getId() == logado.getId();
        if (ehVoceMesmo && !campoAtivo.isSelected()) {
            throw new IllegalArgumentException("Você não pode desativar a sua própria conta.");
        }
        if (ehVoceMesmo && perfil != atual.getPerfil()) {
            throw new IllegalArgumentException("Você não pode mudar o seu próprio perfil.");
        }

        Funcionario funcionario = new Funcionario(campoNome.getText(), campoEmail.getText(), perfil);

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
        campoPerfil.setSelectedItem(funcionario.getPerfil());
        campoSenha.setText("");
        campoSenha.putClientProperty(Estilo.DICA, "mantém a atual"); // vazia = não muda a senha
        campoSenha.repaint();
        campoAtivo.setSelected(funcionario.isAtivo());
    }

    @Override
    protected void limparCampos() {
        campoNome.setText("");
        campoEmail.setText("");
        campoPerfil.setSelectedItem(Perfil.ATENDENTE); // o padrão é o perfil com menos poder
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
            case 3 -> funcionario.getPerfil().getNome();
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
