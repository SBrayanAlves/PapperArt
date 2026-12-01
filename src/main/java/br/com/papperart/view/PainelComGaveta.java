package br.com.papperart.view;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Uma tela com uma gaveta lateral, como o carrinho da loja virtual ({@code Design/Telas/Carrinho.jpeg}):
 * a gaveta abre por cima da tela, deslizando da direita, e o resto fica escurecido.
 * Fecha no X, no Esc ou com um clique fora dela.
 * <p>
 * A mesma gaveta mostra o que a tela pedir, cada coisa com o seu título e a sua largura:
 * na loja, o carrinho, os "Meus pedidos" e o pagamento (D43).
 * <p>
 * Usa as camadas do Swing ({@link JLayeredPane}): a tela fica na camada de baixo, e o
 * fundo escuro e a gaveta, nas de cima.
 */
public class PainelComGaveta extends JLayeredPane {

    private static final int ESCURO_MAXIMO = 100; // transparência do fundo escuro (0 a 255)

    private final JComponent tela;
    private final JComponent fundo = new FundoEscuro();
    private final JPanel gaveta = new JPanel(new BorderLayout());
    private final JLabel titulo = new JLabel();
    private final JPanel corpo = new JPanel(new BorderLayout()); // o conteúdo da vez
    private final Timer animacao = new Timer(15, e -> animar());

    private int larguraDaGaveta = 390;
    private double abertura; // 0 = fechada, 1 = aberta; no meio da animação, entre os dois
    private boolean abrindo;

    /** @param tela a tela de sempre (fica embaixo) */
    public PainelComGaveta(JComponent tela) {
        this.tela = tela;
        gaveta.setBackground(Estilo.BRANCO);
        corpo.setOpaque(false);
        gaveta.add(cabecalho(), BorderLayout.NORTH);
        gaveta.add(corpo, BorderLayout.CENTER);

        add(tela, DEFAULT_LAYER);
        add(fundo, PALETTE_LAYER);
        add(gaveta, MODAL_LAYER);
        fundo.setVisible(false);
        gaveta.setVisible(false);

        // O Esc fecha a gaveta
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "fecharGaveta");
        getActionMap().put("fecharGaveta", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                fechar();
            }
        });
    }

    /**
     * Mostra o conteúdo na gaveta. Se ela estiver fechada, abre deslizando; se já estiver
     * aberta (ex: do carrinho pro pagamento), só troca o que está dentro.
     *
     * @param titulo   o título no topo, ex: "MEU CARRINHO"
     * @param conteudo o que vai dentro
     * @param largura  a largura da gaveta, em pixels
     */
    public void abrir(String titulo, JComponent conteudo, int largura) {
        this.titulo.setText(titulo);
        corpo.removeAll();
        corpo.add(conteudo, BorderLayout.CENTER);
        larguraDaGaveta = largura;
        doLayout();
        gaveta.revalidate();
        gaveta.repaint();
        if (!isAberta() || !abrindo) {
            abrindo = true;
            fundo.setVisible(true);
            gaveta.setVisible(true);
            animacao.start();
        }
    }

    /** O título da gaveta aberta, ex: "MEU CARRINHO". */
    public String getTitulo() {
        return titulo.getText();
    }

    public void fechar() {
        if (isAberta()) {
            abrindo = false;
            animacao.start();
        }
    }

    public boolean isAberta() {
        return gaveta.isVisible();
    }

    /** Um passo da animação (a cada 15 ms): a gaveta anda um pouco e o fundo escurece um pouco. */
    private void animar() {
        abertura += abrindo ? 0.125 : -0.125; // 8 passos: uns 120 ms
        if (abertura >= 1) {
            abertura = 1;
            animacao.stop();
        } else if (abertura <= 0) {
            abertura = 0;
            animacao.stop();
            fundo.setVisible(false);
            gaveta.setVisible(false);
        }
        doLayout();
        repaint();
    }

    /** Onde fica cada camada. A gaveta entra pela direita, mais rápido no começo e devagar no fim. */
    @Override
    public void doLayout() {
        int largura = getWidth();
        int altura = getHeight();
        tela.setBounds(0, 0, largura, altura);
        fundo.setBounds(0, 0, largura, altura);
        int larguraGaveta = Math.min(larguraDaGaveta, largura);
        double suave = 1 - Math.pow(1 - abertura, 3);
        int x = largura - (int) Math.round(larguraGaveta * suave);
        gaveta.setBounds(x, 0, larguraGaveta, altura);
        gaveta.validate();
    }

    @Override
    public Dimension getPreferredSize() {
        return tela.getPreferredSize();
    }

    @Override
    public Dimension getMinimumSize() {
        return tela.getMinimumSize();
    }

    private JComponent cabecalho() {
        JPanel cabecalho = new JPanel(new BorderLayout());
        cabecalho.setOpaque(false);
        cabecalho.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(0, 22, 0, 14),
                BorderFactory.createMatteBorder(0, 0, 1, 0, Estilo.ROSA_SUAVE)));
        titulo.setFont(Estilo.fonte(Font.BOLD, 20));
        titulo.setBorder(BorderFactory.createEmptyBorder(20, 0, 16, 0));
        cabecalho.add(titulo, BorderLayout.CENTER);
        cabecalho.add(new BotaoFechar(), BorderLayout.EAST);
        return cabecalho;
    }

    /** O X rosa do canto da gaveta. */
    private class BotaoFechar extends JButton {

        BotaoFechar() {
            setToolTipText("Fechar");
            setPreferredSize(new Dimension(44, 44));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addActionListener(e -> fechar());
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (getModel().isRollover()) { // o mouse em cima: um círculo rosa clarinho atrás
                g2.setColor(Estilo.ROSA_SUAVE);
                g2.fillOval(getWidth() / 2 - 18, getHeight() / 2 - 18, 36, 36);
            }
            g2.setColor(getModel().isRollover() ? Estilo.ROSA_FORTE : Estilo.ROSA);
            g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int meio = 7; // metade do tamanho do X, sempre no centro do botão
            int cx = getWidth() / 2;
            int cy = getHeight() / 2;
            g2.drawLine(cx - meio, cy - meio, cx + meio, cy + meio);
            g2.drawLine(cx + meio, cy - meio, cx - meio, cy + meio);
            g2.dispose();
        }
    }

    /** O fundo escurecido: clicar nele fecha a gaveta, e a vitrine embaixo não rola. */
    private class FundoEscuro extends JComponent {

        FundoEscuro() {
            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    fechar();
                }
            });
            addMouseWheelListener(e -> { }); // "segura" a roda do mouse aqui
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            int escuro = (int) Math.round(ESCURO_MAXIMO * abertura);
            g2.setColor(new Color(0, 0, 0, escuro));
            g2.fillRect(0, 0, getWidth(), getHeight());
            // Uma sombra suave na beira da gaveta
            int beira = gaveta.getX();
            g2.setPaint(new GradientPaint(beira - 18, 0, new Color(0, 0, 0, 0), beira, 0, new Color(0, 0, 0, escuro / 2)));
            g2.fillRect(beira - 18, 0, 18, getHeight());
            g2.dispose();
        }
    }
}
