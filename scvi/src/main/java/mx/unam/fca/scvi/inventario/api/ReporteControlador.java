package mx.unam.fca.scvi.inventario.api;

import lombok.RequiredArgsConstructor;
import mx.unam.fca.scvi.inventario.aplicacion.ReporteServicio;
import mx.unam.fca.scvi.inventario.aplicacion.dto.ArticuloRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.CostoTotalInventarioDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * API REST para la consulta de reportes del subsistema de Inventario
 * (/api/inventario/reportes), historia INV-13.
 * Responsabilidad principal: exponer los cinco reportes de inventario
 * delegando las consultas y cálculos en ReporteServicio.
 * Respuestas de error: 400 si el parámetro diasSinSalida es inválido y 501
 * mientras el reporte de baja salida dependa de la historia INV-11.
 *
 * @author Islas López Isis Jezabel Equipo 1
 * @author González Saucedo Oscar Equipo 1
 *
 * Fecha creación: 26-11-2026
 * Fecha modificación: 26-11-2026
 */
@RestController
@RequestMapping("/api/inventario/reportes")
@RequiredArgsConstructor
public class ReporteControlador {

    private final ReporteServicio reporteServicio;

    /**
     * Consulta el listado general de artículos activos del inventario.
     *
     * @return lista de artículos activos, con HTTP 200.
     * @author Islas López Isis Jezabel Equipo 1
     * @author González Saucedo Oscar Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 26-11-2026
     * Fecha modificación: 26-11-2026
     */
    @GetMapping("/general")
    public List<ArticuloRespuestaDto> listarInventarioGeneral() {
        return reporteServicio.listarInventarioGeneral();
    }

    /**
     * Consulta el reporte de artículos activos ordenados por existencias de
     * mayor a menor.
     *
     * @return lista de artículos ordenados descendentemente por existencias, con HTTP 200.
     * @author Islas López Isis Jezabel Equipo 1
     * @author González Saucedo Oscar Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 26-11-2026
     * Fecha modificación: 26-11-2026
     */
    @GetMapping("/existencias")
    public List<ArticuloRespuestaDto> listarArticulosPorExistencias() {
        return reporteServicio.listarArticulosPorExistencias();
    }

    /**
     * Consulta el reporte de artículos activos con existencias iguales o
     * inferiores a su stock mínimo, ordenados de menor a mayor.
     *
     * @return lista de artículos con bajo stock, con HTTP 200.
     * @author Islas López Isis Jezabel Equipo 1
     * @author González Saucedo Oscar Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 26-11-2026
     * Fecha modificación: 26-11-2026
     */
    @GetMapping("/bajo-stock")
    public List<ArticuloRespuestaDto> listarArticulosBajoStock() {
        return reporteServicio.listarArticulosBajoStock();
    }

    /**
     * Calcula el costo total acumulado del inventario activo.
     *
     * @return DTO con el costo total y la fecha de consulta (GMT-6), con HTTP 200.
     * @author Islas López Isis Jezabel Equipo 1
     * @author González Saucedo Oscar Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 26-11-2026
     * Fecha modificación: 26-11-2026
     */
    @GetMapping("/costo-total")
    public CostoTotalInventarioDto calcularCostoTotalInventario() {
        return reporteServicio.calcularCostoTotalInventario();
    }

    /**
     * Consulta los artículos con baja salida a partir del umbral de días
     * especificado. Pendiente de completarse cuando se implemente INV-11.
     *
     * @param diasSinSalida número mínimo de días sin movimientos de salida.
     * @return lista de artículos con baja salida una vez implementada INV-11.
     * @author Islas López Isis Jezabel Equipo 1
     * @author González Saucedo Oscar Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 26-11-2026
     * Fecha modificación: 26-11-2026
     */
    @GetMapping("/baja-salida")
    public List<ArticuloRespuestaDto> consultarArticulosBajaSalida(@RequestParam int diasSinSalida) {
        return reporteServicio.consultarArticulosBajaSalida(diasSinSalida);
    }
}
