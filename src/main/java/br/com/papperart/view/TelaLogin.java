package br.com.papperart.view;

import br.com.papperart.exception.BancoDeDadosException;
import br.com.papperart.exception.LoginInvalidoException;
import br.com.papperart.model.Funcionario;
import br.com.papperart.seguranca.Autenticacao;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/**
 * A primeira janela: o login de quem trabalha na loja.
 */
public class TelaLogin extends JFrame {

    private final JTextField campoEmail = Estilo.campo();
    private final JPasswordField campoSenha = Estilo.campoSenha();
    private final JLabel mensagemErro = new JLabel(" ", SwingConstants.CENTER);
    private final JButton botaoEntrar = Estilo.botaoPrincipal("Entrar");

    public TelaLogin() {
        super("Paper Art · Entrar");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setIconImage(Estilo.icone());
        getContentPane().setBackground(Estilo.BRANCO);
        setLayout(new BorderLayout());

        add(Estilo.faixa("Gestão da loja"), BorderLayout.NORTH);
        add(montarFormulario(), BorderLayout.CENTER);

        botaoEntrar.addActionListener(e -> entrar());
        getRootPane().setDefaultButton(botaoEntrar); // o Enter também entra

        setSize(440, 590);
        setResizable(false);
        setLocationRelativeTo(null); // abre no meio da tela
    }

    private JPanel montarFormulario() {
        JPanel painel = new JPanel(new GridBagLayout());
        painel.setBackground(Estilo.BRANCO);
        painel.setBorder(BorderFactory.createEmptyBorder(20, 50, 20, 50));

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;

        c.gridy = 0;
        c.fill = GridBagConstraints.NONE;
        c.insets = new Insets(0, 0, 14, 0);
        painel.add(Estilo.logo(100), c);

        c.gridy = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 22, 0);
        painel.add(Estilo.titulo("Entrar"), c);

        c.gridy = 2;
        c.insets = new Insets(0, 6, 6, 0);
        painel.add(Estilo.rotulo("E-mail"), c);

        c.gridy = 3;
        c.insets = new Insets(0, 0, 14, 0);
        campoEmail.setPreferredSize(new Dimension(0, 42));
        painel.add(campoEmail, c);

        c.gridy = 4;
        c.insets = new Insets(0, 6, 6, 0);
        painel.add(Estilo.rotulo("Senha"), c);

        c.gridy = 5;
        c.insets = new Insets(0, 0, 8, 0);
        campoSenha.setPreferredSize(new Dimension(0, 42));
        painel.add(campoSenha, c);

        c.gridy = 6;
        c.insets = new Insets(0, 0, 8, 0);
        mensagemErro.setForeground(Estilo.ROSA_FORTE);
        mensagemErro.setFont(Estilo.fonte(Font.BOLD, 13));
        painel.add(mensagemErro, c);

        c.gridy = 7;
        c.insets = new Insets(0, 0, 14, 0);
        botaoEntrar.setPreferredSize(new Dimension(0, 44));
        painel.add(botaoEntrar, c);

        c.gridy = 8;
        c.insets = new Insets(0, 0, 0, 0);
        JLabel dica = new JLabel("Acesso só para quem trabalha na loja.", SwingConstants.CENTER);
        dica.setForeground(Estilo.CINZA_TEXTO);
        dica.setFont(Estilo.fonte(Font.PLAIN, 12));
        painel.add(dica, c);

        return painel;
    }

    private void entrar() {
        mensagemErro.setText(" ");
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        try {
            Funcionario funcionario = Autenticacao.entrarNaGestao(
                    campoEmail.getText(), new String(campoSenha.getPassword()));
            new TelaGestao(funcionario).setVisible(true);
            dispose();
        } catch (LoginInvalidoException e) {
            // A8: a exceção personalizada, lançada na regra de negócio, aparece na tela
            mensagemErro.setText(e.getMessage());
            campoSenha.setText("");
            campoSenha.requestFocusInWindow();
        } catch (BancoDeDadosException e) {
            Estilo.erro(this, e.getMessage()); // ex: o banco fora do ar
        } finally {
            setCursor(Cursor.getDefaultCursor());
        }
    }
}
