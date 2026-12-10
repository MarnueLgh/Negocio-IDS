package mx.unam.fca.scvi.inventario.aplicacion;

import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import mx.unam.fca.scvi.inventario.aplicacion.dto.ArticuloRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.CostoTotalInventarioDto;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.ReglaNegocioInventarioExcepcion;
import mx.unam.fca.scvi.inventario.dominio.TipoAjuste;
import mx.unam.fca.scvi.inventario.infraestructura.IArticuloRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

/**
 * Lógica de negocio para la consulta de reportes del subsistema de Inventario
 * (historia INV-13).
 * Responsabilidad principal: consultar y consolidar los reportes operativos de
 * inventario a partir de IArticuloRepositorio sin exponer entidades JPA.
 * Reglas de negocio: los reportes operativos contemplan únicamente artículos
 * activos (coherente con la baja lógica de INV-05); el costo total devuelve
 * cero cuando no hay registros; la baja salida se mide con los ajustes de
 * tipo DECREMENTO de INV-11.
 *
 * @author Islas López Isis Jezabel Equipo 1
 * @author González Saucedo Oscar Equipo 1
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 23-11-2026
 * Fecha modificación: 26-11-2026
 */
@Service
@RequiredArgsConstructor
@Log4j2
@Transactional(readOnly = true)
public class ReporteServicio {

    private static final ZoneId ZONA_HORARIA_MEXICO = ZoneId.of("America/Mexico_City");

    private final IArticuloRepositorio articuloRepositorio;

    /**
     * Lista todos los artículos activos registrados en el inventario para el
     * reporte general (INV-13).
     *
     * @return lista de DTOs de artículos activos; vacía si no hay registros.
     * @author Islas López Isis Jezabel Equipo 1
     * @author González Saucedo Oscar Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 23-11-2026
     * Fecha modificación: 26-11-2026
     */
    public List<ArticuloRespuestaDto> listarInventarioGeneral() {
        List<ArticuloRespuestaDto> reporte = articuloRepositorio.findByActivoTrue().stream()
                .map(ArticuloRespuestaDto::crearDesdeEntidad)
                .toList();
        log.info("Reporte general de inventario consultado con {} artículos activos", reporte.size());
        return reporte;
    }

    /**
     * Lista los artículos activos ordenados por existencias de mayor a menor
     * para el reporte de existencias (INV-13).
     *
     * @return lista de artículos ordenados descendentemente por existencias.
     * @author Islas López Isis Jezabel Equipo 1
     * @author González Saucedo Oscar Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 23-11-2026
     * Fecha modificación: 26-11-2026
     */
    public List<ArticuloRespuestaDto> listarArticulosPorExistencias() {
        List<ArticuloRespuestaDto> reporte = articuloRepositorio.findByActivoTrueOrderByExistenciasDesc().stream()
                .map(ArticuloRespuestaDto::crearDesdeEntidad)
                .toList();
        log.info("Reporte de existencias consultado con {} artículos", reporte.size());
        return reporte;
    }

    /**
     * Lista los artículos activos con existencias iguales o por debajo de su
     * existencia mínima, ordenados de menor a mayor (INV-13).
     *
     * @return lista de artículos con bajo stock ordenados ascendentemente por
     *         existencias.
     * @author Islas López Isis Jezabel Equipo 1
     * @author González Saucedo Oscar Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 23-11-2026
     * Fecha modificación: 26-11-2026
     */
    public List<ArticuloRespuestaDto> listarArticulosBajoStock() {
        List<ArticuloRespuestaDto> reporte = articuloRepositorio.listarArticulosBajoStock().stream()
                .map(ArticuloRespuestaDto::crearDesdeEntidad)
                .toList();
        log.info("Reporte de bajo stock consultado con {} artículos", reporte.size());
        return reporte;
    }

    /**
     * Calcula el costo total acumulado del inventario activo (costo por
     * existencias de cada artículo) y adjunta la fecha y hora de consulta en
     * horario de la Ciudad de México (GMT-6).
     *
     * @return DTO con el costo total acumulado (0.0 si no hay registros) y la
     *         marca de tiempo de la consulta.
     * @author Islas López Isis Jezabel Equipo 1
     * @author González Saucedo Oscar Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 23-11-2026
     * Fecha modificación: 26-11-2026
     */
    public CostoTotalInventarioDto calcularCostoTotalInventario() {
        Double total = articuloRepositorio.calcularCostoTotalInventario();
        double costoTotal = total != null ? total : 0.0;
        log.info("Costo total del inventario calculado: {}", costoTotal);
        return CostoTotalInventarioDto.builder()
                .costoTotal(costoTotal)
                .fechaConsulta(LocalDateTime.now(ZONA_HORARIA_MEXICO))
                .build();
    }

    /**
     * Lista los artículos activos sin ninguna salida (ajuste DECREMENTO de
     * INV-11) en los últimos diasSinSalida días, ordenados por nombre.
     *
     * @param diasSinSalida número mínimo de días sin movimientos de salida;
     * debe ser mayor que cero.
     * @return artículos con baja salida.
     * @throws ReglaNegocioInventarioExcepcion si diasSinSalida es menor o igual
     *  a cero.
     * @author Islas López Isis Jezabel Equipo 1
     * @author González Saucedo Oscar Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 23-11-2026
     * Fecha modificación: 26-11-2026
     */
    public List<ArticuloRespuestaDto> consultarArticulosBajaSalida(int diasSinSalida) {
        if (diasSinSalida <= 0) {
            throw new ReglaNegocioInventarioExcepcion(
                    "El umbral de días sin salida debe ser mayor que cero");
        }
        LocalDate desde = LocalDate.now(ZONA_HORARIA_MEXICO).minusDays(diasSinSalida);
        List<ArticuloRespuestaDto> reporte = articuloRepositorio
                .listarArticulosSinSalidaDesde(desde, TipoAjuste.DECREMENTO).stream()
                .map(ArticuloRespuestaDto::crearDesdeEntidad)
                .toList();
        log.info("Reporte de baja salida ({} días) consultado con {} artículos", diasSinSalida, reporte.size());
        return reporte;
    }
}
