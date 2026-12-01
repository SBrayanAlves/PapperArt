package br.com.papperart.view;

import br.com.papperart.dao.ClienteDAO;
import br.com.papperart.model.Cliente;

import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextField;
import java.awt.GridLayout;
import java.util.List;

/**
 * Seção de clientes. Igual à de produtos (a tela vem do {@link PainelCadastro}),
 * com 2 cuidados a mais: o CPF aparece escondido (LGPD) e a senha nunca é mostrada.
 */
public class PainelClientes extends PainelCadastro<Cliente> {

    private final JTextField campoNome = Estilo.campo();
    private final JTextField campoEmail = Estilo.campo();
    private final JTextField campoCpf = Estilo.campo();
    private final JTextField campoNascimento = Estilo.campo();
    private final JTextField campoTelefone = Estilo.campo();
    private final JPasswordField campoSenha = Estilo.campoSenha();

    public PainelClientes() {
        super("Clientes", "cliente", new String[] {"Código", "Nome", "E-mail", "CPF", "Telefone"},
                new ClienteDAO(), "Buscar cliente pelo nome");
        // Cada campo só aceita o que faz sentido (os tamanhos são os mesmos do banco)
        Mascara.limite(campoNome, 100);
        Mascara.limite(campoEmail, 150);
        Mascara.cpf(campoCpf);
        Mascara.data(campoNascimento);
        Mascara.telefone(campoTelefone);
        montarTela();
    }

    @Override
    protected List<JComponent> linhasDoFormulario() {
        return List.of(
                Estilo.campoComRotulo("Nome", campoNome),
                Estilo.campoComRotulo("E-mail", campoEmail),
                ladoALado(Estilo.campoComRotulo("CPF", campoCpf),
                        Estilo.campoComRotulo("Nascimento", campoNascimento)),
                ladoALado(Estilo.campoComRotulo("Telefone (com DDD)", campoTelefone),
                        Estilo.campoComRotulo("Senha", campoSenha)));
    }

    @Override
    protected Cliente montarObjeto() {
        Cliente atual = emEdicao();

        // LGPD: na edição, o CPF não aparece, só a dica cinza escondida (***.982.247-**).
        // Campo vazio = mantém o que está salvo, igual à senha
        String cpf = campoCpf.getText();
        if (atual != null && cpf.isBlank()) {
            cpf = atual.getCpf();
        }

        // O construtor valida (A2): e-mail, CPF com os dígitos verificadores, data e telefone
        Cliente cliente = new Cliente(campoNome.getText(), campoEmail.getText(), cpf,
                Formato.lerData(campoNascimento.getText(), "a data de nascimento"), campoTelefone.getText());

        String senha = new String(campoSenha.getPassword());
        if (!senha.isEmpty()) {
            cliente.definirSenha(senha); // RN13: confere se é forte e guarda só o hash
        } else if (atual != null) {
            cliente.carregarSenhaHash(atual.getSenhaHash()); // mantém a senha que já existia
        } else {
            throw new IllegalArgumentException("Defina uma senha pro cliente.");
        }
        return cliente;
    }

    @Override
    protected void preencherCampos(Cliente cliente) {
        campoNome.setText(cliente.getNome());
        campoEmail.setText(cliente.getEmail());
        campoCpf.setText("");
        campoCpf.putClientProperty(Estilo.DICA, cliente.getCpfMascarado()); // vazio = mantém o CPF
        campoCpf.repaint();
        campoNascimento.setText(Formato.data(cliente.getDataNascimento()));
        campoTelefone.setText(Formato.telefone(cliente.getTelefone()));
        campoSenha.setText("");
        campoSenha.putClientProperty(Estilo.DICA, "mantém a atual"); // vazia = não muda a senha
        campoSenha.repaint();
    }

    @Override
    protected void limparCampos() {
        campoNome.setText("");
        campoEmail.setText("");
        campoCpf.setText("");
        campoCpf.putClientProperty(Estilo.DICA, "000.000.000-00"); // cliente novo: o CPF é obrigatório
        campoCpf.repaint();
        campoNascimento.setText("");
        campoTelefone.setText("");
        campoSenha.setText("");
        campoSenha.putClientProperty(Estilo.DICA, null); // cliente novo: a senha é obrigatória
        campoSenha.repaint();
    }

    @Override
    protected Object valorDaColuna(Cliente cliente, int coluna) {
        return switch (coluna) {
            case 0 -> cliente.getId();
            case 1 -> cliente.getNome();
            case 2 -> cliente.getEmail();
            case 3 -> cliente.getCpfMascarado(); // LGPD
            default -> Formato.telefone(cliente.getTelefone());
        };
    }

    @Override
    protected void configurarColunas(JTable tabela) {
        int[] larguras = {70, 220, 240, 140, 140};
        for (int i = 0; i < larguras.length; i++) {
            tabela.getColumnModel().getColumn(i).setPreferredWidth(larguras[i]);
        }
    }

    @Override
    protected int idDe(Cliente cliente) {
        return cliente.getId();
    }

    @Override
    protected void definirId(Cliente cliente, int id) {
        cliente.setId(id);
    }

    @Override
    protected String descricaoDe(Cliente cliente) {
        return cliente.getNome();
    }

    // ---------- Auxiliares de layout ----------

    static JPanel ladoALado(JComponent esquerda, JComponent direita) {
        JPanel painel = new JPanel(new GridLayout(1, 2, 12, 0));
        painel.setOpaque(false);
        painel.add(esquerda);
        painel.add(direita);
        return painel;
    }
}
