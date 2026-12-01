package br.com.papperart.view;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * A barra de rolagem da vitrine, como a das lojas virtuais (D42): uma linha rosa fininha,
 * que engrossa e ganha um fundo rosa clarinho quando o mouse passa por cima.
 * <p>
 * Ela sempre ocupa a mesma largura (12 px), apareça fina ou grossa: a vitrine nunca muda de
 * largura, então as abas não voltam a tremer.
 * <p>
 * Herda de {@link BasicScrollBarUI}, o desenho padrão da barra no Swing, e sobrescreve só o
 * que muda: o trilho, o "polegar" (a parte que se arrasta) e os botões de seta (que somem).
 */
public class BarraFina extends BasicScrollBarUI {

    private static final int LARGURA = 12;
    private static final int FINA = 3;

    private boolean mouseEmCima;

    @Override
    protected void installListeners() {
        super.installListeners();
        scrollbar.setOpaque(false); // sem fundo: parece flutuar em cima da vitrine
        scrollbar.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                mouseEmCima = true;
                scrollbar.repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                mouseEmCima = false;
                scrollbar.repaint();
            }
        });
    }

    @Override
    public Dimension getPreferredSize(JComponent c) {
        return new Dimension(LARGURA, LARGURA);
    }

    /** Sem as setinhas de cima e de baixo. */
    @Override
    protected JButton createDecreaseButton(int orientacao) {
        return semBotao();
    }

    @Override
    protected JButton createIncreaseButton(int orientacao) {
        return semBotao();
    }

    private static JButton semBotao() {
        JButton nada = new JButton();
        nada.setPreferredSize(new Dimension(0, 0));
        nada.setMinimumSize(new Dimension(0, 0));
        nada.setMaximumSize(new Dimension(0, 0));
        return nada;
    }

    /** O trilho só aparece com o mouse em cima. */
    @Override
    protected void paintTrack(Graphics g, JComponent c, Rectangle trilho) {
        if (destacada()) {
            Graphics2D g2 = suave(g);
            g2.setColor(Estilo.ROSA_SUAVE);
            g2.fillRoundRect(trilho.x + 1, trilho.y + 2, trilho.width - 2, trilho.height - 4, LARGURA, LARGURA);
            g2.dispose();
        }
    }

    /** Fina e encostada na direita; com o mouse em cima (ou arrastando), larga e mais forte. */
    @Override
    protected void paintThumb(Graphics g, JComponent c, Rectangle polegar) {
        if (polegar.isEmpty() || !scrollbar.isEnabled()) {
            return;
        }
        Graphics2D g2 = suave(g);
        if (destacada()) {
            g2.setColor(isDragging ? Estilo.ROSA_FORTE : Estilo.ROSA);
            g2.fillRoundRect(polegar.x + 2, polegar.y + 3, polegar.width - 4, polegar.height - 6, 8, 8);
        } else {
            g2.setColor(Estilo.ROSA);
            int x = polegar.x + polegar.width - FINA - 2;
            g2.fillRoundRect(x, polegar.y + 3, FINA, polegar.height - 6, FINA, FINA);
        }
        g2.dispose();
    }

    private boolean destacada() {
        return mouseEmCima || isDragging;
    }

    private static Graphics2D suave(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        return g2;
    }
}
