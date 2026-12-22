package mx.unam.fca.scvi.ventas.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Fila del listado general de pedidos (V-37). Reúne datos de las tablas Pedido y Cliente; no es una entidad.
 *
 * Subsistema: Ventas.
 *
 * @param pedidoId    identificador del pedido.
 * @param clienteId   identificador del cliente, para distinguir clientes con el mismo nombre.
 * @param cliente     nombre del cliente.
 * @param fechaPedido fecha en que se registró el pedido.
 * @param total       monto total del pedido con IVA.
 * @param estado      estado actual del pedido.
 *
 * @author González Cruz Daniel Equipo 3
 *
 * Fecha creación: 08-12-2026
 *
 * Fecha modificación: 08-12-2026
 */
public record ResumenPedido(Long pedidoId, Long clienteId, String cliente, LocalDate fechaPedido, BigDecimal total,
                            EstadoPedido estado) {
}
