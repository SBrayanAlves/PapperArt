package br.com.papperart.app;

import br.com.papperart.view.Estilo;
import br.com.papperart.view.TelaLogin;

import javax.swing.SwingUtilities;

/**
 * Ponto de entrada do sistema: aplica o visual da Paper Art e abre o login.
 */
public class Main {

    public static void main(String[] args) {
        // Toda tela Swing deve ser criada na thread de eventos do Swing
        SwingUtilities.invokeLater(() -> {
            Estilo.aplicar();
            new TelaLogin().setVisible(true);
        });
    }
}
