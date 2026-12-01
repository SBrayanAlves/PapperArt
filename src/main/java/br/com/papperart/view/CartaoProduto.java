package br.com.papperart.view;

import br.com.papperart.model.Produto;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.util.function.Consumer;

/**
 * Um produto na vitrine: a "foto" (a ilustração da categoria, enquanto não tem foto de
 * verdade), o nome, o preço, o estoque e o botão Comprar. Igual aos cards da loja virtual.
 */
public class CartaoProduto extends JPanel {

    private static final int ESTOQUE_BAIXO = 5;

    public CartaoProduto(Produto produto, Consumer<Produto> aoComprar) {
        super(new BorderLayout(0, 8));
        setBackground(Estilo.BRANCO);
        setBorder(BorderFactory.createCompoundBorder(
                new BordaArredondada(Estilo.ROSA_SUAVE, 24),
                BorderFactory.createEmptyBorder(6, 2, 10, 2)));

        add(new Foto(produto), BorderLayout.NORTH);

        JLabel nome = new JLabel("<html><div style='text-align:center'>"
                + produto.getNome().toUpperCase() + "</div></html>", SwingConstants.CENTER);
        nome.setFont(Estilo.fonte(Font.PLAIN, 13));
        nome.setForeground(Estilo.ROSA_FORTE);

        JLabel categoria = new JLabel(PainelProdutos.nomeDa(produto.getCategoria()), SwingConstants.CENTER);
        categoria.setFont(Estilo.fonte(Font.PLAIN, 11));
        categoria.setForeground(Estilo.CINZA_TEXTO);

        JLabel preco = new JLabel(Formato.moeda(produto.getPreco()), SwingConstants.CENTER);
        preco.setFont(Estilo.fonte(Font.BOLD, 17));

        JLabel estoque = new JLabel(textoDoEstoque(produto.getEstoque()), SwingConstants.CENTER);
        estoque.setFont(Estilo.fonte(Font.PLAIN, 11));
        estoque.setForeground(produto.getEstoque() <= ESTOQUE_BAIXO ? Estilo.ROSA_FORTE : Estilo.CINZA_TEXTO);

        JPanel textos = new JPanel(new GridLayout(0, 1, 0, 2));
        textos.setOpaque(false);
        textos.add(nome);
        textos.add(categoria);
        textos.add(preco);
        textos.add(estoque);
        add(textos, BorderLayout.CENTER);

        JButton comprar = Estilo.botaoPrincipal(produto.getEstoque() == 0 ? "Esgotado" : "Comprar");
        comprar.setEnabled(produto.getEstoque() > 0);
        comprar.setPreferredSize(new Dimension(0, 38));
        comprar.addActionListener(e -> aoComprar.accept(produto));
        JPanel rodape = new JPanel(new BorderLayout());
        rodape.setOpaque(false);
        rodape.setBorder(BorderFactory.createEmptyBorder(0, 18, 0, 18));
        rodape.add(comprar, BorderLayout.CENTER);
        add(rodape, BorderLayout.SOUTH);
    }

    private static String textoDoEstoque(int estoque) {
        if (estoque == 0) {
            return "Sem estoque";
        }
        return estoque <= ESTOQUE_BAIXO ? "Últimas " + estoque + " unidades!" : estoque + " em estoque";
    }

    /** O lugar da foto: um quadro rosa clarinho com a ilustração da categoria (D35). */
    private static class Foto extends JComponent {

        private static final int TAMANHO_DO_DESENHO = 96;

        private final IconeCategoria desenho;

        Foto(Produto produto) {
            this.desenho = new IconeCategoria(produto.getCategoria(), TAMANHO_DO_DESENHO);
            setPreferredSize(new Dimension(0, 130));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int margem = 10;
            g2.setColor(Estilo.ROSA_SUAVE);
            g2.fillRoundRect(margem, 4, getWidth() - 2 * margem, getHeight() - 8, 22, 22);
            int x = (getWidth() - desenho.getIconWidth()) / 2;
            int y = (getHeight() - desenho.getIconHeight()) / 2;
            desenho.paintIcon(this, g2, x, y);
            g2.dispose();
        }
    }
}
