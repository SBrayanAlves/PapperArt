package br.com.papperart.view;

import br.com.papperart.dao.Dao;
import br.com.papperart.exception.AcessoNegadoException;
import br.com.papperart.exception.BancoDeDadosException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * A base das seções de cadastro (Produtos, Clientes e Funcionários): o formulário à
 * esquerda, a lista com busca à direita e os botões Salvar, Novo e Excluir (A10 e E3).
 * <p>
 * É abstrata: o que é igual nas 3 seções (montar a tela, salvar, excluir, buscar) fica
 * aqui, e cada filha diz só o que muda (os campos, como montar o objeto, o que cada
 * coluna mostra). A tela não tem SQL: quem grava é o {@link Dao}.
 *
 * @param <T> a classe do model que a seção cadastra (Produto, Cliente...)
 */
public abstract class PainelCadastro<T> extends JPanel {

    private final String titulo;
    private final String nome; // ex: "produto", usado nas mensagens
    private final String[] colunas;
    private final Dao<T> dao;

    // Criados no construtor, DEPOIS das colunas: a tabela pergunta quantas colunas existem assim que nasce
    private final ModeloTabela modelo;
    private final JTable tabela;
    private final TableRowSorter<ModeloTabela> ordenador;
    private final JLabel tituloFormulario = new JLabel();
    private final JTextField campoBusca;
    private final JLabel status = new JLabel(" ");
    private final JLabel contagem = new JLabel(" ");

    private T emEdicao; // o registro selecionado na lista; null = cadastrando um novo

    protected PainelCadastro(String titulo, String nome, String[] colunas, Dao<T> dao, String dicaDaBusca) {
        super(new BorderLayout(32, 14));
        this.titulo = titulo;
        this.nome = nome;
        this.colunas = colunas;
        this.dao = dao;
        this.campoBusca = Estilo.campoBusca(dicaDaBusca);
        this.modelo = new ModeloTabela();
        this.tabela = new JTable(modelo);
        this.ordenador = new TableRowSorter<>(modelo);
    }

    /**
     * Monta a tela e carrega a lista. A filha chama no FIM do construtor dela, porque
     * os campos da filha só existem depois que o construtor da mãe termina.
     */
    protected final void montarTela() {
        setBackground(Estilo.BRANCO);
        setBorder(BorderFactory.createEmptyBorder(14, 48, 20, 48));
        add(Estilo.titulo(titulo), BorderLayout.NORTH);
        add(montarFormulario(), BorderLayout.WEST);
        add(montarLista(), BorderLayout.CENTER);
        configurarTabela();
        limpar();
        carregar();
    }

    // ---------- O que cada filha tem que dizer (métodos abstratos) ----------

    /** As linhas do formulário, de cima pra baixo. */
    protected abstract List<JComponent> linhasDoFormulario();

    /** Lê os campos e cria o objeto. O construtor do model valida (lança IllegalArgumentException). */
    protected abstract T montarObjeto();

    /** Coloca o objeto selecionado nos campos. */
    protected abstract void preencherCampos(T objeto);

    protected abstract void limparCampos();

    /** O que aparece em cada coluna da lista. */
    protected abstract Object valorDaColuna(T objeto, int coluna);

    protected abstract int idDe(T objeto);

    protected abstract void definirId(T objeto, int id);

    /** O nome do registro nas mensagens, ex: o nome do produto. */
    protected abstract String descricaoDe(T objeto);

    // ---------- O que a filha PODE mudar (ganchos, com um padrão) ----------

    /** O tipo de cada coluna: número ordena como número. Por padrão, a 1ª é o código. */
    protected Class<?> tipoDaColuna(int coluna) {
        return (coluna == 0) ? Integer.class : String.class;
    }

    /** Larguras e desenhos especiais das colunas. */
    protected void configurarColunas(JTable tabela) {
    }

    /** Em qual coluna a busca procura. Por padrão, a 2ª (o nome). */
    protected int colunaDaBusca() {
        return 1;
    }

    /** Conferência antes de excluir. Pra impedir, lance IllegalArgumentException com o motivo. */
    protected void conferirAntesDeExcluir(T objeto) {
    }

    protected String perguntaDeExclusao(T objeto) {
        return "Excluir o " + nome + " \"" + descricaoDe(objeto) + "\"?";
    }

    /** O registro selecionado (ou null, se estiver cadastrando um novo). */
    protected final T emEdicao() {
        return emEdicao;
    }

    // ---------- Montagem da tela ----------

    private JComponent montarFormulario() {
        JPanel formulario = new JPanel(new GridBagLayout());
        formulario.setBackground(Estilo.BRANCO);
        formulario.setBorder(BorderFactory.createEmptyBorder(0, 2, 0, 6));

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.NORTH;

        tituloFormulario.setFont(Estilo.fonte(Font.BOLD, 17));
        tituloFormulario.setForeground(Estilo.ROSA_FORTE);
        c.gridy = 0;
        c.insets = new Insets(0, 4, 10, 0);
        formulario.add(tituloFormulario, c);

        int linha = 1;
        for (JComponent componente : linhasDoFormulario()) {
            c.gridy = linha++;
            c.insets = new Insets(0, 0, 10, 0);
            formulario.add(componente, c);
        }

        JButton salvar = Estilo.botaoPrincipal("Salvar");
        salvar.addActionListener(e -> salvar());
        salvar.setPreferredSize(new Dimension(0, 42));
        c.gridy = linha++;
        c.insets = new Insets(6, 0, 10, 0);
        formulario.add(salvar, c);

        JButton novo = Estilo.botaoContorno("Novo");
        novo.addActionListener(e -> limpar());
        JButton excluir = Estilo.botaoRosa("Excluir");
        excluir.addActionListener(e -> excluir());
        JPanel botoes = new JPanel(new GridLayout(1, 2, 10, 0));
        botoes.setOpaque(false);
        botoes.add(novo);
        botoes.add(excluir);
        c.gridy = linha++;
        c.insets = new Insets(0, 0, 12, 0);
        formulario.add(botoes, c);

        status.setFont(Estilo.fonte(Font.BOLD, 13));
        status.setForeground(Estilo.AZUL);
        c.gridy = linha++;
        c.insets = new Insets(0, 4, 0, 0);
        formulario.add(status, c);

        c.gridy = linha; // empurra tudo pra cima
        c.weighty = 1;
        formulario.add(new JLabel(), c);

        // Em tela pequena, o formulário ganha uma barra de rolagem em vez de ser cortado
        JScrollPane rolagem = new JScrollPane(formulario,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        rolagem.setBorder(BorderFactory.createEmptyBorder());
        rolagem.getViewport().setBackground(Estilo.BRANCO);
        rolagem.getVerticalScrollBar().setUnitIncrement(16);
        rolagem.setPreferredSize(new Dimension(340, 0));
        return rolagem;
    }

    private JComponent montarLista() {
        JPanel lista = new JPanel(new BorderLayout(0, 12));
        lista.setBackground(Estilo.BRANCO);
        campoBusca.setPreferredSize(new Dimension(0, 40));
        lista.add(campoBusca, BorderLayout.NORTH);
        lista.add(Estilo.rolagem(tabela), BorderLayout.CENTER);
        contagem.setForeground(Estilo.CINZA_TEXTO);
        contagem.setFont(Estilo.fonte(Font.PLAIN, 12));
        lista.add(contagem, BorderLayout.SOUTH);
        return lista;
    }

    private void configurarTabela() {
        Estilo.estilizar(tabela);
        tabela.setRowSorter(ordenador); // clicar no cabeçalho ordena a coluna
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        configurarColunas(tabela);

        // Clicou numa linha: o registro vai pro formulário, pra alterar ou excluir
        tabela.getSelectionModel().addListSelectionListener(e -> {
            int linhaNaTela = tabela.getSelectedRow();
            if (!e.getValueIsAdjusting() && linhaNaTela >= 0) {
                emEdicao = modelo.get(tabela.convertRowIndexToModel(linhaNaTela));
                preencherCampos(emEdicao);
                tituloFormulario.setText("Editando o " + nome + " " + idDe(emEdicao));
                status.setText(" ");
            }
        });

        // A busca filtra a lista enquanto digita
        campoBusca.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filtrar(); }
            @Override public void removeUpdate(DocumentEvent e) { filtrar(); }
            @Override public void changedUpdate(DocumentEvent e) { filtrar(); }
        });
    }

    // ---------- Ações ----------

    /** Busca os registros no banco e mostra na lista. */
    public void carregar() {
        try {
            modelo.setRegistros(dao.listar());
            atualizarContagem();
        } catch (BancoDeDadosException | AcessoNegadoException e) {
            Estilo.erro(this, e.getMessage());
        }
    }

    /** Cadastra um registro novo ou grava as mudanças do selecionado. */
    private void salvar() {
        try {
            T objeto = montarObjeto(); // se algum dado estiver errado, o model lança a exceção aqui
            String mensagem;
            if (emEdicao == null) {
                dao.inserir(objeto);
                mensagem = maiuscula(nome) + " cadastrado.";
            } else {
                definirId(objeto, idDe(emEdicao));
                dao.alterar(objeto);
                mensagem = "Alterações salvas.";
            }
            carregar();
            selecionar(idDe(objeto));
            status.setText(mensagem);
        } catch (IllegalArgumentException | IllegalStateException e) {
            Estilo.aviso(this, e.getMessage()); // regra quebrada, ex: "O preço tem que ser maior que zero."
        } catch (BancoDeDadosException e) {
            Estilo.erro(this, e.getMessage()); // ex: e-mail repetido, banco fora do ar
        } catch (AcessoNegadoException e) {
            Estilo.erro(this, e.getMessage()); // RN17: o perfil de quem está logado não permite
        }
    }

    private void excluir() {
        if (emEdicao == null) {
            Estilo.aviso(this, "Selecione um " + nome + " na lista.");
            return;
        }
        try {
            conferirAntesDeExcluir(emEdicao);
        } catch (IllegalArgumentException e) {
            Estilo.aviso(this, e.getMessage());
            return;
        }
        if (!Estilo.confirmar(this, perguntaDeExclusao(emEdicao))) {
            return;
        }
        try {
            dao.excluir(idDe(emEdicao));
            limpar();
            carregar();
            status.setText(maiuscula(nome) + " excluído.");
        } catch (BancoDeDadosException e) {
            // Ex: registro ligado a um pedido não pode ser excluído (chave estrangeira)
            Estilo.erro(this, e.getMessage());
        } catch (IllegalStateException e) {
            Estilo.aviso(this, e.getMessage()); // ex: RN17, excluir o último gerente
        } catch (AcessoNegadoException e) {
            Estilo.erro(this, e.getMessage());
        }
    }

    /** Limpa o formulário pra cadastrar um registro novo. */
    private void limpar() {
        emEdicao = null;
        tabela.clearSelection();
        limparCampos();
        tituloFormulario.setText("Novo " + nome);
        status.setText(" ");
    }

    // ---------- Auxiliares ----------

    private void filtrar() {
        String texto = campoBusca.getText().trim();
        ordenador.setRowFilter(texto.isEmpty() ? null
                : RowFilter.regexFilter("(?i)" + Pattern.quote(texto), colunaDaBusca()));
        atualizarContagem();
    }

    private void atualizarContagem() {
        int total = modelo.getRowCount();
        int mostrando = tabela.getRowCount();
        String plural = nome + "s";
        contagem.setText(mostrando == total ? total + " " + plural : mostrando + " de " + total + " " + plural);
    }

    /** Seleciona o registro na lista depois de salvar. */
    private void selecionar(int id) {
        for (int i = 0; i < modelo.getRowCount(); i++) {
            if (idDe(modelo.get(i)) == id) {
                int linhaNaTela = tabela.convertRowIndexToView(i);
                if (linhaNaTela >= 0) {
                    tabela.setRowSelectionInterval(linhaNaTela, linhaNaTela);
                    tabela.scrollRectToVisible(tabela.getCellRect(linhaNaTela, 0, true));
                }
                return;
            }
        }
    }

    private static String maiuscula(String texto) {
        return Character.toUpperCase(texto.charAt(0)) + texto.substring(1);
    }

    /** O que a tabela mostra: uma linha por registro. Usa os métodos da filha pra cada coluna. */
    private class ModeloTabela extends AbstractTableModel {

        private List<T> registros = new ArrayList<>();

        void setRegistros(List<T> registros) {
            this.registros = registros;
            fireTableDataChanged();
        }

        T get(int linha) {
            return registros.get(linha);
        }

        @Override public int getRowCount() { return registros.size(); }

        @Override public int getColumnCount() { return colunas.length; }

        @Override public String getColumnName(int coluna) { return colunas[coluna]; }

        @Override public Class<?> getColumnClass(int coluna) { return tipoDaColuna(coluna); }

        @Override
        public Object getValueAt(int linha, int coluna) {
            return valorDaColuna(registros.get(linha), coluna);
        }
    }
}
