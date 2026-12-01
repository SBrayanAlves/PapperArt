package br.com.papperart.view;

import javax.swing.border.AbstractBorder;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;

/**
 * Borda com os cantos bem arredondados (formato de pílula), como os campos da loja virtual.
 */
public class BordaArredondada extends AbstractBorder {

    private final Color cor;
    private final int raio;

    public BordaArredondada(Color cor, int raio) {
        this.cor = cor;
        this.raio = raio;
    }

    @Override
    public void paintBorder(Component c, Graphics g, int x, int y, int largura, int altura) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(cor);
        g2.setStroke(new BasicStroke(1.2f));
        g2.drawRoundRect(x, y, largura - 1, altura - 1, raio, raio);
        g2.dispose();
    }

    /** O espaço entre a borda e o texto. */
    @Override
    public Insets getBorderInsets(Component c) {
        return new Insets(7, raio / 2, 7, raio / 2);
    }

    @Override
    public Insets getBorderInsets(Component c, Insets insets) {
        Insets i = getBorderInsets(c);
        insets.set(i.top, i.left, i.bottom, i.right);
        return insets;
    }
}
