package br.com.papperart.view;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Image;
import java.math.BigDecimal;
import java.net.URL;

/**
 * As cores, as fontes e os componentes prontos das telas, seguindo a paleta da Paper Art
 * (pasta {@code Design/}). Todas as telas usam esta classe: mudou a cor aqui, muda em tudo.
 */
public final class Estilo {

    // ---------- Paleta de cores da Paper Art ----------
    public static final Color ROSA = new Color(0xFF8DBB);       // cor base
    public static final Color ROSA_FORTE = new Color(0xFF2E94); // mouse na cor base, títulos e bordas
    public static final Color AZUL = new Color(0x499EB1);       // cor de destaque (botões de ação)
    public static final Color AZUL_CLARO = new Color(0x00A6CA); // mouse na cor de destaque
    public static final Color BRANCO = Color.WHITE;             // fundo
    public static final Color PRETO = Color.BLACK;              // texto de apoio

    // Tons derivados da paleta (não estão no arquivo da Brittany)
    public static final Color ROSA_SUAVE = new Color(0xFFE6F1); // linha selecionada da tabela
    public static final Color CINZA_CLARO = new Color(0xDDDDDD);
    public static final Color CINZA_TEXTO = new Color(0x777777);

    private static final String FONTE = "Segoe UI";

    private Estilo() {
        // Classe utilitária: só tem métodos estáticos
    }

    /** Configura o visual padrão do Swing antes de abrir a primeira tela. */
    public static void aplicar() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception e) {
            // Se não der, segue com o visual que já estiver configurado
        }
        Font normal = fonte(Font.PLAIN, 14);
        for (Object chave : UIManager.getDefaults().keySet().toArray()) {
            if (chave.toString().endsWith(".font")) {
                UIManager.put(chave, normal);
            }
        }
        UIManager.put("Panel.background", BRANCO);
        UIManager.put("OptionPane.background", BRANCO);
        UIManager.put("OptionPane.messageFont", normal);
        UIManager.put("OptionPane.buttonFont", fonte(Font.BOLD, 13));
        UIManager.put("ComboBox.background", BRANCO);
        UIManager.put("ComboBox.selectionBackground", ROSA_SUAVE);
        UIManager.put("ComboBox.selectionForeground", PRETO);
        UIManager.put("ScrollBar.thumb", ROSA);
        UIManager.put("ToolTip.background", BRANCO);
    }

    public static Font fonte(int estilo, float tamanho) {
        return new Font(FONTE, estilo, Math.round(tamanho));
    }

    // ---------- Textos ----------

    /** Título de seção: rosa, maiúsculo e com um traço embaixo, como "NOVIDADES" na loja virtual. */
    public static JComponent titulo(String texto) {
        JPanel painel = new JPanel(new BorderLayout(0, 6));
        painel.setOpaque(false);
        JLabel rotulo = new JLabel(texto.toUpperCase(), SwingConstants.CENTER);
        rotulo.setFont(fonte(Font.BOLD, 26));
        rotulo.setForeground(ROSA_FORTE);
        JPanel traco = new JPanel();
        traco.setBackground(ROSA);
        traco.setPreferredSize(new Dimension(44, 3));
        JPanel centroTraco = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        centroTraco.setOpaque(false);
        centroTraco.add(traco);
        painel.add(rotulo, BorderLayout.CENTER);
        painel.add(centroTraco, BorderLayout.SOUTH);
        return painel;
    }

    /** Rótulo de campo de formulário. */
    public static JLabel rotulo(String texto) {
        JLabel rotulo = new JLabel(texto);
        rotulo.setFont(fonte(Font.BOLD, 13));
        rotulo.setForeground(PRETO);
        return rotulo;
    }

    // ---------- Campos ----------

    public static JTextField campo() {
        JTextField campo = new JTextField();
        prepararCampo(campo);
        return campo;
    }

    /** Chave da dica que aparece dentro do campo vazio: {@code campo.putClientProperty(Estilo.DICA, "texto")}. */
    public static final String DICA = "paperart.dica";

    /** Campo de busca com uma dica escrita dentro enquanto está vazio, como na loja virtual. */
    public static JTextField campoBusca(String dica) {
        JTextField campo = new JTextField() {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                super.paintComponent(g);
                pintarDica(this, g);
            }
        };
        campo.putClientProperty(DICA, dica);
        prepararCampo(campo);
        return campo;
    }

    /** Campo de senha. Também aceita dica (ex: "mantém a atual", ao editar um cadastro). */
    public static JPasswordField campoSenha() {
        JPasswordField campo = new JPasswordField() {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                super.paintComponent(g);
                pintarDica(this, g);
            }
        };
        prepararCampo(campo);
        return campo;
    }

    /** Escreve a dica em cinza dentro do campo, só enquanto ele está vazio. */
    private static void pintarDica(JTextField campo, java.awt.Graphics g) {
        Object dica = campo.getClientProperty(DICA);
        if (dica == null || campo.getDocument().getLength() > 0) {
            return;
        }
        java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
        g2.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING,
                java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setColor(CINZA_TEXTO);
        g2.setFont(campo.getFont().deriveFont(Font.PLAIN));
        java.awt.Insets margem = campo.getInsets();
        java.awt.FontMetrics medidas = g2.getFontMetrics();
        int y = (campo.getHeight() + medidas.getAscent() - medidas.getDescent()) / 2;
        g2.drawString(dica.toString(), margem.left, y);
        g2.dispose();
    }

    private static void prepararCampo(JTextField campo) {
        campo.setFont(fonte(Font.PLAIN, 14));
        campo.setBorder(new BordaArredondada(ROSA_FORTE, 30));
        campo.setBackground(BRANCO);
        campo.setOpaque(false);
        campo.setCaretColor(ROSA_FORTE);
        campo.setSelectionColor(ROSA_SUAVE);
        campo.setSelectedTextColor(PRETO);
    }

    /** Caixa de opções com a mesma borda arredondada dos campos e uma setinha rosa. */
    public static <T> JComboBox<T> combo(T[] opcoes) {
        JComboBox<T> combo = new JComboBox<>(opcoes);
        combo.setUI(new javax.swing.plaf.basic.BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton seta = new javax.swing.plaf.basic.BasicArrowButton(
                        SwingConstants.SOUTH, BRANCO, BRANCO, ROSA_FORTE, BRANCO);
                seta.setBorder(BorderFactory.createEmptyBorder());
                return seta;
            }
        });
        combo.setFont(fonte(Font.PLAIN, 14));
        combo.setBackground(BRANCO);
        combo.setBorder(new BordaArredondada(ROSA_FORTE, 30));
        return combo;
    }

    /** Um campo com o rótulo em cima. */
    public static JPanel campoComRotulo(String rotulo, JComponent campo) {
        JPanel painel = new JPanel(new BorderLayout(0, 4));
        painel.setOpaque(false);
        JLabel texto = rotulo(rotulo);
        texto.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 0));
        painel.add(texto, BorderLayout.NORTH);
        campo.setPreferredSize(new Dimension(0, 36));
        painel.add(campo, BorderLayout.CENTER);
        return painel;
    }

    // ---------- Botões ----------

    /** Botão de ação principal (Salvar, Entrar): azul, como o "Comprar" da loja virtual. */
    public static JButton botaoPrincipal(String texto) {
        return new BotaoArredondado(texto, AZUL, AZUL_CLARO, BRANCO);
    }

    /** Botão rosa (ex: Excluir). */
    public static JButton botaoRosa(String texto) {
        return new BotaoArredondado(texto, ROSA, ROSA_FORTE, BRANCO);
    }

    /** Botão só com a borda (ex: Novo, Sair). */
    public static JButton botaoContorno(String texto) {
        return new BotaoArredondado(texto, BRANCO, ROSA_SUAVE, ROSA_FORTE, ROSA_FORTE);
    }

    // ---------- Logo e cabeçalho ----------

    /** O logo, na altura pedida. Se a imagem não for encontrada, mostra o nome escrito. */
    public static JLabel logo(int altura) {
        URL arquivo = Estilo.class.getResource("/imagens/logo.png");
        if (arquivo == null) {
            JLabel texto = new JLabel("paper art");
            texto.setFont(fonte(Font.BOLD, altura / 2f));
            texto.setForeground(ROSA_FORTE);
            return texto;
        }
        ImageIcon original = new ImageIcon(arquivo);
        int largura = original.getIconWidth() * altura / original.getIconHeight();
        Image imagem = original.getImage().getScaledInstance(largura, altura, Image.SCALE_SMOOTH);
        return new JLabel(new ImageIcon(imagem));
    }

    /** A imagem do logo, pro ícone da janela. */
    public static Image icone() {
        URL arquivo = Estilo.class.getResource("/imagens/logo.png");
        return (arquivo == null) ? null : new ImageIcon(arquivo).getImage();
    }

    /** A faixa rosa do topo, como a do cupom na loja virtual. */
    public static JComponent faixa(String texto) {
        JLabel faixa = new JLabel(texto, SwingConstants.CENTER);
        faixa.setOpaque(true);
        faixa.setBackground(ROSA);
        faixa.setForeground(BRANCO);
        faixa.setFont(fonte(Font.BOLD, 13));
        faixa.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));
        return faixa;
    }

    // ---------- Tabela ----------

    /** Tabela no estilo da loja: cabeçalho rosa, linhas altas e seleção rosa clarinho. */
    public static void estilizar(JTable tabela) {
        tabela.setFont(fonte(Font.PLAIN, 14));
        tabela.setRowHeight(32);
        tabela.setShowVerticalLines(false);
        tabela.setGridColor(ROSA_SUAVE);
        tabela.setSelectionBackground(ROSA_SUAVE);
        tabela.setSelectionForeground(PRETO);
        tabela.setFillsViewportHeight(true);
        tabela.setBackground(BRANCO);

        JTableHeader cabecalho = tabela.getTableHeader();
        cabecalho.setReorderingAllowed(false);
        cabecalho.setPreferredSize(new Dimension(0, 36));
        DefaultTableCellRenderer desenhoCabecalho = new DefaultTableCellRenderer();
        desenhoCabecalho.setBackground(ROSA);
        desenhoCabecalho.setForeground(BRANCO);
        desenhoCabecalho.setFont(fonte(Font.BOLD, 13));
        desenhoCabecalho.setHorizontalAlignment(SwingConstants.LEFT);
        desenhoCabecalho.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        cabecalho.setDefaultRenderer((t, valor, selecionado, foco, linha, coluna) -> {
            JLabel celula = (JLabel) desenhoCabecalho.getTableCellRendererComponent(t, valor, false, false, linha, coluna);
            celula.setFont(fonte(Font.BOLD, 13));
            celula.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10)); // o Swing troca a borda a cada célula
            return celula;
        });

        CelulaComEspaco celula = new CelulaComEspaco();
        tabela.setDefaultRenderer(Object.class, celula);
        tabela.setDefaultRenderer(Integer.class, celula);
        tabela.setDefaultRenderer(BigDecimal.class, celula);
    }

    /**
     * Desenha as células com um espaço à esquerda. Valores em dinheiro aparecem como
     * R$ 12,90, mas continuam sendo {@code BigDecimal}: a coluna ordena como número.
     */
    private static class CelulaComEspaco extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tabela, Object valor, boolean selecionada,
                                                       boolean foco, int linha, int coluna) {
            Object texto = (valor instanceof BigDecimal dinheiro) ? Formato.moeda(dinheiro) : valor;
            super.getTableCellRendererComponent(tabela, texto, selecionada, false, linha, coluna);
            setHorizontalAlignment(SwingConstants.LEFT);
            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
            return this;
        }
    }

    public static JScrollPane rolagem(Component conteudo) {
        JScrollPane rolagem = new JScrollPane(conteudo);
        rolagem.setBorder(BorderFactory.createLineBorder(ROSA));
        rolagem.getViewport().setBackground(BRANCO);
        return rolagem;
    }

    // ---------- Mensagens ----------

    /** Regra de negócio quebrada (ex: preço negativo): aviso amarelo. */
    public static void aviso(Component pai, String mensagem) {
        JOptionPane.showMessageDialog(pai, mensagem, "Atenção", JOptionPane.WARNING_MESSAGE);
    }

    /** Problema no banco (ex: fora do ar): erro vermelho. */
    public static void erro(Component pai, String mensagem) {
        JOptionPane.showMessageDialog(pai, mensagem, "Erro", JOptionPane.ERROR_MESSAGE);
    }

    public static boolean confirmar(Component pai, String pergunta) {
        return JOptionPane.showConfirmDialog(pai, pergunta, "Confirmar",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }
}
