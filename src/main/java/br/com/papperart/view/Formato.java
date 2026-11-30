package br.com.papperart.view;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;

/**
 * Converte o que a pessoa digita em valores (e o contrário), no formato brasileiro.
 * <p>
 * Isto é a "validação de entrada" da tela: transformar o texto "12,90" no número 12.90.
 * As regras de negócio (ex: o preço tem que ser maior que zero) ficam no model.
 */
public final class Formato {

    private static final NumberFormat MOEDA = NumberFormat.getCurrencyInstance(new Locale("pt", "BR"));
    private static final DateTimeFormatter DATA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm");

    private Formato() {
        // Classe utilitária: só tem métodos estáticos
    }

    // ---------- Do valor pro texto ----------

    /** R$ 12,90 */
    public static String moeda(BigDecimal valor) {
        return (valor == null) ? "" : MOEDA.format(valor);
    }

    /** 10/05/2000 */
    public static String data(LocalDate data) {
        return (data == null) ? "" : DATA.format(data);
    }

    /** 29/11/2026 22:48 */
    public static String dataHora(LocalDateTime dataHora) {
        return (dataHora == null) ? "" : DATA_HORA.format(dataHora);
    }

    /** (61) 99999-0001 */
    public static String telefone(String numeros) {
        if (numeros == null || numeros.length() < 10) {
            return (numeros == null) ? "" : numeros;
        }
        String ddd = numeros.substring(0, 2);
        String resto = numeros.substring(2);
        int corte = resto.length() - 4;
        return "(" + ddd + ") " + resto.substring(0, corte) + "-" + resto.substring(corte);
    }

    /** 12.90 vira "12,90", pra colocar de volta no campo. */
    public static String numero(BigDecimal valor) {
        return (valor == null) ? "" : valor.toPlainString().replace('.', ',');
    }

    // ---------- Do texto pro valor ----------

    /** Aceita "12,90", "12.90" ou "1.234,56". */
    public static BigDecimal lerDinheiro(String texto, String campo) {
        String limpo = (texto == null) ? "" : texto.replace("R$", "").trim();
        if (limpo.isEmpty()) {
            throw new IllegalArgumentException("Informe " + campo + ".");
        }
        if (limpo.contains(",")) {
            limpo = limpo.replace(".", "").replace(',', '.'); // 1.234,56 → 1234.56
        }
        BigDecimal valor;
        try {
            valor = new BigDecimal(limpo);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Valor inválido em " + campo + ": use só números, ex: 12,90.");
        }
        if (valor.scale() > 2) {
            throw new IllegalArgumentException("Use no máximo 2 casas depois da vírgula em " + campo + ".");
        }
        return valor;
    }

    public static int lerInteiro(String texto, String campo) {
        String limpo = (texto == null) ? "" : texto.trim();
        if (limpo.isEmpty()) {
            throw new IllegalArgumentException("Informe " + campo + ".");
        }
        try {
            return Integer.parseInt(limpo);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Valor inválido em " + campo + ": use um número inteiro, ex: 10.");
        }
    }

    /** Aceita dia/mês/ano, ex: 10/05/2000. Datas que não existem (31/02) são recusadas. */
    public static LocalDate lerData(String texto, String campo) {
        String limpo = (texto == null) ? "" : texto.trim();
        if (limpo.isEmpty()) {
            throw new IllegalArgumentException("Informe " + campo + ".");
        }
        try {
            return LocalDate.parse(limpo, DATA);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Data inválida em " + campo + ": use dia/mês/ano, ex: 10/05/2000.");
        }
    }
}
