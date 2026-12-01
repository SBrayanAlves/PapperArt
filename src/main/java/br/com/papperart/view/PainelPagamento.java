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

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.math.BigDecimal;
import java.util.function.Consumer;

/**
 * O pagamento do carrinho, na gaveta larga da loja (D43). Aceita mais de um pagamento
 * (ex: parte no Pix, parte no cartão), e cada um pode ser incluído, alterado ou removido (E3).
 * <p>
 * <b>No dinheiro, o valor é quanto o cliente entrega</b>, e o troco é calculado sozinho:
 * a compra é de R$ 100 e ele dá uma nota de R$ 200 → paga R$ 100, troco de R$ 100.
 * <p>
 * Ao confirmar: o {@code pedido.finalizar()} confere as regras (RN07) e o
 * {@code PedidoDAO.salvarFinalizacao()} grava tudo numa transação (E5).
 */
public class PainelPagamento extends JPanel {

    private static final String PIX = "Pix";
    private static final String CREDITO = "Cartão de crédito";
    private static final String DEBITO = "Cartão de débito";
    private static final String DINHEIRO = "Dinheiro";

    private final Pedido pedido;
    private final PedidoDAO dao;
    private final Runnable aoVoltar;            // "Voltar pro carrinho"
    private final Consumer<Boolean> aoTerminar; // depois de confirmar: true = a compra foi gravada

    private final JComboBox<String> campoForma = Estilo.combo(new String[] {PIX, CREDITO, DEBITO, DINHEIRO});
    private final JLabel rotuloValor = Estilo.rotulo("Valor (R$)");
    private final JTextField campoValor = Estilo.campo();
    private final JComboBox<Integer> campoParcelas = Estilo.combo(new Integer[] {1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12});
    private final JLabel infoTroco = new JLabel(" ");
    private final DefaultListModel<Pagamento> pagamentos = new DefaultListModel<>();
    private final JList<Pagamento> listaPagamentos = new JList<>(pagamentos);
    private final JLabel resumo = new JLabel();
    private final JButton botaoIncluir = Estilo.botaoPrincipal("Incluir pagamento");
    private final JButton botaoCancelar = Estilo.botaoContorno("Cancelar alteração");

    private Pagamento emEdicao; // o pagamento selecionado na lista, pra alterar
    private boolean finalizado;

    public PainelPagamento(Pedido pedido, PedidoDAO dao, Runnable aoVoltar, Consumer<Boolean> aoTerminar) {
        super(new BorderLayout(24, 16));
        this.pedido = pedido;
        this.dao = dao;
        this.aoVoltar = aoVoltar;
        this.aoTerminar = aoTerminar;
        setBackground(Estilo.BRANCO);
        setBorder(BorderFactory.createEmptyBorder(16, 24, 20, 24));

        add(montarResumo(), BorderLayout.NORTH);
        add(montarFormulario(), BorderLayout.WEST);
        add(montarLista(), BorderLayout.CENTER);
        add(montarRodape(), BorderLayout.SOUTH);

        campoForma.addActionListener(e -> ajustarCampos());
        Mascara.dinheiro(campoValor);
        campoValor.getDocument().addDocumentListener(new DocumentListener() { // o troco muda enquanto digita
            @Override public void insertUpdate(DocumentEvent e) { mostrarTroco(); }
            @Override public void removeUpdate(DocumentEvent e) { mostrarTroco(); }
            @Override public void changedUpdate(DocumentEvent e) { mostrarTroco(); }
        });

        // O Esc cancela a alteração. Sem alteração em andamento, ele fica pra gaveta (que fecha)
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("ESCAPE"), "cancelarAlteracao");
        getActionMap().put("cancelarAlteracao", new AbstractAction() {
            @Override
            public boolean isEnabled() {
                return emEdicao != null;
            }

            @Override
            public void actionPerformed(ActionEvent e) {
                limparFormulario();
            }
        });

        atualizar();
        limparFormulario();
    }

    /** Se a compra foi finalizada (e gravada). */
    public boolean isFinalizado() {
        return finalizado;
    }

    // ---------- Montagem ----------

    private JComponent montarResumo() {
        resumo.setFont(Estilo.fonte(Font.BOLD, 15));
        resumo.setHorizontalAlignment(JLabel.CENTER);
        resumo.setOpaque(true);
        resumo.setBackground(Estilo.ROSA_SUAVE);
        resumo.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        return resumo;
    }

    private JComponent montarFormulario() {
        // Os campos em cima, na altura normal (a gaveta é alta), e o botão lá embaixo
        JPanel campos = new JPanel(new GridLayout(0, 1, 0, 12));
        campos.setOpaque(false);
        campos.add(Estilo.campoComRotulo("Forma de pagamento", campoForma));
        campos.add(Estilo.campoComRotulo(rotuloValor, campoValor));
        campos.add(Estilo.campoComRotulo("Parcelas (só no crédito)", campoParcelas));

        infoTroco.setFont(Estilo.fonte(Font.BOLD, 15));
        infoTroco.setForeground(Estilo.AZUL);
        infoTroco.setVerticalAlignment(JLabel.TOP);
        infoTroco.setBorder(BorderFactory.createEmptyBorder(4, 6, 0, 0));
        campos.add(infoTroco);

        botaoIncluir.addActionListener(e -> incluir());
        botaoIncluir.setPreferredSize(new Dimension(0, 42));
        JPanel formulario = new JPanel(new BorderLayout());
        formulario.setOpaque(false);
        formulario.setPreferredSize(new Dimension(300, 0));
        formulario.add(campos, BorderLayout.NORTH);
        formulario.add(botaoIncluir, BorderLayout.SOUTH);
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

        botaoCancelar.addActionListener(e -> limparFormulario());
        JButton remover = Estilo.botaoRosa("Remover pagamento");
        remover.addActionListener(e -> remover());
        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        botoes.setOpaque(false);
        botoes.add(botaoCancelar);
        botoes.add(remover);
        painel.add(botoes, BorderLayout.SOUTH);
        return painel;
    }

    private JComponent montarRodape() {
        JButton voltar = Estilo.botaoContorno("Voltar pro carrinho");
        voltar.addActionListener(e -> aoVoltar.run());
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
        aoTerminar.accept(finalizado); // a loja recarrega o carrinho do banco, dando certo ou não
    }

    // ---------- Auxiliares ----------

    /** Quanto ainda dá pra pagar: o que falta, mais o valor do pagamento que está sendo alterado. */
    private BigDecimal disponivel() {
        return pedido.calcularFaltaPagar().add(emEdicao == null ? BigDecimal.ZERO : emEdicao.getValor());
    }

    /** Cria o pagamento do tipo escolhido. O construtor de cada classe valida o valor. */
    private Pagamento montarPagamento() {
        BigDecimal valor = Formato.lerDinheiro(campoValor.getText(), "o valor");
        BigDecimal disponivel = disponivel();
        String forma = (String) campoForma.getSelectedItem();
        if (DINHEIRO.equals(forma)) {
            // O valor é o que o cliente entrega: ele paga só o que falta, e o resto é troco (RN09)
            if (disponivel.signum() == 0) {
                throw new IllegalArgumentException("Não falta nada pra pagar.");
            }
            return new PagamentoDinheiro(valor.min(disponivel), valor);
        }
        if (valor.compareTo(disponivel) > 0) {
            throw new IllegalArgumentException("O valor passa do que falta pagar (" + Formato.moeda(disponivel) + ").");
        }
        return switch (forma) {
            case CREDITO -> new PagamentoCartao(valor, TipoCartao.CREDITO, (Integer) campoParcelas.getSelectedItem());
            case DEBITO -> new PagamentoCartao(valor, TipoCartao.DEBITO, 1);
            default -> new PagamentoPix(valor);
        };
    }

    /** Coloca o pagamento selecionado no formulário, pra alterar. */
    private void editar(Pagamento pagamento) {
        emEdicao = pagamento;
        campoParcelas.setSelectedItem(1);
        if (pagamento instanceof PagamentoCartao cartao) {
            campoForma.setSelectedItem(cartao.getTipo() == TipoCartao.CREDITO ? CREDITO : DEBITO);
            campoParcelas.setSelectedItem(cartao.getParcelas());
            campoValor.setText(Formato.numero(pagamento.getValor()));
        } else if (pagamento instanceof PagamentoDinheiro dinheiro) {
            campoForma.setSelectedItem(DINHEIRO);
            campoValor.setText(Formato.numero(dinheiro.getValorRecebido())); // o que o cliente entregou
        } else {
            campoForma.setSelectedItem(PIX);
            campoValor.setText(Formato.numero(pagamento.getValor()));
        }
        botaoIncluir.setText("Alterar pagamento");
        botaoCancelar.setVisible(true);
        mostrarTroco();
    }

    /** Volta o formulário pra "incluir um pagamento novo" (também cancela uma alteração). */
    private void limparFormulario() {
        emEdicao = null;
        listaPagamentos.clearSelection();
        campoForma.setSelectedItem(PIX);
        campoValor.setText(Formato.numero(pedido.calcularFaltaPagar())); // já sugere o que falta
        campoParcelas.setSelectedItem(1);
        botaoIncluir.setText("Incluir pagamento");
        botaoCancelar.setVisible(false);
        ajustarCampos();
    }

    /** Parcelas só no crédito. No dinheiro, o valor vira "o que o cliente entrega", e aparece o troco. */
    private void ajustarCampos() {
        String forma = (String) campoForma.getSelectedItem();
        campoParcelas.setEnabled(CREDITO.equals(forma));
        if (!CREDITO.equals(forma)) {
            campoParcelas.setSelectedItem(1);
        }
        rotuloValor.setText(DINHEIRO.equals(forma) ? "Valor recebido (R$)" : "Valor (R$)");
        mostrarTroco();
    }

    /** No dinheiro, mostra o troco enquanto a pessoa digita. */
    private void mostrarTroco() {
        if (!DINHEIRO.equals(campoForma.getSelectedItem())) {
            infoTroco.setText(" ");
            return;
        }
        try {
            BigDecimal recebido = Formato.lerDinheiro(campoValor.getText(), "o valor");
            BigDecimal troco = recebido.subtract(recebido.min(disponivel()));
            infoTroco.setText(troco.signum() > 0 ? "Troco: " + Formato.moeda(troco) : "Sem troco");
        } catch (IllegalArgumentException e) {
            infoTroco.setText(" "); // o campo ainda está vazio ou incompleto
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
