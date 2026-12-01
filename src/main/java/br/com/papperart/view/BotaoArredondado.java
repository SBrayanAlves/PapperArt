package br.com.papperart.view;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Botão em formato de pílula, com a cor da paleta e outra cor quando o mouse passa por cima.
 * <p>
 * Herda de {@code JButton} e sobrescreve só o desenho ({@code paintComponent}): o resto
 * (clique, teclado, ActionListener) continua sendo o do Swing.
 */
public class BotaoArredondado extends JButton {

    private Color corFundo;
    private Color corMouse;
    private Color corBorda; // null = sem borda
    private boolean mouseEmCima;

    /** Botão cheio, ex: azul com texto branco. */
    public BotaoArredondado(String texto, Color corFundo, Color corMouse, Color corTexto) {
        this(texto, corFundo, corMouse, corTexto, null);
    }

    /** Botão com borda, ex: fundo branco, borda e texto rosa. */
    public BotaoArredondado(String texto, Color corFundo, Color corMouse, Color corTexto, Color corBorda) {
        super(texto);
        this.corFundo = corFundo;
        this.corMouse = corMouse;
        this.corBorda = corBorda;

        setForeground(corTexto);
        setFont(Estilo.fonte(java.awt.Font.BOLD, 14));
        setContentAreaFilled(false); // quem pinta o fundo é o paintComponent
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        // O espaço em volta do texto. É uma borda vazia, e não a margem, porque o FlatLaf
        // somaria a margem com a borda dele, e o botão ficaria maior que o desenhado
        setBorder(BorderFactory.createEmptyBorder(9, 26, 9, 26));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                mouseEmCima = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                mouseEmCima = false;
                repaint();
            }
        });
    }

    /** Troca as cores (ex: o botão selecionado de um seletor). */
    public void setCores(Color corFundo, Color corMouse, Color corTexto, Color corBorda) {
        this.corFundo = corFundo;
        this.corMouse = corMouse;
        this.corBorda = corBorda;
        setForeground(corTexto);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int altura = getHeight();
        Color fundo = !isEnabled() ? Estilo.CINZA_CLARO : (mouseEmCima ? corMouse : corFundo);
        g2.setColor(fundo);
        g2.fillRoundRect(0, 0, getWidth() - 1, altura - 1, altura, altura);
        if (corBorda != null) {
            g2.setColor(corBorda);
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRoundRect(0, 0, getWidth() - 1, altura - 1, altura, altura);
        }
        g2.dispose();
        super.paintComponent(g); // o texto
    }
}
