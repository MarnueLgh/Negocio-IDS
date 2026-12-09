package mx.unam.fca.scvi.ventas.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import mx.unam.fca.scvi.ventas.model.Factura;

/**
 * Total facturado en una zona durante un periodo y las facturas que lo componen (V-17). No es una entidad.
 *
 * Subsistema: Ventas.
 *
 * @param zonaId         identificador de la zona.
 * @param zona           nombre de la zona.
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
public record ResumenFacturacionZona(Long zonaId, String zona, LocalDate desde, LocalDate hasta,
                                     BigDecimal totalFacturado, List<Factura> facturas) {

    /**
     * Crea el resumen y calcula su total a partir de las facturas.
     *
     * @param zonaId   identificador de la zona.
     * @param zona     nombre de la zona.
     * @param desde    primer día del periodo.
     * @param hasta    último día del periodo.
     * @param facturas facturas emitidas de la zona en el periodo.
     * @return resumen con el total facturado; cero si no hay facturas.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    public static ResumenFacturacionZona crear(Long zonaId, String zona, LocalDate desde, LocalDate hasta,
                                               List<Factura> facturas) {
        BigDecimal totalFacturado = facturas.stream().map(Factura::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new ResumenFacturacionZona(zonaId, zona, desde, hasta, totalFacturado, facturas);
    }
}
