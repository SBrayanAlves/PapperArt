package br.com.papperart.dao;

import br.com.papperart.model.StatusPedido;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Uma linha da lista de pedidos da tela: o resultado da consulta com JOIN
 * entre {@code pedido}, {@code cliente} e {@code item_pedido} (ver {@link PedidoDAO#listarResumo()}).
 * <p>
 * É um {@code record}: uma classe só de dados, em que o Java cria sozinho o construtor
 * e os getters ({@code id()}, {@code cliente()}...).
 */
public record PedidoResumo(int id, String cliente, LocalDateTime data, StatusPedido status, BigDecimal total) {
}
