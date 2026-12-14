package mx.unam.fca.scvi.inventario.aplicacion;

import mx.unam.fca.scvi.inventario.dominio.Ubicacion;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import mx.unam.fca.scvi.inventario.aplicacion.dto.RecepcionRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.RecepcionSolicitudDto;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.ArticuloNoEncontradoExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.BodegaNoEncontradaExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.RecepcionInvalidaExcepcion;
import mx.unam.fca.scvi.inventario.dominio.Almacen;
import mx.unam.fca.scvi.inventario.dominio.Articulo;
import mx.unam.fca.scvi.inventario.dominio.Bodega;
import mx.unam.fca.scvi.inventario.dominio.EstadoMercancia;
import mx.unam.fca.scvi.inventario.dominio.HistorialPrecioCosto;
import mx.unam.fca.scvi.inventario.dominio.Recepcion;
import mx.unam.fca.scvi.inventario.dominio.TipoArticulo;
import mx.unam.fca.scvi.inventario.infraestructura.IArticuloRepositorio;
import mx.unam.fca.scvi.inventario.infraestructura.IBodegaRepositorio;
import mx.unam.fca.scvi.inventario.infraestructura.IRecepcionRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/**
 * Lógica de negocio de la llegada de mercancía (INV-07) y actualización de
 * costo por restock (INV-08) del subsistema de Inventario.
 * Responsabilidad principal: registrar recepciones en la tabla Recepcion,
 * actualizar las existencias del artículo y, cuando llega mercancía en estado
 * BUENO con un costo unitario distinto al actual, actualizar el costo del
 * artículo y registrar el cambio en HistorialPrecioCosto dentro de una misma
 * transacción.
 * Reglas de negocio: el artículo debe existir y estar activo; la bodega
 * destino debe existir; la fecha de recepción no puede ser futura en horario
 * de la Ciudad de México (GMT-6); un artículo perecedero exige lote y una
 * fecha de caducidad posterior a la fecha de recepción; solo la mercancía en
 * estado BUENO suma a las existencias y puede actualizar el costo por restock.
 * La mercancía entra siempre a una bodega porque Recepcion solo se relaciona
 * con Bodega, nunca con Almacen.
 *
 * @author Olvera Ramírez Anuar Manuel Equipo 3
 * @author González Saucedo Oscar Equipo 1
 * @author Islas López Isis Jezabel Equipo 1
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 09-11-2026
 *
 * Fecha modificación: 10-12-2026
 */
@Service
@RequiredArgsConstructor
@Log4j2
public class RecepcionServicio {

    private static final ZoneId ZONA_HORARIA_MEXICO = ZoneId.of("America/Mexico_City");

    private final IRecepcionRepositorio recepcionRepositorio;
    private final IBodegaRepositorio bodegaRepositorio;
    private final IArticuloRepositorio articuloRepositorio;
    private final ArticuloServicio articuloServicio;
    private final ExistenciaUbicacionServicio existenciaUbicacionServicio;

    /**
     * Registra la llegada de mercancía a una bodega. Guarda la recepción en la
     * tabla Recepcion y, si el estado es BUENO, suma la cantidad a las
     * existencias del artículo en la tabla Articulo. Ambas operaciones forman
     * una sola transacción: si algo falla no se guarda ninguna.
     * Para artículos no perecederos se descartan el lote y la fecha de
     * caducidad recibidos. Si las existencias resultantes superan las
     * existencias máximas, la recepción se registra igual (la mercancía ya
     * está en bodega), se deja una advertencia en la bitácora y la respuesta
     * lo indica en excedeMaximo.
     *
     * @param solicitud datos de la recepción, ya validados por
     *                  RecepcionSolicitudDto.
     * @return recepción guardada, con el recepcionId generado.
     * @throws ArticuloNoEncontradoExcepcion si el artículo no existe.
     * @throws BodegaNoEncontradaExcepcion si la bodega destino no existe.
     * @throws RecepcionInvalidaExcepcion si la fecha de recepción es futura
     * en horario GMT-6, si el artículo está inactivo o si, siendo perecedero,
     * falta el lote o la caducidad no es posterior a la fecha de recepción.
     * @author Olvera Ramírez Anuar Manuel Equipo 3
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 09-11-2026
     * Fecha modificación: 26-11-2026
     */
    @Transactional
    public RecepcionRespuestaDto registrarRecepcion(RecepcionSolicitudDto solicitud) {
        if (solicitud.getFechaRecepcion().isAfter(LocalDate.now(ZONA_HORARIA_MEXICO))) {
            throw new RecepcionInvalidaExcepcion(
                    "La fecha de recepción no puede ser futura respecto al horario de la Ciudad de México (GMT-6)");
        }

        Articulo articulo = articuloServicio.obtenerEntidadArticulo(solicitud.getArticuloId());
        if (!Boolean.TRUE.equals(articulo.getActivo())) {
            throw new RecepcionInvalidaExcepcion(
                    "El artículo " + articulo.getArticuloId() + " está inactivo y no puede recibir mercancía");
        }

        Bodega bodega = bodegaRepositorio.findById(solicitud.getBodegaId())
                .orElseThrow(() -> new BodegaNoEncontradaExcepcion(
                        "No existe una bodega con id " + solicitud.getBodegaId()));

        boolean perecedero = articulo.getTipo() == TipoArticulo.PERECEDERO;
        if (perecedero) {
            validarLoteYCaducidad(solicitud);
        }

        Recepcion recepcion = Recepcion.builder()
                .articulo(articulo)
                .bodega(bodega)
                .cantidad(solicitud.getCantidad())
                .fechaRecepcion(solicitud.getFechaRecepcion())
                .ubicacion(solicitud.getUbicacion().trim())
                .estado(solicitud.getEstado())
                .lote(perecedero ? solicitud.getLote().trim() : null)
                .fechaCaducidad(perecedero ? solicitud.getFechaCaducidad() : null)
                .costoUnitario(solicitud.getCostoUnitario())
                .build();
        Recepcion recepcionGuardada = recepcionRepositorio.save(recepcion);

        boolean excedeMaximo = false;
        boolean costoActualizado = false;
        if (solicitud.getEstado() == EstadoMercancia.BUENO) {
            articuloRepositorio.sumarExistencias(articulo.getArticuloId(), solicitud.getCantidad());
            // INV-09: la mercancía queda físicamente en la bodega que la recibió.
            existenciaUbicacionServicio.sumar(articulo, new Ubicacion(bodega, null), solicitud.getCantidad());
            excedeMaximo = articulo.getExistencias() + solicitud.getCantidad() > articulo.getExistenciasMaximas();
            if (excedeMaximo) {
                log.warn("La recepción {} deja al artículo {} por encima de sus existencias máximas ({})",
                        recepcionGuardada.getRecepcionId(), articulo.getArticuloId(),
                        articulo.getExistenciasMaximas());
            }
            if (solicitud.getCostoUnitario() != null) {
                costoActualizado = articuloServicio.actualizarCostoPorRestock(
                        articulo, recepcionGuardada, solicitud.getCostoUnitario());
            }
        }

        log.info("Recepción {} registrada: artículo {}, bodega {}, cantidad {}, estado {}, costoActualizado {}",
                recepcionGuardada.getRecepcionId(), articulo.getArticuloId(), bodega.getBodegaId(),
                solicitud.getCantidad(), solicitud.getEstado(), costoActualizado);
        return convertirARespuesta(recepcionGuardada, excedeMaximo, costoActualizado);
    }

    /**
     * Lista todas las recepciones de la tabla Recepcion con los datos básicos
     * de su artículo y su bodega.
     *
     * @return lista de recepciones; vacía si no hay ninguna. En la lista
     *         excedeMaximo y costoActualizado son false porque solo aplican al
     *         momento del registro.
     * @author Olvera Ramírez Anuar Manuel Equipo 3
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 09-11-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Transactional(readOnly = true)
    public List<RecepcionRespuestaDto> listarRecepciones() {
        return recepcionRepositorio.findAll().stream()
                .map(recepcion -> convertirARespuesta(recepcion, false, false))
                .toList();
    }

    /**
     * Aplica la regla de artículos perecederos: el lote es obligatorio y la
     * fecha de caducidad debe existir y ser posterior a la fecha de recepción
     * (no se recibe mercancía caducada).
     *
     * @param solicitud datos de la recepción de un artículo perecedero.
     * @throws RecepcionInvalidaExcepcion si falta el lote o la caducidad, o si
     *  la caducidad no es posterior a la fecha de recepción.
     * @author Olvera Ramírez Anuar Manuel Equipo 3
     *
     * Fecha creación: 09-11-2026
     * Fecha modificación: 09-11-2026
     */
    private void validarLoteYCaducidad(RecepcionSolicitudDto solicitud) {
        if (solicitud.getLote() == null || solicitud.getLote().isBlank()) {
            throw new RecepcionInvalidaExcepcion("El lote es obligatorio para artículos perecederos");
        }
        if (solicitud.getFechaCaducidad() == null) {
            throw new RecepcionInvalidaExcepcion("La fecha de caducidad es obligatoria para artículos perecederos");
        }
        if (!solicitud.getFechaCaducidad().isAfter(solicitud.getFechaRecepcion())) {
            throw new RecepcionInvalidaExcepcion(
                    "La fecha de caducidad debe ser posterior a la fecha de recepción");
        }
    }

    /**
     * Convierte una entidad Recepcion en el DTO que devuelve la API. Debe
     * llamarse dentro de una transacción porque lee las relaciones LAZY con
     * Articulo y Bodega.
     *
     * @param recepcion        recepción que se desea convertir.
     * @param excedeMaximo     si la recepción dejó las existencias por encima
     *                         del máximo del artículo.
     * @param costoActualizado si el restock actualizó automáticamente el costo
     *                         del artículo (INV-08).
     * @return DTO con los datos de la recepción, su artículo y su bodega.
     * @author Olvera Ramírez Anuar Manuel Equipo 3
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 09-11-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private RecepcionRespuestaDto convertirARespuesta(
            Recepcion recepcion, boolean excedeMaximo, boolean costoActualizado) {
        return RecepcionRespuestaDto.builder()
                .recepcionId(recepcion.getRecepcionId())
                .articuloId(recepcion.getArticulo().getArticuloId())
                .nombreArticulo(recepcion.getArticulo().getNombre())
                .bodegaId(recepcion.getBodega().getBodegaId())
                .nombreBodega(recepcion.getBodega().getNombre())
                .cantidad(recepcion.getCantidad())
                .fechaRecepcion(recepcion.getFechaRecepcion())
                .ubicacion(recepcion.getUbicacion())
                .estado(recepcion.getEstado())
                .lote(recepcion.getLote())
                .fechaCaducidad(recepcion.getFechaCaducidad())
                .costoUnitario(recepcion.getCostoUnitario())
                .costoActualizado(costoActualizado)
                .excedeMaximo(excedeMaximo)
                .build();
    }
}
