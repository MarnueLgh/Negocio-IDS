package mx.unam.fca.scvi.inventario.aplicacion;

/**
 * Interfaz pública del subsistema de Inventario (patrón Module, Unidad 4).
 * Es lo único que Compras y Ventas deben usar de inventario: no conocen
 * nuestras entidades ni nuestros repositorios. La comunicación es síncrona,
 * por llamada de método en memoria, porque descontar existencias exige
 * consistencia inmediata (ADR-0003 de la Unidad 2: no se vende lo que no hay).
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
public interface InventarioAPI {

    /**
     * Consulta las existencias actuales de un artículo activo.
     *
     * @param articuloId identificador del artículo.
     * @return existencias actuales.
     */
    int consultarExistencias(Long articuloId);

    /**
     * Descuenta existencias dentro de la transacción de quien llama, por
     * ejemplo al registrar una venta. Si falla, la venta tampoco se guarda.
     * Solo cambia el total; para una venta que sale de un almacén conviene
     * registrarSalidaVenta, que también descuenta en ese almacén.
     *
     * @param articuloId identificador del artículo.
     * @param cantidad   unidades a descontar, mayor que cero.
     * @return existencias que quedan.
     */
    int descontarExistencias(Long articuloId, int cantidad);

    /**
     * Registra la salida de mercancía por una venta (INV-15). Descuenta del
     * almacén de distribución que surte la venta y del total del artículo,
     * en la transacción de la venta. Si el almacén no tiene suficiente, la
     * venta no procede.
     *
     * @param articuloId artículo vendido.
     * @param almacenId  almacén de distribución que surte la venta.
     * @param cantidad   unidades vendidas, mayor que cero.
     * @return existencias totales que quedan del artículo.
     */
    int registrarSalidaVenta(Long articuloId, Long almacenId, int cantidad);
}
