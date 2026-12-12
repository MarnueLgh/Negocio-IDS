package mx.unam.fca.scvi.ventas.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Total facturado por un vendedor en un periodo y las facturas que lo componen (V-14). No es una entidad.
 *
 * Subsistema: Ventas.
 *
 * @param vendedorId     identificador del vendedor.
 * @param vendedor       nombre del vendedor.
 * @param desde          primer día del periodo.
 * @param hasta          último día del periodo.
 * @param totalFacturado suma del total, con IVA, de las facturas.
 * @param facturas       facturas emitidas, ordenadas por fecha.
 *
 * @author González Cruz Daniel Equipo 3
 *
 * Fecha creación: 08-12-2026
 *
 * Fecha modificación: 08-12-2026
 */
public record ResumenFacturacionVendedor(Long vendedorId, String vendedor, LocalDate desde, LocalDate hasta,
                                         BigDecimal totalFacturado, List<Factura> facturas) {

    /**
     * Crea el resumen y calcula su total a partir de las facturas.
     *
     * @param vendedorId identificador del vendedor.
     * @param vendedor   nombre del vendedor.
     * @param desde      primer día del periodo.
     * @param hasta      último día del periodo.
     * @param facturas   facturas emitidas del vendedor en el periodo.
     * @return resumen con el total facturado; cero si no hay facturas.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    public static ResumenFacturacionVendedor crear(Long vendedorId, String vendedor, LocalDate desde, LocalDate hasta,
                                                   List<Factura> facturas) {
        BigDecimal totalFacturado = facturas.stream().map(Factura::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new ResumenFacturacionVendedor(vendedorId, vendedor, desde, hasta, totalFacturado, facturas);
    }
}
