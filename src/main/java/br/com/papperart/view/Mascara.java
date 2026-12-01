package br.com.papperart.view;

import javax.swing.JTextField;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import java.util.function.UnaryOperator;

/**
 * Máscaras de digitação: cada campo só aceita o que faz sentido pra ele.
 * Ex: no CPF só entram números, no máximo 11, e os pontos e o traço aparecem sozinhos.
 * (Não confundir com o CPF "mascarado" da LGPD, que é o CPF escondido na lista.)
 * <p>
 * É a 1ª barreira, pra ajudar quem digita. A regra de verdade continua no model: o
 * {@code Cliente} confere os dígitos do CPF, o {@code Produto} confere o preço. Se alguém
 * burlar a tela, o model barra do mesmo jeito.
 * <p>
 * Como funciona: antes de mudar o texto do campo (digitando, colando ou pelo
 * {@code setText}), o Swing pergunta pro {@link DocumentFilter}, e o filtro decide o que entra.
 */
public final class Mascara {

    private Mascara() {
        // Classe utilitária: só tem métodos estáticos
    }

    // ---------- Campos com molde (cada # é um número) ----------

    /** 529.982.247-25 */
    public static void cpf(JTextField campo) {
        comMolde(campo, "###.###.###-##");
        campo.putClientProperty(Estilo.DICA, "000.000.000-00");
    }

    /** 10/05/2000 */
    public static void data(JTextField campo) {
        comMolde(campo, "##/##/####");
        campo.putClientProperty(Estilo.DICA, "dd/mm/aaaa");
    }

    /** (61) 3333-4444 ou (61) 99999-0001: o molde muda quando entra o 11º número. */
    public static void telefone(JTextField campo) {
        filtrar(campo, texto -> {
            String numeros = soNumeros(texto);
            if (numeros.length() > 11) {
                return null;
            }
            return encaixar(numeros, numeros.length() <= 10 ? "(##) ####-####" : "(##) #####-####");
        });
        campo.putClientProperty(Estilo.DICA, "(61) 99999-0000");
    }

    // ---------- Números ----------

    /** Só números inteiros, sem o sinal de menos. Ex: o estoque. */
    public static void inteiro(JTextField campo, int maximoDeDigitos) {
        filtrar(campo, texto -> texto.matches("\\d{0," + maximoDeDigitos + "}") ? texto : null);
        campo.putClientProperty(Estilo.DICA, "0");
    }

    /** Dinheiro: números, uma vírgula (ou ponto) e no máximo 2 casas depois dela. Ex: 12,90 */
    public static void dinheiro(JTextField campo) {
        filtrar(campo, texto -> texto.matches("\\d{0,7}([,.]\\d{0,2})?") ? texto : null);
        campo.putClientProperty(Estilo.DICA, "0,00");
    }

    // ---------- Texto ----------

    /** Texto com tamanho máximo, o mesmo do banco (ex: nome é VARCHAR(100), então 100). */
    public static void limite(JTextField campo, int maximo) {
        filtrar(campo, texto -> texto.length() <= maximo ? texto : null);
    }

    // ---------- Como funciona ----------

    private static void comMolde(JTextField campo, String molde) {
        int maximo = (int) molde.chars().filter(c -> c == '#').count();
        filtrar(campo, texto -> {
            String numeros = soNumeros(texto);
            return (numeros.length() > maximo) ? null : encaixar(numeros, molde);
        });
    }

    /**
     * Coloca os números no molde, até onde eles vão: "5299822" no "###.###.###-##" vira
     * "529.982.2". O ponto ou o traço só aparece quando vem um número depois dele.
     */
    static String encaixar(String numeros, String molde) {
        StringBuilder resultado = new StringBuilder();
        int proximo = 0;
        for (char c : molde.toCharArray()) {
            if (proximo == numeros.length()) {
                break;
            }
            resultado.append(c == '#' ? numeros.charAt(proximo++) : c);
        }
        return resultado.toString();
    }

    private static String soNumeros(String texto) {
        return texto.replaceAll("\\D", "");
    }

    /**
     * Liga o filtro no campo. A {@code regra} recebe o texto como ele FICARIA depois da
     * mudança e devolve o texto que deve ficar (ex: com os pontos), ou {@code null} pra recusar.
     */
    private static void filtrar(JTextField campo, UnaryOperator<String> regra) {
        ((AbstractDocument) campo.getDocument()).setDocumentFilter(new DocumentFilter() {

            @Override
            public void insertString(FilterBypass fb, int posicao, String texto, AttributeSet atributos)
                    throws BadLocationException {
                replace(fb, posicao, 0, texto, atributos);
            }

            @Override
            public void remove(FilterBypass fb, int posicao, int tamanho) throws BadLocationException {
                replace(fb, posicao, tamanho, "", null);
            }

            @Override
            public void replace(FilterBypass fb, int posicao, int tamanho, String texto, AttributeSet atributos)
                    throws BadLocationException {
                String digitado = (texto == null) ? "" : texto;
                String atual = fb.getDocument().getText(0, fb.getDocument().getLength());
                String novo = atual.substring(0, posicao) + digitado + atual.substring(posicao + tamanho);
                String aceito = regra.apply(novo);

                if (aceito == null) {
                    return; // recusado: o campo fica como estava
                }
                if (aceito.equals(atual)) {
                    // Apagou só um ponto ou traço do molde: apaga também o número antes dele
                    if (digitado.isEmpty() && tamanho > 0 && posicao > 0) {
                        replace(fb, posicao - 1, tamanho + 1, "", atributos);
                    }
                    return; // ex: digitou uma letra no CPF, que não entra
                }
                fb.replace(0, atual.length(), aceito, atributos);
                campo.setCaretPosition(cursorDepois(novo, posicao + digitado.length(), aceito));
            }
        });
    }

    /**
     * Onde o cursor fica depois da mudança: logo depois do que foi digitado, mesmo que o
     * molde tenha posto pontos e traços no meio. Conta quantos números vinham antes do
     * cursor e anda o mesmo tanto de números no texto novo.
     */
    private static int cursorDepois(String novo, int cursor, String aceito) {
        if (aceito.equals(novo)) {
            return cursor; // o filtro não mexeu no texto (ex: dinheiro, limite)
        }
        int numerosAntes = soNumeros(novo.substring(0, cursor)).length();
        int posicao = 0;
        while (numerosAntes > 0 && posicao < aceito.length()) {
            if (Character.isDigit(aceito.charAt(posicao))) {
                numerosAntes--;
            }
            posicao++;
        }
        return posicao;
    }
}
