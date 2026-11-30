package br.com.papperart.view;

import br.com.papperart.dao.PedidoDAO;
import br.com.papperart.exception.BancoDeDadosException;
import br.com.papperart.exception.EstoqueInsuficienteException;
import br.com.papperart.exception.PagamentoInvalidoException;
import br.com.papperart.model.Pagamento;
import br.com.papperart.model.PagamentoCartao;
import br.com.papperart.model.PagamentoDinheiro;
import br.com.papperart.model.PagamentoPix;
import br.com.papperart.model.Pedido;
import br.com.papperart.model.TipoCartao;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;

/**
 * O pagamento do carrinho. Aceita mais de um pagamento (ex: parte no Pix, parte no cartão),
 * e cada um pode ser incluído, alterado ou removido (E3).
 * <p>
 * Ao confirmar: o {@code pedido.finalizar()} confere as regras (RN07) e o
 * {@code PedidoDAO.salvarFinalizacao()} grava tudo numa transação (E5).
 */
public class DialogoPagamento extends JDialog {

    private static final String PIX = "Pix";
    private static final String CREDITO = "Cartão de crédito";
    private static final String DEBITO = "Cartão de débito";
    private static final String DINHEIRO = "Dinheiro";

    private final Pedido pedido;
    private final PedidoDAO dao;

    private final JComboBox<String> campoForma = Estilo.combo(new String[] {PIX, CREDITO, DEBITO, DINHEIRO});
    private final JTextField campoValor = Estilo.campo();
    private final JComboBox<Integer> campoParcelas = Estilo.combo(new Integer[] {1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12});
    private final JTextField campoRecebido = Estilo.campo();
    private final DefaultListModel<Pagamento> pagamentos = new DefaultListModel<>();
    private final JList<Pagamento> listaPagamentos = new JList<>(pagamentos);
    private final JLabel resumo = new JLabel();
    private final JButton botaoIncluir = Estilo.botaoPrincipal("Incluir pagamento");

    private Pagamento emEdicao; // o pagamento selecionado na lista, pra alterar
    private boolean finalizado;

    public DialogoPagamento(JFrame dono, Pedido pedido, PedidoDAO dao) {
        super(dono, "Paper Art · Pagamento", true); // modal: a loja espera o pagamento terminar
        this.pedido = pedido;
        this.dao = dao;
        getContentPane().setBackground(Estilo.BRANCO);
        setLayout(new BorderLayout(24, 16));
        getRootPane().setBorder(BorderFactory.createEmptyBorder(16, 28, 20, 28));

        add(montarTopo(), BorderLayout.NORTH);
        add(montarFormulario(), BorderLayout.WEST);
        add(montarLista(), BorderLayout.CENTER);
        add(montarRodape(), BorderLayout.SOUTH);

        campoForma.addActionListener(e -> ajustarCampos());
        atualizar();
        limparFormulario();

        setSize(820, 540);
        setLocationRelativeTo(dono);
    }

    /** Se a compra foi finalizada (e gravada) quando a janela fechou. */
    public boolean isFinalizado() {
        return finalizado;
    }

    // ---------- Montagem ----------

    private JComponent montarTopo() {
        JPanel topo = new JPanel(new BorderLayout(0, 10));
        topo.setOpaque(false);
        topo.add(Estilo.titulo("Pagamento"), BorderLayout.NORTH);
        resumo.setFont(Estilo.fonte(Font.BOLD, 15));
        resumo.setHorizontalAlignment(JLabel.CENTER);
        resumo.setOpaque(true);
        resumo.setBackground(Estilo.ROSA_SUAVE);
        resumo.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        topo.add(resumo, BorderLayout.CENTER);
        return topo;
    }

    private JComponent montarFormulario() {
        JPanel formulario = new JPanel(new GridLayout(0, 1, 0, 10));
        formulario.setOpaque(false);
        formulario.setPreferredSize(new Dimension(300, 0));
        formulario.add(Estilo.campoComRotulo("Forma de pagamento", campoForma));
        formulario.add(Estilo.campoComRotulo("Valor (R$)", campoValor));
        formulario.add(Estilo.campoComRotulo("Parcelas (só no crédito)", campoParcelas));
        formulario.add(Estilo.campoComRotulo("Troco pra quanto? (só no dinheiro)", campoRecebido));
        botaoIncluir.addActionListener(e -> incluir());
        botaoIncluir.setPreferredSize(new Dimension(0, 42));
        JPanel celula = new JPanel(new BorderLayout()); // o botão na altura normal, embaixo da célula
        celula.setOpaque(false);
        celula.add(botaoIncluir, BorderLayout.SOUTH);
        formulario.add(celula);
        return formulario;
    }

    private JComponent montarLista() {
        JPanel painel = new JPanel(new BorderLayout(0, 8));
        painel.setOpaque(false);
        JLabel titulo = Estilo.rotulo("Pagamentos deste pedido (clique num pra alterar)");
        painel.add(titulo, BorderLayout.NORTH);

        listaPagamentos.setFont(Estilo.fonte(Font.PLAIN, 14));
        listaPagamentos.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        listaPagamentos.setSelectionBackground(Estilo.ROSA_SUAVE);
        listaPagamentos.setSelectionForeground(Estilo.PRETO);
        listaPagamentos.setFixedCellHeight(34);
        listaPagamentos.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice,
                                                          boolean selecionado, boolean foco) {
                super.getListCellRendererComponent(lista, valor, indice, selecionado, false);
                if (valor instanceof Pagamento pagamento) {
                    setText(descrever(pagamento) + "  ·  " + Formato.moeda(pagamento.getValor()));
                }
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                return this;
            }
        });
        listaPagamentos.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && listaPagamentos.getSelectedValue() != null) {
                editar(listaPagamentos.getSelectedValue());
            }
        });
        painel.add(Estilo.rolagem(listaPagamentos), BorderLayout.CENTER);

        JButton remover = Estilo.botaoRosa("Remover pagamento");
        remover.addActionListener(e -> remover());
        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        botoes.setOpaque(false);
        botoes.add(remover);
        painel.add(botoes, BorderLayout.SOUTH);
        return painel;
    }

    private JComponent montarRodape() {
        JButton voltar = Estilo.botaoContorno("Voltar pro carrinho");
        voltar.addActionListener(e -> dispose());
        JButton confirmar = Estilo.botaoPrincipal("Confirmar compra");
        confirmar.addActionListener(e -> confirmar());
        JPanel rodape = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        rodape.setOpaque(false);
        rodape.add(voltar);
        rodape.add(confirmar);
        return rodape;
    }

    // ---------- Ações ----------

    /** Inclui um pagamento novo, ou troca o selecionado pelo que está no formulário. */
    private void incluir() {
        try {
            Pagamento novo = montarPagamento();
            novo.validar(); // a regra de cada tipo (polimorfismo): débito à vista, dinheiro cobre o valor...
            if (emEdicao != null) {
                pedido.removerPagamento(emEdicao); // "alterar" = tira o antigo e põe o novo
            }
            pedido.adicionarPagamento(novo);
            dao.alterar(pedido); // D27: o pedido aberto é salvo a cada mudança
            atualizar();
            limparFormulario();
        } catch (IllegalArgumentException | IllegalStateException | PagamentoInvalidoException e) {
            Estilo.aviso(this, e.getMessage());
        } catch (BancoDeDadosException e) {
            Estilo.erro(this, e.getMessage());
        }
    }

    private void remover() {
        Pagamento selecionado = listaPagamentos.getSelectedValue();
        if (selecionado == null) {
            Estilo.aviso(this, "Selecione um pagamento na lista.");
            return;
        }
        try {
            pedido.removerPagamento(selecionado);
            dao.alterar(pedido);
            atualizar();
            limparFormulario();
        } catch (BancoDeDadosException e) {
            Estilo.erro(this, e.getMessage());
        }
    }

    /** Fecha a compra: as regras ficam no model, a gravação (transação) no DAO. */
    private void confirmar() {
        try {
            pedido.finalizar(); // RN07: tem item? cada pagamento vale? a soma fecha? tem estoque?
        } catch (PagamentoInvalidoException | EstoqueInsuficienteException | IllegalStateException e) {
            Estilo.aviso(this, e.getMessage()); // A8: a exceção da regra aparece na tela
            return;
        }
        try {
            dao.salvarFinalizacao(pedido); // E5: pedido PAGO + estoque baixado, tudo ou nada
            finalizado = true;
        } catch (EstoqueInsuficienteException e) {
            Estilo.aviso(this, e.getMessage()); // outra compra levou as últimas unidades: nada foi gravado
        } catch (BancoDeDadosException e) {
            Estilo.erro(this, e.getMessage());
        }
        dispose(); // a loja recarrega o carrinho do banco, dando certo ou não
    }

    // ---------- Auxiliares ----------

    /** Cria o pagamento do tipo escolhido. O construtor de cada classe valida o valor. */
    private Pagamento montarPagamento() {
        BigDecimal valor = Formato.lerDinheiro(campoValor.getText(), "o valor");
        BigDecimal disponivel = pedido.calcularFaltaPagar()
                .add(emEdicao == null ? BigDecimal.ZERO : emEdicao.getValor());
        if (valor.compareTo(disponivel) > 0) {
            throw new IllegalArgumentException("O valor passa do que falta pagar (" + Formato.moeda(disponivel) + ").");
        }
        String forma = (String) campoForma.getSelectedItem();
        return switch (forma) {
            case CREDITO -> new PagamentoCartao(valor, TipoCartao.CREDITO, (Integer) campoParcelas.getSelectedItem());
            case DEBITO -> new PagamentoCartao(valor, TipoCartao.DEBITO, 1);
            case DINHEIRO -> new PagamentoDinheiro(valor, campoRecebido.getText().isBlank()
                    ? valor : Formato.lerDinheiro(campoRecebido.getText(), "o troco pra quanto"));
            default -> new PagamentoPix(valor);
        };
    }

    /** Coloca o pagamento selecionado no formulário, pra alterar. */
    private void editar(Pagamento pagamento) {
        emEdicao = pagamento;
        campoValor.setText(Formato.numero(pagamento.getValor()));
        campoRecebido.setText("");
        campoParcelas.setSelectedItem(1);
        if (pagamento instanceof PagamentoCartao cartao) {
            campoForma.setSelectedItem(cartao.getTipo() == TipoCartao.CREDITO ? CREDITO : DEBITO);
            campoParcelas.setSelectedItem(cartao.getParcelas());
        } else if (pagamento instanceof PagamentoDinheiro dinheiro) {
            campoForma.setSelectedItem(DINHEIRO);
            campoRecebido.setText(Formato.numero(dinheiro.getValorRecebido()));
        } else {
            campoForma.setSelectedItem(PIX);
        }
        botaoIncluir.setText("Alterar pagamento");
    }

    private void limparFormulario() {
        emEdicao = null;
        listaPagamentos.clearSelection();
        campoForma.setSelectedItem(PIX);
        campoValor.setText(Formato.numero(pedido.calcularFaltaPagar())); // já sugere o que falta
        campoRecebido.setText("");
        campoParcelas.setSelectedItem(1);
        botaoIncluir.setText("Incluir pagamento");
        ajustarCampos();
    }

    /** Parcelas só no crédito; troco só no dinheiro. */
    private void ajustarCampos() {
        String forma = (String) campoForma.getSelectedItem();
        campoParcelas.setEnabled(CREDITO.equals(forma));
        campoRecebido.setEnabled(DINHEIRO.equals(forma));
        if (!CREDITO.equals(forma)) {
            campoParcelas.setSelectedItem(1);
        }
    }

    private void atualizar() {
        pagamentos.clear();
        pedido.getPagamentos().forEach(pagamentos::addElement);
        resumo.setText("Total: " + Formato.moeda(pedido.calcularTotal())
                + "     ·     Pago: " + Formato.moeda(pedido.calcularTotalPago())
                + "     ·     Falta: " + Formato.moeda(pedido.calcularFaltaPagar()));
        resumo.setForeground(pedido.calcularFaltaPagar().signum() == 0 ? Estilo.AZUL : Estilo.ROSA_FORTE);
    }

    /** O texto de cada pagamento na lista. */
    static String descrever(Pagamento pagamento) {
        if (pagamento instanceof PagamentoDinheiro dinheiro) {
            BigDecimal troco = dinheiro.calcularTroco();
            return troco.signum() == 0 ? "Dinheiro" : "Dinheiro (troco de " + Formato.moeda(troco) + ")";
        }
        return pagamento.getDescricao(); // Pix, Cartão de crédito em 3x...
    }
}
