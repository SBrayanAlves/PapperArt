package br.com.papperart.view;

import javax.imageio.ImageIO;
import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * O carrossel de banners da vitrine, como o da loja virtual: troca de banner sozinho
 * a cada 5 segundos, e um clique passa pro próximo. As artes são da Brittany (pasta Design).
 */
public class PainelBanner extends JPanel {

    private static final int INTERVALO = 5000; // milissegundos
    private static final double PROPORCAO = 398.0 / 1400.0; // altura ÷ largura dos banners

    private final List<BufferedImage> banners = new ArrayList<>();
    private int atual;

    public PainelBanner() {
        setOpaque(false);
        for (int i = 1; i <= 4; i++) {
            carregar("/imagens/banners/banner" + i + ".jpg");
        }
        if (banners.size() > 1) {
            new Timer(INTERVALO, e -> proximo()).start();
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    proximo();
                }
            });
        }
    }

    private void carregar(String caminho) {
        try (InputStream arquivo = getClass().getResourceAsStream(caminho)) {
            if (arquivo != null) {
                banners.add(ImageIO.read(arquivo));
            }
        } catch (IOException e) {
            // Banner que não carrega é só pulado: a vitrine funciona sem ele
        }
    }

    private void proximo() {
        atual = (atual + 1) % banners.size();
        repaint();
    }

    /** A altura acompanha a largura, mantendo a proporção do banner. */
    @Override
    public Dimension getPreferredSize() {
        int largura = (getParent() == null) ? 900 : getParent().getWidth();
        return banners.isEmpty() ? new Dimension(0, 0) : new Dimension(largura, (int) (largura * PROPORCAO));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (banners.isEmpty()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int largura = getWidth();
        int altura = (int) (largura * PROPORCAO);
        g2.drawImage(banners.get(atual), 0, 0, largura, altura, null);

        // As bolinhas embaixo: a do banner atual fica cheia
        int diametro = 10;
        int espaco = 8;
        int total = banners.size() * diametro + (banners.size() - 1) * espaco;
        int x = (largura - total) / 2;
        int y = altura - diametro - 12;
        g2.setStroke(new BasicStroke(1.5f));
        for (int i = 0; i < banners.size(); i++) {
            g2.setColor(Estilo.BRANCO);
            g2.fillOval(x, y, diametro, diametro);
            g2.setColor(Estilo.ROSA);
            if (i == atual) {
                g2.fillOval(x, y, diametro, diametro);
            } else {
                g2.drawOval(x, y, diametro, diametro);
            }
            x += diametro + espaco;
        }
        g2.dispose();
    }
}
