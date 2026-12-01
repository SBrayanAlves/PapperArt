package br.com.papperart.view;

import br.com.papperart.dao.ProdutoDAO;
import br.com.papperart.model.Categoria;
import br.com.papperart.model.Produto;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Component;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.List;

/**
 * Seção de produtos. A tela inteira (lista, busca, Salvar, Excluir) vem do
 * {@link PainelCadastro}: aqui ficam só os campos e as colunas do produto.
 */
public class PainelProdutos extends PainelCadastro<Produto> {

    private static final int ESTOQUE_BAIXO = 5;

    private final JTextField campoNome = Estilo.campo();
    private final JTextField campoDescricao = Estilo.campo();
    private final JTextField campoPreco = Estilo.campo();
    private final JTextField campoEstoque = Estilo.campo();
    private final JComboBox<Categoria> campoCategoria = Estilo.combo(Categoria.values());

    public PainelProdutos() {
        super("Produtos", "produto", new String[] {"Código", "Nome", "Categoria", "Preço", "Estoque"},
                new ProdutoDAO(), "Olá, o que você procura?");
        campoCategoria.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice,
                                                          boolean selecionado, boolean foco) {
                super.getListCellRendererComponent(lista, valor, indice, selecionado, foco);
                if (valor instanceof Categoria categoria) {
                    setText(nomeDa(categoria));
                }
                setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
                return this;
            }
        });
        // O preço só aceita números e vírgula; o estoque, só números (sem o sinal de menos)
        Mascara.limite(campoNome, 100);
        Mascara.dinheiro(campoPreco);
        Mascara.inteiro(campoEstoque, 6);
        montarTela(); // no fim: agora os campos acima já existem
    }

    @Override
    protected List<JComponent> linhasDoFormulario() {
        JPanel precoEEstoque = new JPanel(new GridLayout(1, 2, 12, 0)); // lado a lado
        precoEEstoque.setOpaque(false);
        precoEEstoque.add(Estilo.campoComRotulo("Preço (R$)", campoPreco));
        precoEEstoque.add(Estilo.campoComRotulo("Estoque", campoEstoque));
        return List.of(
                Estilo.campoComRotulo("Nome", campoNome),
                Estilo.campoComRotulo("Descrição", campoDescricao),
                precoEEstoque,
                Estilo.campoComRotulo("Categoria", campoCategoria));
    }

    @Override
    protected Produto montarObjeto() {
        // O construtor valida tudo (A2): preço maior que zero, estoque não negativo...
        return new Produto(campoNome.getText(), campoDescricao.getText(),
                Formato.lerDinheiro(campoPreco.getText(), "o preço"),
                Formato.lerInteiro(campoEstoque.getText(), "o estoque"),
                (Categoria) campoCategoria.getSelectedItem());
    }

    @Override
    protected void preencherCampos(Produto produto) {
        campoNome.setText(produto.getNome());
        campoDescricao.setText(produto.getDescricao());
        campoPreco.setText(Formato.numero(produto.getPreco()));
        campoEstoque.setText(String.valueOf(produto.getEstoque()));
        campoCategoria.setSelectedItem(produto.getCategoria());
    }

    @Override
    protected void limparCampos() {
        campoNome.setText("");
        campoDescricao.setText("");
        campoPreco.setText("");
        campoEstoque.setText("");
        campoCategoria.setSelectedIndex(0);
    }

    @Override
    protected Object valorDaColuna(Produto produto, int coluna) {
        return switch (coluna) {
            case 0 -> produto.getId();
            case 1 -> produto.getNome();
            case 2 -> nomeDa(produto.getCategoria());
            case 3 -> produto.getPreco();
            default -> produto.getEstoque();
        };
    }

    @Override
    protected Class<?> tipoDaColuna(int coluna) {
        return switch (coluna) {
            case 0, 4 -> Integer.class;
            case 3 -> BigDecimal.class; // aparece como R$ 12,90 e ordena como número
            default -> String.class;
        };
    }

    @Override
    protected void configurarColunas(JTable tabela) {
        int[] larguras = {70, 320, 130, 110, 90};
        for (int i = 0; i < larguras.length; i++) {
            tabela.getColumnModel().getColumn(i).setPreferredWidth(larguras[i]);
        }
        // Estoque baixo aparece em rosa, pra loja repor
        tabela.getColumnModel().getColumn(4).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object valor, boolean selecionada,
                                                           boolean foco, int linha, int coluna) {
                super.getTableCellRendererComponent(t, valor, selecionada, false, linha, coluna);
                boolean baixo = valor instanceof Integer estoque && estoque <= ESTOQUE_BAIXO;
                setForeground(baixo ? Estilo.ROSA_FORTE : Estilo.PRETO);
                setFont(Estilo.fonte(baixo ? Font.BOLD : Font.PLAIN, 14));
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                return this;
            }
        });
    }

    @Override
    protected int idDe(Produto produto) {
        return produto.getId();
    }

    @Override
    protected void definirId(Produto produto, int id) {
        produto.setId(id);
    }

    @Override
    protected String descricaoDe(Produto produto) {
        return produto.getNome();
    }

    /** O nome da categoria como aparece na tela. */
    static String nomeDa(Categoria categoria) {
        return switch (categoria) {
            case ESCOLAR -> "Escolar";
            case ESCRITORIO -> "Escritório";
            case ARTE -> "Arte";
            case PRESENTES -> "Presentes";
            case OUTROS -> "Outros";
        };
    }
}
