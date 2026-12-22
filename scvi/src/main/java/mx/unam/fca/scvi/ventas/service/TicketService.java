package mx.unam.fca.scvi.ventas.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import mx.unam.fca.scvi.ventas.dao.TicketDao;
import mx.unam.fca.scvi.ventas.model.Pago;
import mx.unam.fca.scvi.ventas.model.Ticket;
import mx.unam.fca.scvi.ventas.model.Venta;
import mx.unam.fca.scvi.ventas.model.VentaDetalle;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Genera y guarda el ticket de texto de una venta directa.
 *
 * Subsistema: Ventas.
 *
 * @author Álvarez Aguilar Saúl Antonio Equipo 2
 * @author Pérez Flores Roberto Carlos Equipo 2
 * @author Pérez Muñoz Diego Equipo 2
 * @author González Cruz Daniel Equipo 3
 *
 * Fecha creación: 15-11-2026
 *
 * Fecha modificación: 21-12-2026
 *
 * Contacto en caso de fallos: Diego_prmz
 */
@Service
@Transactional
public class TicketService {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final TicketDao ticketDao;

    public TicketService(TicketDao ticketDao) {
        this.ticketDao = ticketDao;
    }

    public static String folio(long ventaId) {
        return String.format("T-%06d", ventaId);
    }

    /**
     * Arma el texto del ticket (función pura, fácil de probar). Lo que no se surtió aparece como pendiente sin cobro.
     *
     * @param venta    venta registrada.
     * @param detalles renglones de la venta.
     * @param pago     pago de la venta.
     * @param cajero   nombre del cajero.
     * @return contenido del ticket.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    public static String construir(Venta venta, List<VentaDetalle> detalles, Pago pago, String cajero) {
        StringBuilder sb = new StringBuilder();
        sb.append("TICKET DE VENTA ").append(folio(venta.getVentaId())).append('\n');
        sb.append("Fecha: ").append(venta.getFechaVenta().format(FORMATO)).append('\n');
        sb.append("Cajero: ").append(cajero).append('\n');
        sb.append("--------------------------------\n");
        for (VentaDetalle d : detalles) {
            if (d.getCantidad() > 0) {
                sb.append(String.format(Locale.US, "%d x %s  $%.2f\n", d.getCantidad(), d.getDescripcion(),
                        d.getImporte()));
            }
            if (d.getCantidadPendiente() > 0) {
                sb.append(String.format(Locale.US, "Pendiente sin cobro: %d x %s\n", d.getCantidadPendiente(),
                        d.getDescripcion()));
            }
        }
        sb.append("--------------------------------\n");
        sb.append(String.format(Locale.US, "Subtotal: $%.2f\n", venta.getSubtotal()));
        sb.append(String.format(Locale.US, "IVA: $%.2f\n", venta.getIva()));
        sb.append(String.format(Locale.US, "Total: $%.2f\n", venta.getTotal()));
        sb.append("Forma de pago: ").append(pago.getFormaPago()).append('\n');
        sb.append(String.format(Locale.US, "Recibido: $%.2f\n", pago.getImporteRecibido()));
        sb.append(String.format(Locale.US, "Cambio: $%.2f\n", pago.getCambio()));
        return sb.toString();
    }

    public Ticket generar(Venta venta, List<VentaDetalle> detalles, Pago pago, String cajero) {
        String contenido = construir(venta, detalles, pago, cajero);
        return ticketDao.insertar(new Ticket(null, venta.getVentaId(), folio(venta.getVentaId()), contenido,
                LocalDateTime.now()));
    }
}
