package mx.unam.fca.scvi.inventario.aplicacion;

import mx.unam.fca.scvi.inventario.dominio.Ubicacion;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import mx.unam.fca.scvi.inventario.aplicacion.dto.AjusteRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.AjusteSolicitudDto;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.AjusteInvalidoExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.AjusteNoEncontradoExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.ArticuloNoEncontradoExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.BodegaNoEncontradaExcepcion;
import mx.unam.fca.scvi.inventario.dominio.AjusteInventario;
import mx.unam.fca.scvi.inventario.dominio.Articulo;
import mx.unam.fca.scvi.inventario.dominio.Bodega;
import mx.unam.fca.scvi.inventario.dominio.ExistenciaBajoMinimoEvento;
import mx.unam.fca.scvi.inventario.dominio.TipoAjuste;
import mx.unam.fca.scvi.inventario.infraestructura.IAjusteInventarioRepositorio;
import mx.unam.fca.scvi.inventario.infraestructura.IArticuloRepositorio;
import mx.unam.fca.scvi.inventario.infraestructura.IBodegaRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

/**
 * Lógica de negocio de los ajustes de existencias por discrepancia en bodega
 * (historia INV-11) del subsistema de Inventario.
 * Responsabilidad principal: validar el ajuste, actualizar atómicamente las
 * existencias del artículo en la tabla Articulo y registrar el movimiento
 * auditable en AjusteInventario dentro de una misma transacción.
 * Reglas de negocio:
 * - Fecha, encargado, motivo, artículo, bodega, tipo y cantidad (> 0) son
 *    obligatorios.
 * - La fecha del ajuste no puede ser futura respecto al horario de la Ciudad
 *    de México.
 * - El artículo debe existir y estar activo; la bodega (ubicación) debe
 *    existir.
 * - Para DECREMENTO no se permiten existencias negativas; se valida contra el
 *    saldo actual y con descuento atómico en base de datos.
 * - Debido a que el esquema actual centraliza el stock en Articulo.existencias,
 *   el ajuste actualiza dicho saldo y deja trazabilidad de la bodega (y
 *   ubicación física opcional) en AjusteInventario.
 *
 * @author Islas López Isis Jezabel Equipo 1
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 01-12-2026
 *
 * Fecha modificación: 10-12-2026
 */
@Service
@RequiredArgsConstructor
@Log4j2
public class AjusteInventarioServicio {

    private static final ZoneId ZONA_HORARIA_MEXICO = ZoneId.of("America/Mexico_City");

    private final IAjusteInventarioRepositorio ajusteRepositorio;
    private final IArticuloRepositorio articuloRepositorio;
    private final IBodegaRepositorio bodegaRepositorio;
    private final ArticuloServicio articuloServicio;
    private final ApplicationEventPublisher publicadorEventos;
    private final ExistenciaUbicacionServicio existenciaUbicacionServicio;

    /**
     * Registra un ajuste de existencias por discrepancia y actualiza el stock
     * del artículo dentro de una sola transacción. Si alguna validación o
     * actualización falla, se revierte toda la operación.
     *
     * @param solicitud datos del ajuste previamente validados por
     *  AjusteSolicitudDto.
     * @return DTO con el movimiento auditable registrado y las banderas de
     *  alerta de stock.
     * @throws ArticuloNoEncontradoExcepcion si el artículo indicado no existe.
     * @throws BodegaNoEncontradaExcepcion si la bodega indicada no existe.
     * @throws AjusteInvalidoExcepcion si la fecha es futura, el artículo está
     *  inactivo o un decremento dejaría existencias negativas.
     *
     *  @author Islas López Isis Jezabel Equipo 1
     *  Fecha creación: 01-12-2026
     *  Fecha modificación: 06-12-2026
     */
    @Transactional
    public AjusteRespuestaDto registrarAjuste(AjusteSolicitudDto solicitud) {
        LocalDate hoyMexico = LocalDate.now(ZONA_HORARIA_MEXICO);
        if (solicitud.getFechaAjuste().isAfter(hoyMexico)) {
            throw new AjusteInvalidoExcepcion(
                    "La fecha de ajuste no puede ser futura respecto al horario de la Ciudad de México (GMT-6)");
        }

        Articulo articulo = articuloServicio.obtenerEntidadArticulo(solicitud.getArticuloId());
        if (!Boolean.TRUE.equals(articulo.getActivo())) {
            throw new AjusteInvalidoExcepcion(
                    "El artículo " + articulo.getArticuloId() + " está inactivo y no puede ajustar existencias");
        }

        Bodega bodega = bodegaRepositorio.findById(solicitud.getBodegaId())
                .orElseThrow(() -> new BodegaNoEncontradaExcepcion(
                        "No existe una bodega con id " + solicitud.getBodegaId()));

        int existenciasAnteriores = articulo.getExistencias();
        int existenciasPosteriores = aplicarAjusteEnStock(articulo.getArticuloId(), existenciasAnteriores,
                solicitud.getTipo(), solicitud.getCantidad());

        // INV-15: el ajuste también actualiza lo registrado en la bodega del ajuste.
        Ubicacion enBodega = new Ubicacion(bodega, null);
        if (solicitud.getTipo() == TipoAjuste.INCREMENTO) {
            existenciaUbicacionServicio.sumar(articulo, enBodega, solicitud.getCantidad());
        } else if (existenciaUbicacionServicio.descontarDisponible(articulo.getArticuloId(), enBodega,
                solicitud.getCantidad()) < solicitud.getCantidad()) {
            log.warn("La bodega {} no tenía registradas todas las unidades del artículo {} que se ajustaron",
                    bodega.getBodegaId(), articulo.getArticuloId());
        }

        AjusteInventario ajuste = AjusteInventario.builder()
                .articulo(articulo)
                .bodega(bodega)
                .tipo(solicitud.getTipo())
                .cantidad(solicitud.getCantidad())
                .existenciasAnteriores(existenciasAnteriores)
                .existenciasPosteriores(existenciasPosteriores)
                .fechaAjuste(solicitud.getFechaAjuste())
                .encargado(solicitud.getEncargado().trim())
                .motivo(solicitud.getMotivo().trim())
                .ubicacion(normalizarTextoOpcional(solicitud.getUbicacion()))
                .fechaRegistro(LocalDateTime.now(ZONA_HORARIA_MEXICO))
                .build();

        AjusteInventario ajusteGuardado = ajusteRepositorio.save(ajuste);
        AjusteRespuestaDto respuesta = AjusteRespuestaDto.crearDesdeEntidad(ajusteGuardado);

        if (respuesta.isExcedeMaximo()) {
            log.warn("El ajuste {} deja al artículo {} por encima de sus existencias máximas ({})",
                    ajusteGuardado.getAjusteId(), articulo.getArticuloId(), articulo.getExistenciasMaximas());
        }
        if (respuesta.isBajoStock()) {
            publicadorEventos.publishEvent(new ExistenciaBajoMinimoEvento(articulo.getArticuloId(),
                    articulo.getNombre(), existenciasPosteriores, articulo.getExistenciasMinimas(), "AJUSTE"));
        }

        log.info("Ajuste {} registrado: artículo {}, bodega {}, tipo {}, cantidad {}, existencias {} -> {}, "
                        + "encargado {}",
                ajusteGuardado.getAjusteId(), articulo.getArticuloId(), bodega.getBodegaId(),
                solicitud.getTipo(), solicitud.getCantidad(), existenciasAnteriores,
                existenciasPosteriores, ajusteGuardado.getEncargado());

        return respuesta;
    }

    /**
     * Lista todos los ajustes de inventario registrados, del más reciente al
     * más antiguo.
     *
     * @return lista de DTOs de ajustes auditables; vacía si no hay registros.
     *
     * @author Islas López Isis Jezabel Equipo 1
     * Fecha creación: 06-12-2026
     * Fecha modificación: 06-12-2026
     */
    @Transactional(readOnly = true)
    public List<AjusteRespuestaDto> listarAjustes() {
        return ajusteRepositorio.findAllByOrderByFechaAjusteDescAjusteIdDesc().stream()
                .map(AjusteRespuestaDto::crearDesdeEntidad)
                .toList();
    }

    /**
     * Consulta el detalle de un ajuste específico por su identificador.
     *
     * @param ajusteId identificador del ajuste.
     * @return DTO del ajuste encontrado.
     * @throws AjusteNoEncontradoExcepcion si no existe un ajuste con ese id.
     *
     * @author Islas López Isis Jezabel Equipo 1
     * Fecha creación: 06-12-2026
     * Fecha modificación: 06-12-2026
     */
    @Transactional(readOnly = true)
    public AjusteRespuestaDto obtenerAjuste(Long ajusteId) {
        AjusteInventario ajuste = ajusteRepositorio.findById(ajusteId)
                .orElseThrow(() -> new AjusteNoEncontradoExcepcion(
                        "No existe un ajuste con id " + ajusteId));
        return AjusteRespuestaDto.crearDesdeEntidad(ajuste);
    }

    /**
     * Lista el historial de ajustes realizados a un artículo específico.
     *
     * @param articuloId identificador del artículo consultado.
     * @return lista de ajustes del artículo ordenados del más reciente al más
     * antiguo.
     * @throws ArticuloNoEncontradoExcepcion si el artículo no existe.
     *
     * @author Islas López Isis Jezabel Equipo 1
     * Fecha creación: 06-12-2026
     * Fecha modificación: 06-12-2026
     */
    @Transactional(readOnly = true)
    public List<AjusteRespuestaDto> listarAjustesPorArticulo(Long articuloId) {
        articuloServicio.obtenerEntidadArticulo(articuloId);
        return ajusteRepositorio.findByArticuloArticuloIdOrderByFechaAjusteDescAjusteIdDesc(articuloId).stream()
                .map(AjusteRespuestaDto::crearDesdeEntidad)
                .toList();
    }

    /**
     * Aplica el incremento o decremento atómico sobre las existencias del
     * artículo y calcula el saldo resultante.
     *
     * @param articuloId identificador del artículo.
     * @param existenciasAnteriores saldo antes del ajuste.
     * @param tipo tipo de ajuste (INCREMENTO o DECREMENTO).
     * @param cantidad  unidades positivas del ajuste.
     * @return existencias resultantes después del ajuste.
     *
     * @author Islas López Isis Jezabel Equipo 1
     * Fecha creación: 06-12-2026
     * Fecha modificación: 06-12-2026
     */
    private int aplicarAjusteEnStock(Long articuloId, int existenciasAnteriores,
                                     TipoAjuste tipo, int cantidad) {
        if (tipo == TipoAjuste.INCREMENTO) {
            int filasActualizadas = articuloRepositorio.sumarExistencias(articuloId, cantidad);
            if (filasActualizadas == 0) {
                throw new ArticuloNoEncontradoExcepcion("No existe un artículo con id " + articuloId);
            }
            return existenciasAnteriores + cantidad;
        }

        if (existenciasAnteriores < cantidad) {
            throw new AjusteInvalidoExcepcion(
                    "El ajuste dejaría existencias negativas: existencias actuales "
                            + existenciasAnteriores + ", cantidad a descontar " + cantidad);
        }

        int filasActualizadas = articuloRepositorio.descontarExistencias(articuloId, cantidad);
        if (filasActualizadas == 0) {
            throw new AjusteInvalidoExcepcion(
                    "No fue posible descontar " + cantidad
                            + " unidades porque el inventario no puede quedar en negativo");
        }
        return existenciasAnteriores - cantidad;
    }

    /**
     * Elimina espacios extremos de un campo de texto opcional, devolviendo null
     * si el valor recibido es nulo o solo contiene espacios en blanco.
     *
     * @param texto cadena opcional recibida en la solicitud de ajuste.
     * @return cadena sin espacios extremos o null si estaba vacía.
     * @author Islas López Isis Jezabel Equipo 1
     *
     * Fecha creación: 01-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private String normalizarTextoOpcional(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        return texto.trim();
    }
}
