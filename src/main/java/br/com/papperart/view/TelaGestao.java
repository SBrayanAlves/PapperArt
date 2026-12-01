package br.com.papperart.view;

import br.com.papperart.model.Funcionario;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A janela principal da área de gestão: o cabeçalho com o logo, o menu das seções
 * (como o menu de categorias da loja virtual) e a seção escolhida embaixo.
 */
public class TelaGestao extends JFrame {

    private final CardLayout cartoes = new CardLayout(); // mostra uma seção por vez
    private final JPanel conteudo = new JPanel(cartoes);
    private final JPanel menu = new JPanel(new FlowLayout(FlowLayout.CENTER, 36, 6));
    private final Map<String, JButton> botoesMenu = new LinkedHashMap<>();
    private final Map<String, Runnable> atualizacoes = new LinkedHashMap<>();

    public TelaGestao(Funcionario funcionario) {
        super("Paper Art · Gestão da loja");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setIconImage(Estilo.icone());
        getContentPane().setBackground(Estilo.BRANCO);
        setLayout(new BorderLayout());

        JPanel topo = new JPanel(new BorderLayout());
        topo.setBackground(Estilo.BRANCO);
        topo.add(Estilo.faixa("Gestão da loja"), BorderLayout.NORTH);
        topo.add(montarCabecalho(funcionario), BorderLayout.CENTER);
        menu.setBackground(Estilo.BRANCO);
        menu.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Estilo.ROSA_FORTE));
        topo.add(menu, BorderLayout.SOUTH);
        add(topo, BorderLayout.NORTH);

        conteudo.setBackground(Estilo.BRANCO);
        add(conteudo, BorderLayout.CENTER);

        PainelPedidos pedidos = new PainelPedidos();
        PainelProdutos produtos = new PainelProdutos();
        PainelClientes clientes = new PainelClientes();
        adicionarSecao("Pedidos", pedidos, pedidos::carregar);
        adicionarSecao("Produtos", produtos, produtos::carregar);
        adicionarSecao("Clientes", clientes, clientes::carregar);
        // RN17: a seção Funcionários só existe pro gerente. É a 1ª barreira; a 2ª é o
        // FuncionarioDAOProtegido, que barra mesmo se alguém chegar lá por outro caminho
        if (funcionario.podeGerenciarFuncionarios()) {
            PainelFuncionarios funcionarios = new PainelFuncionarios(funcionario);
            adicionarSecao("Funcionários", funcionarios, funcionarios::carregar);
        }
        mostrar("Pedidos");

        setSize(1200, 760);
        setMinimumSize(new Dimension(1000, 600));
        setLocationRelativeTo(null);
        setExtendedState(MAXIMIZED_BOTH); // abre ocupando a tela toda
    }

    private JComponent montarCabecalho(Funcionario funcionario) {
        JPanel cabecalho = new JPanel(new BorderLayout());
        cabecalho.setBackground(Estilo.BRANCO);
        cabecalho.setBorder(BorderFactory.createEmptyBorder(6, 48, 2, 48));
        cabecalho.add(Estilo.logo(58), BorderLayout.WEST);

        JLabel ola = new JLabel("Olá, " + funcionario.getNome());
        ola.setFont(Estilo.fonte(Font.BOLD, 15));
        JLabel perfil = new JLabel(funcionario.getPerfil().getNome());
        perfil.setFont(Estilo.fonte(Font.PLAIN, 12));
        perfil.setForeground(Estilo.CINZA_TEXTO);
        JPanel nomes = new JPanel(new GridLayout(2, 1));
        nomes.setOpaque(false);
        nomes.add(ola);
        nomes.add(perfil);

        JButton sair = Estilo.botaoContorno("Sair");
        sair.addActionListener(e -> {
            dispose();
            new TelaLogin().setVisible(true);
        });

        JPanel direita = new JPanel(new FlowLayout(FlowLayout.RIGHT, 18, 8));
        direita.setOpaque(false);
        direita.add(nomes);
        direita.add(sair);
        cabecalho.add(direita, BorderLayout.EAST);
        return cabecalho;
    }

    /**
     * Coloca uma seção nova no menu (Pedidos, Produtos...). O {@code atualizar} roda toda vez
     * que a seção aparece: assim um pedido feito na loja aparece aqui na hora.
     */
    private void adicionarSecao(String nome, JComponent painel, Runnable atualizar) {
        conteudo.add(painel, nome);
        atualizacoes.put(nome, atualizar);
        JButton botao = new JButton(nome.toUpperCase());
        botao.setFont(Estilo.fonte(Font.BOLD, 15));
        botao.setForeground(Estilo.ROSA_FORTE);
        botao.setContentAreaFilled(false);
        botao.setFocusPainted(false);
        botao.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        botao.addActionListener(e -> mostrar(nome));
        botoesMenu.put(nome, botao);
        menu.add(botao);
    }

    /** Mostra a seção e sublinha o item dela no menu. */
    private void mostrar(String nome) {
        cartoes.show(conteudo, nome);
        atualizacoes.get(nome).run(); // busca os dados de novo no banco
        botoesMenu.forEach((secao, botao) -> botao.setBorder(secao.equals(nome)
                ? BorderFactory.createMatteBorder(0, 0, 3, 0, Estilo.ROSA)
                : BorderFactory.createEmptyBorder(0, 0, 3, 0)));
    }
}
