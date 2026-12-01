package br.com.papperart.view;

import br.com.papperart.model.Categoria;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/**
 * A "foto" genérica de cada categoria (D35), desenhada pelo código nas cores da paleta:
 * caderno (escolar), caneta (escritório), pincel (arte), presente e sacola (outros).
 * <p>
 * Implementa a interface {@link Icon} do Swing: qualquer {@code JLabel} ou botão consegue
 * mostrar. Cada desenho é feito num quadro de 100 × 100 e depois ampliado ou reduzido pro
 * tamanho pedido, então fica nítido em qualquer tamanho.
 */
public class IconeCategoria implements Icon {

    private static final Color CONTORNO = Estilo.AZUL;

    private final Categoria categoria;
    private final int tamanho;

    public IconeCategoria(Categoria categoria, int tamanho) {
        this.categoria = categoria;
        this.tamanho = tamanho;
    }

    @Override
    public int getIconWidth() {
        return tamanho;
    }

    @Override
    public int getIconHeight() {
        return tamanho;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.translate(x, y);
        g2.scale(tamanho / 100.0, tamanho / 100.0); // daqui pra baixo, o quadro tem 100 × 100
        g2.setStroke(new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (categoria) {
            case ESCOLAR -> caderno(g2);
            case ESCRITORIO -> caneta(g2);
            case ARTE -> pincel(g2);
            case PRESENTES -> presente(g2);
            case OUTROS -> sacola(g2);
        }
        g2.dispose();
    }

    // ---------- Os desenhos ----------

    private static void caderno(Graphics2D g) {
        pintar(g, new RoundRectangle2D.Double(26, 12, 54, 76, 10, 10), Estilo.ROSA);      // a capa
        pintar(g, new RoundRectangle2D.Double(38, 28, 32, 20, 6, 6), Estilo.BRANCO);       // a etiqueta
        g.setColor(CONTORNO);
        g.drawLine(44, 35, 64, 35);
        g.drawLine(44, 41, 58, 41);
        for (int y = 20; y <= 80; y += 12) {                                              // a espiral
            pintar(g, new Ellipse2D.Double(19, y - 3, 14, 7), Estilo.BRANCO);
        }
    }

    private static void caneta(Graphics2D g) {
        Graphics2D d = (Graphics2D) g.create();
        d.rotate(Math.toRadians(40), 50, 50); // a caneta fica inclinada
        pintar(d, new RoundRectangle2D.Double(41, 10, 18, 14, 8, 8), Estilo.ROSA_FORTE);  // a tampa de trás
        pintar(d, new RoundRectangle2D.Double(41, 20, 18, 46, 6, 6), Estilo.AZUL_CLARO);  // o corpo
        pintar(d, new RoundRectangle2D.Double(41, 58, 18, 12, 4, 4), Estilo.ROSA);        // a parte de segurar
        Path2D ponta = new Path2D.Double();
        ponta.moveTo(41, 70);
        ponta.lineTo(59, 70);
        ponta.lineTo(50, 90);
        ponta.closePath();
        pintar(d, ponta, Estilo.BRANCO);
        d.setColor(CONTORNO);
        d.drawLine(56, 14, 56, 40);                                                       // o clipe
        d.dispose();
    }

    private static void pincel(Graphics2D g) {
        Graphics2D d = (Graphics2D) g.create();
        d.rotate(Math.toRadians(-40), 50, 50);
        pintar(d, new RoundRectangle2D.Double(44, 46, 12, 46, 10, 10), Estilo.ROSA);      // o cabo
        pintar(d, new RoundRectangle2D.Double(41, 34, 18, 14, 4, 4), Estilo.ROSA_SUAVE);  // o metal
        Path2D cerdas = new Path2D.Double();
        cerdas.moveTo(42, 35);
        cerdas.curveTo(40, 22, 46, 12, 50, 6);
        cerdas.curveTo(54, 12, 60, 22, 58, 35);
        cerdas.closePath();
        pintar(d, cerdas, Estilo.AZUL_CLARO);
        Path2D tinta = new Path2D.Double();                                               // a tinta na ponta
        tinta.moveTo(44.5, 18);
        tinta.curveTo(46, 12, 48, 9, 50, 6);
        tinta.curveTo(52, 9, 54, 12, 55.5, 18);
        tinta.closePath();
        d.setColor(Estilo.ROSA_FORTE);
        d.fill(tinta);
        d.dispose();
        pintar(g, new Ellipse2D.Double(66, 70, 12, 12), Estilo.ROSA_FORTE);               // pingos de tinta
        pintar(g, new Ellipse2D.Double(80, 60, 8, 8), Estilo.AZUL_CLARO);
    }

    private static void presente(Graphics2D g) {
        pintar(g, new RoundRectangle2D.Double(20, 44, 60, 42, 6, 6), Estilo.ROSA);        // a caixa
        pintar(g, new RoundRectangle2D.Double(15, 32, 70, 14, 6, 6), Estilo.ROSA_FORTE);  // a tampa
        pintar(g, new RoundRectangle2D.Double(45, 32, 10, 54, 2, 2), Estilo.BRANCO);      // a fita
        pintar(g, new Ellipse2D.Double(28, 14, 22, 18), Estilo.BRANCO);                   // o laço
        pintar(g, new Ellipse2D.Double(50, 14, 22, 18), Estilo.BRANCO);
        pintar(g, new Ellipse2D.Double(44, 24, 12, 10), Estilo.AZUL_CLARO);
    }

    private static void sacola(Graphics2D g) {
        g.setColor(CONTORNO);
        g.drawArc(35, 16, 30, 34, 0, 180);                                                // a alça
        pintar(g, new RoundRectangle2D.Double(20, 34, 60, 54, 10, 10), Estilo.ROSA);      // a sacola
        pintar(g, new Ellipse2D.Double(34, 40, 6, 6), Estilo.BRANCO);                     // os furos da alça
        pintar(g, new Ellipse2D.Double(60, 40, 6, 6), Estilo.BRANCO);
        Path2D estrela = new Path2D.Double();                                             // uma estrelinha
        for (int i = 0; i < 10; i++) {
            double raio = (i % 2 == 0) ? 13 : 5.5;
            double angulo = Math.toRadians(-90 + i * 36);
            double px = 50 + raio * Math.cos(angulo);
            double py = 66 + raio * Math.sin(angulo);
            if (i == 0) {
                estrela.moveTo(px, py);
            } else {
                estrela.lineTo(px, py);
            }
        }
        estrela.closePath();
        g.setColor(Estilo.BRANCO);
        g.fill(estrela);
    }

    /** Preenche a forma com a cor e desenha o contorno azul por cima. */
    private static void pintar(Graphics2D g, Shape forma, Color cor) {
        g.setColor(cor);
        g.fill(forma);
        g.setColor(CONTORNO);
        g.draw(forma);
    }
}
