package br.com.papperart.view;

import br.com.papperart.dao.PedidoDAO;
import br.com.papperart.dao.PedidoResumo;
import br.com.papperart.dao.ProdutoDAO;
import br.com.papperart.exception.BancoDeDadosException;
import br.com.papperart.exception.EstoqueInsuficienteException;
import br.com.papperart.model.Categoria;
import br.com.papperart.model.Cliente;
import br.com.papperart.model.ItemPedido;
import br.com.papperart.model.Pedido;
import br.com.papperart.model.Produto;
import br.com.papperart.model.StatusPedido;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A área de compras do cliente: a vitrine (banners + produtos) e o carrinho, que abre numa
 * gaveta lateral pelo ícone do cabeçalho ({@link PainelComGaveta}).
 * <p>
 * O carrinho é o pedido ABERTO do cliente (RN03). Ele é salvo no banco a cada mudança (D27):
 * se o cliente fechar o sistema e voltar outro dia, o carrinho continua lá.
 */
public class TelaLoja extends JFrame {

    private static final int LARGURA_CARTAO = 230;
    private static final int LARGURA_GAVETA = 400;     // carrinho, meus pedidos, compra finalizada
    private static final int LARGURA_PAGAMENTO = 800;  // o pagamento tem mais coisa: gaveta larga

    private final Cliente cliente;
    private final ProdutoDAO produtoDAO = new ProdutoDAO();
    private final PedidoDAO pedidoDAO = new PedidoDAO();

    private List<Produto> produtos = new ArrayList<>();
    private Pedido carrinho; // null = o cliente ainda não tem pedido aberto
    private Categoria categoriaEscolhida; // null = todas

    private final JTextField campoBusca = Estilo.campoBusca("Olá, o que você procura?");
    private final Map<String, JButton> menuCategorias = new LinkedHashMap<>();
    private final GridLayout grade = new GridLayout(0, 4, 18, 18);
    private final JPanel cartoes = new JPanel(grade);
    private final JLabel tituloVitrine = new JLabel("", SwingConstants.CENTER);
    private final JPanel painelCarrinho = new JPanel(new BorderLayout());
    private final BotaoCarrinho botaoCarrinho = new BotaoCarrinho();
    private final PainelComGaveta gaveta;

    public TelaLoja(Cliente cliente) {
        super("Paper Art · Loja");
        this.cliente = cliente;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setIconImage(Estilo.icone());

        JPanel tela = new JPanel(new BorderLayout());
        tela.setBackground(Estilo.BRANCO);
        tela.add(montarTopo(), BorderLayout.NORTH);
        tela.add(montarVitrine(), BorderLayout.CENTER);

        // O carrinho, os "Meus pedidos" e o pagamento abrem numa gaveta por cima da vitrine (D43)
        painelCarrinho.setBackground(Estilo.BRANCO);
        gaveta = new PainelComGaveta(tela);
        botaoCarrinho.addActionListener(e -> abrirCarrinho());
        setContentPane(gaveta);

        escolherCategoria(null);
        carregarProdutos();
        carregarCarrinho();

        setSize(1280, 760);
        setMinimumSize(new Dimension(1000, 600));
        setLocationRelativeTo(null);
        setExtendedState(MAXIMIZED_BOTH);
    }

    // ---------- Montagem da tela ----------

    private JComponent montarTopo() {
        JPanel topo = new JPanel(new BorderLayout());
        topo.setBackground(Estilo.BRANCO);
        topo.add(Estilo.faixa("Bem-vindo(a) à Paper Art · compre aqui e retire na loja"), BorderLayout.NORTH);

        JPanel cabecalho = new JPanel(new BorderLayout(36, 0));
        cabecalho.setBackground(Estilo.BRANCO);
        cabecalho.setBorder(BorderFactory.createEmptyBorder(8, 40, 4, 40));
        cabecalho.add(Estilo.logo(58), BorderLayout.WEST);

        JPanel busca = new JPanel(new BorderLayout());
        busca.setOpaque(false);
        busca.setBorder(BorderFactory.createEmptyBorder(12, 0, 12, 0));
        busca.add(campoBusca, BorderLayout.CENTER);
        cabecalho.add(busca, BorderLayout.CENTER);
        campoBusca.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { mostrarProdutos(); }
            @Override public void removeUpdate(DocumentEvent e) { mostrarProdutos(); }
            @Override public void changedUpdate(DocumentEvent e) { mostrarProdutos(); }
        });

        JLabel ola = new JLabel("Olá, " + primeiroNome(cliente.getNome()));
        ola.setFont(Estilo.fonte(Font.BOLD, 15));
        JButton meusPedidos = Estilo.botaoContorno("Meus pedidos");
        meusPedidos.addActionListener(e -> mostrarMeusPedidos());
        JButton sair = Estilo.botaoContorno("Sair");
        sair.addActionListener(e -> {
            dispose();
            new TelaLogin().setVisible(true);
        });
        JPanel direita = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 12));
        direita.setOpaque(false);
        direita.add(ola);
        direita.add(meusPedidos);
        direita.add(sair);
        direita.add(botaoCarrinho);
        cabecalho.add(direita, BorderLayout.EAST);
        topo.add(cabecalho, BorderLayout.CENTER);

        // O menu de categorias, como o da loja virtual
        JPanel menu = new JPanel(new FlowLayout(FlowLayout.CENTER, 30, 6));
        menu.setBackground(Estilo.BRANCO);
        menu.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Estilo.ROSA_FORTE));
        adicionarAoMenu(menu, "Todas", null);
        for (Categoria categoria : Categoria.values()) {
            adicionarAoMenu(menu, PainelProdutos.nomeDa(categoria), categoria);
        }
        topo.add(menu, BorderLayout.SOUTH);
        return topo;
    }

    private void adicionarAoMenu(JPanel menu, String nome, Categoria categoria) {
        JButton botao = new JButton(nome.toUpperCase());
        botao.setFont(Estilo.fonte(Font.BOLD, 14));
        botao.setForeground(Estilo.ROSA_FORTE);
        botao.setContentAreaFilled(false);
        botao.setFocusPainted(false);
        botao.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        botao.addActionListener(e -> escolherCategoria(categoria));
        menuCategorias.put(nome.toUpperCase(), botao);
        menu.add(botao);
    }

    private JComponent montarVitrine() {
        Vitrine vitrine = new Vitrine();
        vitrine.setLayout(new BoxLayout(vitrine, BoxLayout.Y_AXIS));
        vitrine.setBackground(Estilo.BRANCO);

        PainelBanner banner = new PainelBanner();
        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        vitrine.add(banner);

        tituloVitrine.setFont(Estilo.fonte(Font.BOLD, 26));
        tituloVitrine.setForeground(Estilo.ROSA_FORTE);
        tituloVitrine.setBorder(BorderFactory.createEmptyBorder(22, 0, 14, 0));
        JPanel linhaTitulo = new JPanel(new BorderLayout());
        linhaTitulo.setOpaque(false);
        linhaTitulo.add(tituloVitrine, BorderLayout.CENTER);
        linhaTitulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        linhaTitulo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        vitrine.add(linhaTitulo);

        cartoes.setOpaque(false);
        cartoes.setBorder(BorderFactory.createEmptyBorder(0, 30, 30, 30));
        cartoes.setAlignmentX(Component.LEFT_ALIGNMENT);
        vitrine.add(cartoes);

        // Quantos cards cabem por linha depende da largura da janela
        vitrine.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                grade.setColumns(Math.max(2, (vitrine.getWidth() - 60) / LARGURA_CARTAO));
                banner.revalidate();
                cartoes.revalidate();
            }
        });

        // D42: a barra fina rosa, que engrossa com o mouse em cima (BarraFina).
        // ALWAYS: ela existe sempre, com a mesma largura, então a largura da vitrine nunca
        // muda e as abas não tremem (com AS_NEEDED, a barra aparecia e sumia sem parar)
        JScrollPane rolagem = new JScrollPane(vitrine,
                JScrollPane.VERTICAL_SCROLLBAR_ALWAYS, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        rolagem.getVerticalScrollBar().setUI(new BarraFina());
        rolagem.setBackground(Estilo.BRANCO);
        rolagem.setBorder(BorderFactory.createEmptyBorder());
        rolagem.getVerticalScrollBar().setUnitIncrement(24);
        rolagem.getViewport().setBackground(Estilo.BRANCO);
        return rolagem;
    }

    // ---------- Vitrine ----------

    private void carregarProdutos() {
        try {
            produtos = produtoDAO.listar();
        } catch (BancoDeDadosException e) {
            Estilo.erro(this, e.getMessage());
        }
        mostrarProdutos();
    }

    private void escolherCategoria(Categoria categoria) {
        categoriaEscolhida = categoria;
        String escolhida = (categoria == null) ? "TODAS" : PainelProdutos.nomeDa(categoria).toUpperCase();
        menuCategorias.forEach((nome, botao) -> botao.setBorder(nome.equals(escolhida)
                ? BorderFactory.createMatteBorder(0, 0, 3, 0, Estilo.ROSA)
                : BorderFactory.createEmptyBorder(0, 0, 3, 0)));
        tituloVitrine.setText(categoria == null ? "PRODUTOS" : escolhida);
        mostrarProdutos();
    }

    /** Monta os cards dos produtos da categoria escolhida que batem com a busca. */
    private void mostrarProdutos() {
        String busca = campoBusca.getText().trim().toLowerCase();
        cartoes.removeAll();
        for (Produto produto : produtos) {
            boolean daCategoria = categoriaEscolhida == null || produto.getCategoria() == categoriaEscolhida;
            boolean daBusca = busca.isEmpty() || produto.getNome().toLowerCase().contains(busca);
            if (daCategoria && daBusca) {
                cartoes.add(new CartaoProduto(produto, this::comprar));
            }
        }
        if (cartoes.getComponentCount() == 0) {
            JLabel nada = new JLabel("Nenhum produto encontrado.", SwingConstants.CENTER);
            nada.setForeground(Estilo.CINZA_TEXTO);
            cartoes.add(nada);
        }
        cartoes.revalidate();
        cartoes.repaint();
    }

    // ---------- Carrinho (o pedido ABERTO) ----------

    /** RN03: busca o pedido aberto do cliente. Se ele separou algo outro dia, está aqui. */
    private void carregarCarrinho() {
        try {
            carrinho = pedidoDAO.buscarAbertoDoCliente(cliente.getId());
        } catch (BancoDeDadosException e) {
            Estilo.erro(this, e.getMessage());
        }
        mostrarCarrinho();
    }

    /** O botão Comprar de um card: põe 1 unidade no carrinho. */
    void comprar(Produto produto) {
        try {
            if (carrinho == null) {
                Pedido novo = new Pedido(cliente); // o primeiro item abre o carrinho
                novo.adicionarItem(produto, 1);
                pedidoDAO.inserir(novo);
                carrinho = novo;
            } else {
                carrinho.adicionarItem(produto, 1); // RN04: confere o estoque
                pedidoDAO.alterar(carrinho);
            }
        } catch (EstoqueInsuficienteException e) {
            Estilo.aviso(this, e.getMessage()); // A8: a exceção personalizada na tela
        } catch (BancoDeDadosException e) {
            Estilo.erro(this, e.getMessage());
            carregarCarrinho();
        }
        mostrarCarrinho();
    }

    /** Os botões − e + de um item. */
    void mudarQuantidade(ItemPedido item, int diferenca) {
        int nova = item.getQuantidade() + diferenca;
        if (nova <= 0) {
            remover(item);
            return;
        }
        try {
            carrinho.alterarQuantidade(item.getProduto(), nova);
            pedidoDAO.alterar(carrinho);
        } catch (EstoqueInsuficienteException e) {
            Estilo.aviso(this, e.getMessage());
        } catch (BancoDeDadosException e) {
            Estilo.erro(this, e.getMessage());
            carregarCarrinho();
        }
        mostrarCarrinho();
    }

    void remover(ItemPedido item) {
        try {
            carrinho.removerItem(item.getProduto());
            pedidoDAO.alterar(carrinho);
        } catch (BancoDeDadosException e) {
            Estilo.erro(this, e.getMessage());
            carregarCarrinho();
        }
        mostrarCarrinho();
    }

    /** Esvaziar = excluir o pedido aberto (RN16 deixa: ele ainda não foi pago). */
    void esvaziar() {
        if (carrinho == null || !Estilo.confirmar(this, "Tirar todos os produtos do carrinho?")) {
            return;
        }
        try {
            pedidoDAO.excluir(carrinho.getId());
            carrinho = null;
        } catch (BancoDeDadosException e) {
            Estilo.erro(this, e.getMessage());
        }
        mostrarCarrinho();
    }

    /** Abre o pagamento na gaveta larga (D43), no lugar do carrinho. */
    void finalizar() {
        if (carrinho == null || carrinho.getItens().isEmpty()) {
            Estilo.aviso(this, "O carrinho está vazio!");
            return;
        }
        int numero = carrinho.getId();
        PainelPagamento pagamento = new PainelPagamento(carrinho, pedidoDAO,
                this::abrirCarrinho, deuCerto -> depoisDoPagamento(numero, deuCerto));
        gaveta.abrir("PAGAMENTO", pagamento, LARGURA_PAGAMENTO);
    }

    /** Depois de confirmar: recarrega tudo do banco (deu certo ou não) e mostra o resultado. */
    private void depoisDoPagamento(int numero, boolean deuCerto) {
        carregarProdutos(); // o estoque mudou
        carregarCarrinho();
        if (deuCerto) {
            gaveta.abrir("COMPRA FINALIZADA", compraFinalizada(numero), LARGURA_GAVETA);
        } else {
            abrirCarrinho(); // não gravou nada: volta pro carrinho, como ele está no banco
        }
    }

    /** O "obrigada" no lugar da janelinha de aviso: o número do pedido e o que fazer agora. */
    private JComponent compraFinalizada(int numero) {
        JPanel painel = new JPanel(new GridLayout(0, 1, 0, 10));
        painel.setBackground(Estilo.BRANCO);
        painel.setBorder(BorderFactory.createEmptyBorder(40, 30, 30, 30));
        JLabel obrigada = new JLabel("Obrigada!", SwingConstants.CENTER);
        obrigada.setFont(Estilo.fonte(Font.BOLD, 30));
        obrigada.setForeground(Estilo.ROSA_FORTE);
        JLabel pedido = new JLabel("O seu pedido é o nº " + numero + ".", SwingConstants.CENTER);
        pedido.setFont(Estilo.fonte(Font.BOLD, 17));
        JLabel retirar = new JLabel("É só retirar na loja.", SwingConstants.CENTER);
        retirar.setFont(Estilo.fonte(Font.PLAIN, 15));
        retirar.setForeground(Estilo.CINZA_TEXTO);
        JButton continuar = Estilo.botaoPrincipal("Continuar comprando");
        continuar.addActionListener(e -> gaveta.fechar());
        JButton verPedidos = Estilo.botaoContorno("Ver meus pedidos");
        verPedidos.addActionListener(e -> mostrarMeusPedidos());
        painel.add(obrigada);
        painel.add(pedido);
        painel.add(retirar);
        painel.add(new JLabel());
        painel.add(continuar);
        painel.add(verPedidos);

        JPanel topo = new JPanel(new BorderLayout()); // tudo em cima, sem esticar até o fim da gaveta
        topo.setBackground(Estilo.BRANCO);
        topo.add(painel, BorderLayout.NORTH);
        return topo;
    }

    /** Abre (ou volta pra) a gaveta do carrinho. */
    private void abrirCarrinho() {
        gaveta.abrir("MEU CARRINHO", painelCarrinho, LARGURA_GAVETA);
    }

    /** Monta o conteúdo da gaveta do carrinho e atualiza a bolinha do ícone do cabeçalho. */
    private void mostrarCarrinho() {
        painelCarrinho.removeAll();
        int unidades = (carrinho == null) ? 0
                : carrinho.getItens().stream().mapToInt(ItemPedido::getQuantidade).sum();
        botaoCarrinho.setQuantidade(unidades);

        if (carrinho == null || carrinho.getItens().isEmpty()) {
            JLabel vazio = new JLabel("O carrinho está vazio!", SwingConstants.CENTER);
            vazio.setFont(Estilo.fonte(Font.BOLD, 15));
            painelCarrinho.add(vazio, BorderLayout.CENTER);
        } else {
            JPanel itens = new JPanel();
            itens.setLayout(new BoxLayout(itens, BoxLayout.Y_AXIS));
            itens.setBackground(Estilo.BRANCO);
            for (ItemPedido item : carrinho.getItens()) {
                itens.add(linhaDoItem(item));
            }
            JPanel topoDaLista = new JPanel(new BorderLayout());
            topoDaLista.setBackground(Estilo.BRANCO);
            topoDaLista.add(itens, BorderLayout.NORTH);
            JScrollPane rolagem = new JScrollPane(topoDaLista);
            rolagem.setBorder(BorderFactory.createEmptyBorder());
            rolagem.getVerticalScrollBar().setUnitIncrement(16);
            painelCarrinho.add(rolagem, BorderLayout.CENTER);
            painelCarrinho.add(rodapeDoCarrinho(), BorderLayout.SOUTH);
        }
        painelCarrinho.revalidate();
        painelCarrinho.repaint();
    }

    private JComponent linhaDoItem(ItemPedido item) {
        JPanel linha = new JPanel(new BorderLayout(12, 0));
        linha.setBackground(Estilo.BRANCO);
        linha.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Estilo.ROSA_SUAVE),
                BorderFactory.createEmptyBorder(12, 18, 12, 14)));
        JLabel desenho = new JLabel(new IconeCategoria(item.getProduto().getCategoria(), 48));
        desenho.setVerticalAlignment(SwingConstants.TOP);
        linha.add(desenho, BorderLayout.WEST);
        JPanel dados = new JPanel(new BorderLayout(0, 6));
        dados.setOpaque(false);
        linha.add(dados, BorderLayout.CENTER);

        JLabel nome = new JLabel("<html>" + item.getProduto().getNome() + "</html>");
        nome.setFont(Estilo.fonte(Font.BOLD, 13));
        nome.setForeground(Estilo.ROSA_FORTE);
        JLabel unitario = new JLabel(Formato.moeda(item.getPrecoUnitario()) + " cada");
        unitario.setFont(Estilo.fonte(Font.PLAIN, 12));
        unitario.setForeground(Estilo.CINZA_TEXTO);
        JPanel textos = new JPanel(new GridLayout(2, 1));
        textos.setOpaque(false);
        textos.add(nome);
        textos.add(unitario);
        dados.add(textos, BorderLayout.CENTER);

        JButton menos = botaoPequeno("−");
        menos.addActionListener(e -> mudarQuantidade(item, -1));
        JLabel quantidade = new JLabel(String.valueOf(item.getQuantidade()), SwingConstants.CENTER);
        quantidade.setFont(Estilo.fonte(Font.BOLD, 14));
        quantidade.setPreferredSize(new Dimension(30, 28));
        JButton mais = botaoPequeno("+");
        mais.addActionListener(e -> mudarQuantidade(item, +1));
        JPanel controles = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        controles.setOpaque(false);
        controles.add(menos);
        controles.add(quantidade);
        controles.add(mais);

        JLabel subtotal = new JLabel(Formato.moeda(item.calcularTotal()));
        subtotal.setFont(Estilo.fonte(Font.BOLD, 14));
        JButton tirar = botaoPequeno("×");
        tirar.setToolTipText("Tirar do carrinho");
        tirar.addActionListener(e -> remover(item));
        JPanel direita = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        direita.setOpaque(false);
        direita.add(subtotal);
        direita.add(tirar);

        JPanel baixo = new JPanel(new BorderLayout());
        baixo.setOpaque(false);
        baixo.add(controles, BorderLayout.WEST);
        baixo.add(direita, BorderLayout.EAST);
        dados.add(baixo, BorderLayout.SOUTH);
        linha.setMaximumSize(new Dimension(Integer.MAX_VALUE, linha.getPreferredSize().height));
        return linha;
    }

    private JComponent rodapeDoCarrinho() {
        JPanel rodape = new JPanel(new GridLayout(0, 1, 0, 10));
        rodape.setBackground(Estilo.BRANCO);
        rodape.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Estilo.ROSA_SUAVE),
                BorderFactory.createEmptyBorder(14, 22, 20, 22)));

        BigDecimal total = carrinho.calcularTotal();
        JLabel linhaTotal = new JLabel("Total: " + Formato.moeda(total));
        linhaTotal.setFont(Estilo.fonte(Font.BOLD, 20));
        rodape.add(linhaTotal);

        JButton finalizar = Estilo.botaoPrincipal("Finalizar compra");
        finalizar.addActionListener(e -> finalizar());
        rodape.add(finalizar);
        JButton esvaziar = Estilo.botaoContorno("Esvaziar carrinho");
        esvaziar.addActionListener(e -> esvaziar());
        rodape.add(esvaziar);
        return rodape;
    }

    private static JButton botaoPequeno(String texto) {
        JButton botao = Estilo.botaoContorno(texto);
        botao.setBorder(BorderFactory.createEmptyBorder()); // o texto ("−", "+", "×") ocupa o botão todo
        botao.setPreferredSize(new Dimension(36, 28));
        botao.setFont(Estilo.fonte(Font.BOLD, 14));
        return botao;
    }

    // ---------- Meus pedidos ----------

    /**
     * Os pedidos do cliente, na gaveta (D43), com o JOIN do PedidoDAO (E4). Se ele tem um
     * carrinho, embaixo aparece "Seguir para pagamento", que abre o carrinho.
     */
    private void mostrarMeusPedidos() {
        List<PedidoResumo> pedidos;
        try {
            pedidos = pedidoDAO.listarResumoDoCliente(cliente.getId());
        } catch (BancoDeDadosException e) {
            Estilo.erro(this, e.getMessage());
            return;
        }
        JPanel lista = new JPanel();
        lista.setLayout(new BoxLayout(lista, BoxLayout.Y_AXIS));
        lista.setBackground(Estilo.BRANCO);
        for (PedidoResumo pedido : pedidos) {
            lista.add(linhaDoPedido(pedido));
        }
        JPanel conteudo = new JPanel(new BorderLayout());
        conteudo.setBackground(Estilo.BRANCO);
        if (pedidos.isEmpty()) {
            JLabel nenhum = new JLabel("Você ainda não fez nenhum pedido.", SwingConstants.CENTER);
            nenhum.setFont(Estilo.fonte(Font.BOLD, 15));
            conteudo.add(nenhum, BorderLayout.CENTER);
        } else {
            JPanel topoDaLista = new JPanel(new BorderLayout());
            topoDaLista.setBackground(Estilo.BRANCO);
            topoDaLista.add(lista, BorderLayout.NORTH);
            JScrollPane rolagem = new JScrollPane(topoDaLista);
            rolagem.setBorder(BorderFactory.createEmptyBorder());
            rolagem.getVerticalScrollBar().setUnitIncrement(16);
            conteudo.add(rolagem, BorderLayout.CENTER);
        }
        if (carrinho != null && !carrinho.getItens().isEmpty()) {
            JButton seguir = Estilo.botaoPrincipal("Seguir para pagamento");
            seguir.addActionListener(e -> abrirCarrinho());
            JPanel rodape = new JPanel(new BorderLayout());
            rodape.setBackground(Estilo.BRANCO);
            rodape.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(1, 0, 0, 0, Estilo.ROSA_SUAVE),
                    BorderFactory.createEmptyBorder(14, 22, 20, 22)));
            rodape.add(seguir, BorderLayout.CENTER);
            conteudo.add(rodape, BorderLayout.SOUTH);
        }
        gaveta.abrir("MEUS PEDIDOS", conteudo, LARGURA_GAVETA);
    }

    /** Uma linha da lista: o número, a data e a situação à esquerda; o total à direita. */
    private JComponent linhaDoPedido(PedidoResumo pedido) {
        JPanel linha = new JPanel(new BorderLayout(12, 0));
        linha.setBackground(Estilo.BRANCO);
        linha.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Estilo.ROSA_SUAVE),
                BorderFactory.createEmptyBorder(12, 22, 12, 22)));
        JLabel numero = new JLabel("Pedido nº " + pedido.id());
        numero.setFont(Estilo.fonte(Font.BOLD, 14));
        numero.setForeground(Estilo.ROSA_FORTE);
        JLabel quando = new JLabel(Formato.dataHora(pedido.data()) + "  ·  " + nomeDoStatus(pedido.status()));
        quando.setFont(Estilo.fonte(Font.PLAIN, 12));
        quando.setForeground(pedido.status() == StatusPedido.ABERTO ? Estilo.AZUL : Estilo.CINZA_TEXTO);
        JPanel textos = new JPanel(new GridLayout(2, 1, 0, 2));
        textos.setOpaque(false);
        textos.add(numero);
        textos.add(quando);
        linha.add(textos, BorderLayout.CENTER);
        JLabel total = new JLabel(Formato.moeda(pedido.total()));
        total.setFont(Estilo.fonte(Font.BOLD, 15));
        linha.add(total, BorderLayout.EAST);
        linha.setMaximumSize(new Dimension(Integer.MAX_VALUE, linha.getPreferredSize().height));
        return linha;
    }

    static String nomeDoStatus(StatusPedido status) {
        return switch (status) {
            case ABERTO -> "Aberto (carrinho)";
            case PAGO -> "Pago";
            case ENTREGUE -> "Entregue";
            case CANCELADO -> "Cancelado";
        };
    }

    private static String primeiroNome(String nome) {
        return nome.trim().split("\\s+")[0];
    }

    /** A vitrine acompanha a largura da janela (só rola na vertical). */
    private static class Vitrine extends JPanel implements Scrollable {
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle area, int orientacao, int direcao) { return 24; }
        @Override public int getScrollableBlockIncrement(Rectangle area, int orientacao, int direcao) { return area.height; }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }
}
