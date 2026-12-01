package br.com.papperart.view;

import javax.swing.JButton;
import java.awt.BasicStroke;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;

/**
 * O ícone do carrinho no cabeçalho da loja, com uma bolinha azul mostrando quantos itens
 * tem dentro. Clicar abre a gaveta do carrinho.
 * <p>
 * Herda de {@code JButton} e sobrescreve só o desenho, igual ao {@link BotaoArredondado}.
 */
public class BotaoCarrinho extends JButton {

    private int quantidade;

    public BotaoCarrinho() {
        setToolTipText("Meu carrinho");
        setPreferredSize(new Dimension(52, 48));
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    /** Quantas unidades estão no carrinho (a soma das quantidades dos itens). */
    public void setQuantidade(int quantidade) {
        this.quantidade = quantidade;
        getAccessibleContext().setAccessibleName("Meu carrinho: " + quantidade + " itens");
        repaint();
    }

    public int getQuantidade() {
        return quantidade;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        if (getModel().isRollover()) { // o mouse em cima: um círculo rosa clarinho atrás
            g2.setColor(Estilo.ROSA_SUAVE);
            g2.fillOval(2, 4, 42, 42);
        }

        // O carrinho, desenhado num quadro de 46 × 46
        g2.translate(0, 2);
        g2.setColor(Estilo.ROSA_FORTE);
        g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D carrinho = new Path2D.Double();
        carrinho.moveTo(8, 12);   // o cabo
        carrinho.lineTo(13, 12);
        carrinho.lineTo(17, 29);  // o fundo da cesta
        carrinho.lineTo(34, 29);
        carrinho.lineTo(38, 17);  // a frente da cesta
        carrinho.lineTo(14.5, 17);
        g2.draw(carrinho);
        g2.fillOval(16, 32, 5, 5); // as rodinhas
        g2.fillOval(30, 32, 5, 5);
        g2.translate(0, -2);

        // A bolinha com o número de itens
        if (quantidade > 0) {
            String texto = (quantidade > 99) ? "99+" : String.valueOf(quantidade);
            g2.setFont(Estilo.fonte(Font.BOLD, 11));
            FontMetrics medidas = g2.getFontMetrics();
            int largura = Math.max(19, medidas.stringWidth(texto) + 10);
            int x = getWidth() - largura - 1;
            g2.setColor(Estilo.AZUL);
            g2.fillRoundRect(x, 4, largura, 19, 19, 19);
            g2.setColor(Estilo.BRANCO);
            g2.drawString(texto, x + (largura - medidas.stringWidth(texto)) / 2,
                    4 + (19 + medidas.getAscent() - medidas.getDescent()) / 2);
        }
        g2.dispose();
    }
}
