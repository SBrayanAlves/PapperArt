package br.com.papperart.view;

import br.com.papperart.dao.PedidoDAO;
import br.com.papperart.dao.PedidoResumo;
import br.com.papperart.exception.BancoDeDadosException;
import br.com.papperart.model.ItemPedido;
import br.com.papperart.model.Pagamento;
import br.com.papperart.model.Pedido;
import br.com.papperart.model.StatusPedido;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Seção de pedidos da gestão: a lista com JOIN (E4) e o que a loja faz com cada pedido:
 * marcar como entregue, cancelar (RN10) e excluir (RN16).
 */
public class PainelPedidos extends JPanel {

    private static final String[] COLUNAS = {"Nº", "Cliente", "Data", "Situação", "Total"};

    private final PedidoDAO dao = new PedidoDAO();
    private final ModeloTabela modelo = new ModeloTabela();
    private final JTable tabela = new JTable(modelo);
    private final TableRowSorter<ModeloTabela> ordenador = new TableRowSorter<>(modelo);
    private final JComboBox<String> filtro = Estilo.combo(new String[] {
            "Todas as situações", "Aberto (carrinho)", "Pago", "Entregue", "Cancelado"});
    private final JLabel detalhes = new JLabel();
    private final JLabel status = new JLabel(" ");
    private final JButton entregar = Estilo.botaoPrincipal("Marcar como entregue");
    private final JButton cancelar = Estilo.botaoRosa("Cancelar pedido");
    private final JButton excluir = Estilo.botaoContorno("Excluir pedido");

    private Pedido selecionado;

    public PainelPedidos() {
        super(new BorderLayout(32, 14));
        setBackground(Estilo.BRANCO);
        setBorder(BorderFactory.createEmptyBorder(14, 48, 20, 48));

        add(Estilo.titulo("Pedidos"), BorderLayout.NORTH);
        add(montarLista(), BorderLayout.CENTER);
        add(montarDetalhes(), BorderLayout.EAST);

        entregar.addActionListener(e -> entregar());
        cancelar.addActionListener(e -> cancelar());
        excluir.addActionListener(e -> excluir());
        mostrar(null);
        carregar();
    }

    // ---------- Montagem ----------

    private JComponent montarLista() {
        JPanel lista = new JPanel(new BorderLayout(0, 12));
        lista.setOpaque(false);

        filtro.setPreferredSize(new Dimension(240, 38));
        filtro.addActionListener(e -> filtrar());
        JPanel linhaFiltro = new JPanel(new BorderLayout());
        linhaFiltro.setOpaque(false);
        linhaFiltro.add(filtro, BorderLayout.WEST);
        lista.add(linhaFiltro, BorderLayout.NORTH);

        Estilo.estilizar(tabela);
        tabela.setRowSorter(ordenador);
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        int[] larguras = {60, 220, 150, 140, 110};
        for (int i = 0; i < larguras.length; i++) {
            tabela.getColumnModel().getColumn(i).setPreferredWidth(larguras[i]);
        }
        tabela.getSelectionModel().addListSelectionListener(e -> {
            int linha = tabela.getSelectedRow();
            if (!e.getValueIsAdjusting() && linha >= 0) {
                abrir(modelo.get(tabela.convertRowIndexToModel(linha)).id());
            }
        });
        lista.add(Estilo.rolagem(tabela), BorderLayout.CENTER);
        return lista;
    }

    private JComponent montarDetalhes() {
        JPanel painel = new JPanel(new BorderLayout(0, 12));
        painel.setOpaque(false);
        painel.setPreferredSize(new Dimension(360, 0));

        detalhes.setVerticalAlignment(SwingConstants.TOP);
        detalhes.setFont(Estilo.fonte(Font.PLAIN, 14));
        detalhes.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        detalhes.setOpaque(true);
        detalhes.setBackground(Estilo.BRANCO);
        JScrollPane rolagem = new JScrollPane(detalhes);
        rolagem.setBorder(BorderFactory.createLineBorder(Estilo.ROSA));
        painel.add(rolagem, BorderLayout.CENTER);

        JPanel botoes = new JPanel(new GridLayout(0, 1, 0, 10));
        botoes.setOpaque(false);
        entregar.setPreferredSize(new Dimension(0, 42));
        botoes.add(entregar);
        botoes.add(cancelar);
        botoes.add(excluir);
        status.setFont(Estilo.fonte(Font.BOLD, 13));
        status.setForeground(Estilo.AZUL);
        botoes.add(status);
        painel.add(botoes, BorderLayout.SOUTH);
        return painel;
    }

    // ---------- Ações ----------

    /** Busca a lista no banco (a TelaGestao chama sempre que a seção aparece). */
    public void carregar() {
        try {
            modelo.setResumos(dao.listarResumo());
        } catch (BancoDeDadosException e) {
            Estilo.erro(this, e.getMessage());
        }
        if (selecionado != null) {
            selecionar(selecionado.getId());
        }
    }

    private void abrir(int id) {
        try {
            mostrar(dao.buscarPorId(id));
            status.setText(" ");
        } catch (BancoDeDadosException e) {
            Estilo.erro(this, e.getMessage());
        }
    }

    private void entregar() {
        try {
            selecionado.entregar(); // só pedido PAGO pode ser entregue
            dao.alterar(selecionado);
            terminar("Pedido marcado como entregue.");
        } catch (IllegalStateException e) {
            Estilo.aviso(this, e.getMessage());
        } catch (BancoDeDadosException e) {
            Estilo.erro(this, e.getMessage());
        }
    }

    private void cancelar() {
        if (!Estilo.confirmar(this, "Cancelar o pedido nº " + selecionado.getId() + "?")) {
            return;
        }
        try {
            selecionado.cancelar(); // RN10: só pedido aberto
            dao.alterar(selecionado);
            terminar("Pedido cancelado.");
        } catch (IllegalStateException e) {
            Estilo.aviso(this, e.getMessage());
        } catch (BancoDeDadosException e) {
            Estilo.erro(this, e.getMessage());
        }
    }

    private void excluir() {
        if (!selecionado.podeSerExcluido()) { // RN16
            Estilo.aviso(this, "Só pedido aberto ou cancelado pode ser excluído: pedido pago ou entregue é histórico.");
            return;
        }
        if (!Estilo.confirmar(this, "Excluir o pedido nº " + selecionado.getId() + "? Os itens e os pagamentos dele vão junto.")) {
            return;
        }
        try {
            dao.excluir(selecionado.getId());
            mostrar(null);
            carregar();
            status.setText("Pedido excluído.");
        } catch (BancoDeDadosException e) {
            Estilo.erro(this, e.getMessage());
        }
    }

    private void terminar(String mensagem) {
        int id = selecionado.getId();
        carregar();
        selecionar(id);
        status.setText(mensagem);
    }

    // ---------- Auxiliares ----------

    /** Mostra os detalhes do pedido e liga só os botões que fazem sentido pra situação dele. */
    private void mostrar(Pedido pedido) {
        selecionado = pedido;
        entregar.setEnabled(pedido != null && pedido.getStatus() == StatusPedido.PAGO);
        cancelar.setEnabled(pedido != null && pedido.getStatus() == StatusPedido.ABERTO);
        excluir.setEnabled(pedido != null && pedido.podeSerExcluido());
        if (pedido == null) {
            detalhes.setText("<html><span style='color:#777777'>Clique num pedido da lista pra ver os detalhes.</span></html>");
            return;
        }
        StringBuilder html = new StringBuilder("<html>");
        html.append("<div style='font-size:15pt; color:#FF2E94'><b>Pedido nº ").append(pedido.getId()).append("</b></div><br>");
        html.append("<b>Cliente:</b> ").append(escapar(pedido.getCliente().getNome())).append("<br>");
        html.append("<b>Data:</b> ").append(Formato.dataHora(pedido.getData())).append("<br>");
        html.append("<b>Situação:</b> ").append(TelaLoja.nomeDoStatus(pedido.getStatus())).append("<br><br>");
        html.append("<b>Itens</b><br>");
        for (ItemPedido item : pedido.getItens()) {
            html.append(item.getQuantidade()).append(" × ").append(escapar(item.getProduto().getNome()))
                    .append(" · ").append(Formato.moeda(item.calcularTotal())).append("<br>");
        }
        if (pedido.getItens().isEmpty()) {
            html.append("<span style='color:#777777'>(nenhum)</span><br>");
        }
        html.append("<br><b>Pagamentos</b><br>");
        for (Pagamento pagamento : pedido.getPagamentos()) {
            html.append(escapar(DialogoPagamento.descrever(pagamento))).append(" · ")
                    .append(Formato.moeda(pagamento.getValor())).append("<br>");
        }
        if (pedido.getPagamentos().isEmpty()) {
            html.append("<span style='color:#777777'>(nenhum)</span><br>");
        }
        html.append("<br><div style='font-size:14pt'><b>Total: ").append(Formato.moeda(pedido.calcularTotal()))
                .append("</b></div></html>");
        detalhes.setText(html.toString());
    }

    private void filtrar() {
        int escolha = filtro.getSelectedIndex();
        if (escolha == 0) {
            ordenador.setRowFilter(null);
        } else {
            StatusPedido status = StatusPedido.values()[escolha - 1]; // mesma ordem do enum
            ordenador.setRowFilter(RowFilter.regexFilter("^" + TelaLoja.nomeDoStatus(status)
                    .replace("(", "\\(").replace(")", "\\)") + "$", 3));
        }
    }

    private void selecionar(int id) {
        for (int i = 0; i < modelo.getRowCount(); i++) {
            if (modelo.get(i).id() == id) {
                int linha = tabela.convertRowIndexToView(i);
                if (linha >= 0) {
                    tabela.setRowSelectionInterval(linha, linha);
                }
                return;
            }
        }
    }

    private static String escapar(String texto) {
        return texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /** A lista: cada linha é um resultado do JOIN (pedido + cliente + soma dos itens). */
    private static class ModeloTabela extends AbstractTableModel {

        private List<PedidoResumo> resumos = new ArrayList<>();

        void setResumos(List<PedidoResumo> resumos) {
            this.resumos = resumos;
            fireTableDataChanged();
        }

        PedidoResumo get(int linha) {
            return resumos.get(linha);
        }

        @Override public int getRowCount() { return resumos.size(); }

        @Override public int getColumnCount() { return COLUNAS.length; }

        @Override public String getColumnName(int coluna) { return COLUNAS[coluna]; }

        @Override
        public Class<?> getColumnClass(int coluna) {
            return switch (coluna) {
                case 0 -> Integer.class;
                case 4 -> BigDecimal.class;
                default -> String.class;
            };
        }

        @Override
        public Object getValueAt(int linha, int coluna) {
            PedidoResumo r = resumos.get(linha);
            return switch (coluna) {
                case 0 -> r.id();
                case 1 -> r.cliente();
                case 2 -> Formato.dataHora(r.data());
                case 3 -> TelaLoja.nomeDoStatus(r.status());
                default -> r.total();
            };
        }
    }
}
