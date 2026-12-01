package br.com.papperart.view;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import com.formdev.flatlaf.icons.FlatSearchIcon;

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
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.image.BaseMultiResolutionImage;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.net.URL;
import java.util.Map;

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

    /**
     * Configura o visual antes de abrir a primeira tela (D33).
     * <p>
     * O FlatLaf troca a aparência padrão do Swing (o "Metal", de 1998) por uma moderna e
     * flat. Depois, cada {@code UIManager.put} ajusta um detalhe pra paleta da Paper Art.
     */
    public static void aplicar() {
        // As "variáveis" do tema: o fundo branco e o rosa da paleta como cor de destaque
        FlatLaf.setGlobalExtraDefaults(Map.of(
                "@background", "#FFFFFF",
                "@accentColor", "#FF2E94"));
        FlatLightLaf.setup();
        UIManager.put("defaultFont", fonte(Font.PLAIN, 14));

        // Formato de pílula nos botões, campos e caixas de opções, como na loja virtual
        UIManager.put("Button.arc", 999);
        UIManager.put("Component.arc", 999);
        UIManager.put("TextComponent.arc", 999);
        UIManager.put("TextField.margin", new Insets(2, 14, 2, 14));
        UIManager.put("PasswordField.margin", new Insets(2, 14, 2, 14));
        UIManager.put("PasswordField.showRevealButton", true); // o "olhinho" pra ver a senha

        // Bordas rosa; o campo em foco ganha um contorno rosa clarinho em volta
        UIManager.put("Component.borderColor", ROSA_FORTE);
        UIManager.put("Component.focusedBorderColor", ROSA_FORTE);
        UIManager.put("Component.focusColor", ROSA_SUAVE);
        UIManager.put("Component.focusWidth", 2);
        UIManager.put("Component.innerFocusWidth", 0);

        // Os botões das janelas de aviso: o principal azul (como o "Salvar"), os outros com borda rosa
        UIManager.put("Button.foreground", ROSA_FORTE);
        UIManager.put("Button.borderColor", ROSA_FORTE);
        UIManager.put("Button.default.background", AZUL);
        UIManager.put("Button.default.foreground", BRANCO);
        UIManager.put("Button.default.hoverBackground", AZUL_CLARO);
        UIManager.put("Button.default.borderColor", AZUL);
        // Com o foco, o FlatLaf pintava o botão principal de rosa clarinho, e o texto branco
        // sumia (o "OK" invisível do reteste). Agora ele continua azul, com o contorno azul
        UIManager.put("Button.default.focusedBackground", AZUL);
        UIManager.put("Button.default.focusedBorderColor", AZUL);
        UIManager.put("Button.default.focusColor", new Color(0xCFE7EE));

        // Caixa de opções: sem o quadrado do botão, só a setinha rosa
        UIManager.put("ComboBox.buttonStyle", "none");
        UIManager.put("ComboBox.buttonArrowColor", ROSA_FORTE);
        UIManager.put("ComboBox.padding", new Insets(2, 12, 2, 8));
        UIManager.put("ComboBox.selectionBackground", ROSA_SUAVE);
        UIManager.put("ComboBox.selectionForeground", PRETO);
        UIManager.put("List.selectionBackground", ROSA_SUAVE);
        UIManager.put("List.selectionForeground", PRETO);

        // A lupa e o X da busca em rosa
        UIManager.put("SearchField.searchIconColor", ROSA_FORTE);
        UIManager.put("SearchField.clearIconColor", ROSA);

        // Barra de rolagem fina, em rosa (na vitrine da loja ela nem aparece: D36)
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("ScrollBar.thumb", ROSA);
        UIManager.put("ScrollBar.hoverThumbColor", ROSA_FORTE);
        UIManager.put("ScrollBar.pressedThumbColor", ROSA_FORTE);
        UIManager.put("ScrollBar.track", BRANCO);
        UIManager.put("ScrollPane.smoothScrolling", true);

        // Tabelas: só as linhas horizontais, em rosa clarinho
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.intercellSpacing", new Dimension(0, 1));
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
    // O desenho (borda em pílula, foco, dica) é do FlatLaf, configurado no aplicar()

    /**
     * Chave da dica que aparece dentro do campo vazio: {@code campo.putClientProperty(Estilo.DICA, "texto")}.
     * É a propriedade de "placeholder" do FlatLaf: ele mesmo escreve a dica em cinza.
     */
    public static final String DICA = FlatClientProperties.PLACEHOLDER_TEXT;

    /** Campo de texto. Também aceita dica, ex: "000.000.000-00" no CPF vazio. */
    public static JTextField campo() {
        JTextField campo = new JTextField();
        campo.setFont(fonte(Font.PLAIN, 14));
        return campo;
    }

    /** Campo de busca: a dica dentro, a lupa rosa no fim e um X pra limpar, como na loja virtual. */
    public static JTextField campoBusca(String dica) {
        JTextField campo = campo();
        campo.putClientProperty(DICA, dica);
        campo.putClientProperty(FlatClientProperties.TEXT_FIELD_TRAILING_ICON, new FlatSearchIcon());
        campo.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        return campo;
    }

    /** Campo de senha, com o "olhinho" pra ver o que digitou. Também aceita dica (ex: "mantém a atual"). */
    public static JPasswordField campoSenha() {
        JPasswordField campo = new JPasswordField();
        campo.setFont(fonte(Font.PLAIN, 14));
        return campo;
    }

    /** Caixa de opções, no mesmo formato de pílula dos campos, com a setinha rosa. */
    public static <T> JComboBox<T> combo(T[] opcoes) {
        JComboBox<T> combo = new JComboBox<>(opcoes);
        combo.setFont(fonte(Font.PLAIN, 14));
        return combo;
    }

    /** Um campo com o rótulo em cima. */
    public static JPanel campoComRotulo(String rotulo, JComponent campo) {
        return campoComRotulo(rotulo(rotulo), campo);
    }

    /** Um campo com o rótulo em cima, quando o texto do rótulo muda depois (ex: "Valor recebido"). */
    public static JPanel campoComRotulo(JLabel texto, JComponent campo) {
        JPanel painel = new JPanel(new BorderLayout(0, 4));
        painel.setOpaque(false);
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
        // Uma versão pra cada zoom do Windows (100%, 125%, 150% e 200%): o Java desenha a
        // que tem o tamanho dos pixels reais da tela, e o logo não fica esticado (borrado)
        double[] zooms = {1, 1.25, 1.5, 2};
        Image[] versoes = new Image[zooms.length];
        for (int i = 0; i < zooms.length; i++) {
            versoes[i] = redimensionar(original.getImage(),
                    (int) Math.round(largura * zooms[i]), (int) Math.round(altura * zooms[i]));
        }
        return new JLabel(new ImageIcon(new BaseMultiResolutionImage(versoes)));
    }

    /** Redimensiona com qualidade alta (bicúbica), mantendo o fundo transparente. */
    private static BufferedImage redimensionar(Image origem, int largura, int altura) {
        BufferedImage destino = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = destino.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(origem, 0, 0, largura, altura, null);
        g.dispose();
        return destino;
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
