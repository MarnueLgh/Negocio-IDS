package mx.unam.fca.scvi.inventario.aplicacion;

import lombok.extern.log4j.Log4j2;
import mx.unam.fca.scvi.inventario.dominio.ExistenciaBajoMinimoEvento;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Escucha el evento de bajo stock y deja el aviso en la bitácora (INV-14).
 * Se ejecuta después de confirmar la transacción: el aviso tolera retraso y,
 * si falla, no debe deshacer el movimiento que lo originó (Unidad 2, bus de
 * eventos en proceso). Otro subsistema, por ejemplo Compras, puede agregar su
 * propio escuchador sin modificar el servicio que publica.
 *
 * @author Islas López Isis Jezabel Equipo 1
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@Component
@Log4j2
public class AlertaBajoStockEscuchador {

    /**
     * Registra la alerta de bajo stock.
     *
     * @param evento datos del artículo que quedó bajo su mínimo.
     */
    @TransactionalEventListener(fallbackExecution = true)
    public void avisarBajoStock(ExistenciaBajoMinimoEvento evento) {
        log.warn("ALERTA bajo stock: artículo {} ({}) con {} existencias, mínimo {}. Origen: {}",
                evento.articuloId(), evento.nombreArticulo(), evento.existencias(),
                evento.existenciasMinimas(), evento.origen());
    }
}
