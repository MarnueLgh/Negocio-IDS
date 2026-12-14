package mx.unam.fca.scvi.inventario.aplicacion;

import java.time.LocalDate;
import mx.unam.fca.scvi.inventario.aplicacion.dto.ArticuloBajaSolicitudDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import mx.unam.fca.scvi.inventario.aplicacion.dto.ArticuloPrecioCostoSolicitudDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.ArticuloRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.ArticuloSolicitudDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.HistorialPrecioCostoRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.ArticuloNoEncontradoExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.CodigoBarrasDuplicadoExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.RecepcionInvalidaExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.ReglaNegocioInventarioExcepcion;
import mx.unam.fca.scvi.inventario.dominio.Articulo;
import mx.unam.fca.scvi.inventario.dominio.HistorialPrecioCosto;
import mx.unam.fca.scvi.inventario.dominio.OrigenCambioPrecioCosto;
import mx.unam.fca.scvi.inventario.dominio.Recepcion;
import mx.unam.fca.scvi.inventario.dominio.TipoArticulo;
import mx.unam.fca.scvi.inventario.infraestructura.IArticuloRepositorio;
import mx.unam.fca.scvi.inventario.infraestructura.IHistorialPrecioCostoRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

/**
 * Lógica de negocio del catálogo de artículos del subsistema de Inventario
 * (historias INV-04, INV-06 e INV-08).
 * Responsabilidad principal: registrar y consultar artículos en la tabla
 * Articulo mediante IArticuloRepositorio, así como gestionar las
 * modificaciones de precio y costo dejando trazabilidad en
 * HistorialPrecioCosto mediante IHistorialPrecioCostoRepositorio.
 * Reglas de negocio: el código de barras no se repite; los textos se
 * normalizan eliminando espacios extremos; solo los artículos perecederos
 * conservan fecha de caducidad; todo cambio de precio o costo exige motivo y
 * guarda historial; las existencias nunca se editan directamente en el
 * catálogo (solo vía recepciones de INV-07 o ajustes de INV-11).
 *
 * @author Olvera Ramírez Anuar Manuel Equipo 3
 * @author González Saucedo Oscar Equipo 1
 * @author Islas López Isis Jezabel Equipo 1
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 09-11-2026
 *
 * Fecha modificación: 08-12-2026
 */
@Service
@RequiredArgsConstructor
@Log4j2
public class ArticuloServicio {

    private static final ZoneId ZONA_HORARIA_MEXICO = ZoneId.of("America/Mexico_City");

    private final IArticuloRepositorio articuloRepositorio;
    private final IHistorialPrecioCostoRepositorio historialPrecioCostoRepositorio;

    /**
     * Registra un artículo nuevo en la tabla Articulo a partir de datos ya
     * validados por ArticuloSolicitudDto. Si el artículo no es perecedero se
     * descarta la fecha de caducidad recibida.
     *
     * @param solicitud datos del artículo que se desea registrar.
     * @return DTO del artículo guardado, con el articuloId generado por la
     *         base de datos.
     * @throws CodigoBarrasDuplicadoExcepcion si ya existe un artículo con el
     *                                        mismo código de barras.
     * @author Olvera Ramírez Anuar Manuel Equipo 3
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 09-11-2026
     *
     * Fecha modificación: 26-11-2026
     */
    @Transactional
    public ArticuloRespuestaDto registrarArticulo(ArticuloSolicitudDto solicitud) {
        String codigoBarrasNormalizado = solicitud.getCodigoBarras().trim();
        if (articuloRepositorio.existsByCodigoBarras(codigoBarrasNormalizado)) {
            throw new CodigoBarrasDuplicadoExcepcion(
                    "Ya existe un artículo con el código de barras " + codigoBarrasNormalizado);
        }

        Articulo articulo = Articulo.builder()
                .nombre(solicitud.getNombre().trim())
                .descripcion(normalizarTextoOpcional(solicitud.getDescripcion()))
                .codigoBarras(codigoBarrasNormalizado)
                .marca(solicitud.getMarca().trim())
                .proveedor(solicitud.getProveedor().trim())
                .unidadMedida(solicitud.getUnidadMedida().trim())
                .tamanio(normalizarTextoOpcional(solicitud.getTamanio()))
                .existencias(solicitud.getExistencias())
                .existenciasMinimas(solicitud.getExistenciasMinimas())
                .existenciasMaximas(solicitud.getExistenciasMaximas())
                .precio(solicitud.getPrecio())
                .costo(solicitud.getCosto())
                .tipo(solicitud.getTipo())
                .fechaCaducidad(solicitud.getTipo() == TipoArticulo.PERECEDERO
                        ? solicitud.getFechaCaducidad() : null)
                .build();

        Articulo articuloGuardado = articuloRepositorio.save(articulo);
        log.info("Artículo registrado con id {} y código de barras {}",
                articuloGuardado.getArticuloId(), articuloGuardado.getCodigoBarras());
        return ArticuloRespuestaDto.crearDesdeEntidad(articuloGuardado);
    }

    /**
     * Lista todos los artículos registrados en la tabla Articulo.
     *
     * @return lista de DTOs de artículos; vacía si no hay ninguno.
     * @author Olvera Ramírez Anuar Manuel Equipo 3
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 09-11-2026
     *
     * Fecha modificación: 26-11-2026
     */
    @Transactional(readOnly = true)
    public List<ArticuloRespuestaDto> listarArticulos() {
        return articuloRepositorio.findAll().stream()
                .map(ArticuloRespuestaDto::crearDesdeEntidad)
                .toList();
    }

    /**
     * Obtiene el DTO de un artículo por su identificador único para la API.
     *
     * @param articuloId identificador del artículo.
     * @return DTO del artículo encontrado.
     * @throws ArticuloNoEncontradoExcepcion si no existe un artículo con ese
     *                                       identificador.
     * @author Olvera Ramírez Anuar Manuel Equipo 3
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 09-11-2026
     *
     * Fecha modificación: 26-11-2026
     */
    @Transactional(readOnly = true)
    public ArticuloRespuestaDto obtenerArticulo(Long articuloId) {
        return ArticuloRespuestaDto.crearDesdeEntidad(obtenerEntidadArticulo(articuloId));
    }

    /**
     * Modifica el precio y/o el costo de un artículo activo dejando registro
     * obligatorio del motivo en HistorialPrecioCosto dentro de una sola
     * transacción (historia INV-06). Nunca modifica las existencias del
     * artículo.
     *
     * @param articuloId identificador único del artículo a modificar.
     * @param solicitud  nuevos valores de precio/costo y motivo obligatorio.
     * @return DTO del artículo con los montos actualizados.
     * @throws ArticuloNoEncontradoExcepcion   si el artículo no existe.
     * @throws ReglaNegocioInventarioExcepcion si el artículo está inactivo o si
     *                                         los montos enviados no cambian
     *                                         respecto a los actuales.
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Transactional
    public ArticuloRespuestaDto actualizarPrecioCosto(
            Long articuloId, ArticuloPrecioCostoSolicitudDto solicitud) {
        Articulo articulo = obtenerEntidadArticulo(articuloId);
        if (!Boolean.TRUE.equals(articulo.getActivo())) {
            throw new ReglaNegocioInventarioExcepcion(
                    "El artículo " + articuloId + " está inactivo y no se puede modificar");
        }

        Double precioAnterior = articulo.getPrecio();
        Double costoAnterior = articulo.getCosto();
        Double precioNuevo = solicitud.getPrecio() != null ? solicitud.getPrecio() : precioAnterior;
        Double costoNuevo = solicitud.getCosto() != null ? solicitud.getCosto() : costoAnterior;

        if (sonMontosIguales(precioAnterior, precioNuevo) && sonMontosIguales(costoAnterior, costoNuevo)) {
            throw new ReglaNegocioInventarioExcepcion(
                    "El precio y el costo indicados son iguales a los actuales; no hay cambios por registrar");
        }

        articuloRepositorio.actualizarPrecioYCosto(articuloId, precioNuevo, costoNuevo);

        HistorialPrecioCosto historial = HistorialPrecioCosto.builder()
                .articulo(articulo)
                .recepcion(null)
                .precioAnterior(precioAnterior)
                .precioNuevo(precioNuevo)
                .costoAnterior(costoAnterior)
                .costoNuevo(costoNuevo)
                .origen(OrigenCambioPrecioCosto.MANUAL)
                .motivo(solicitud.getMotivo().trim())
                .fechaCambio(LocalDateTime.now(ZONA_HORARIA_MEXICO))
                .build();
        historialPrecioCostoRepositorio.save(historial);

        articulo.setPrecio(precioNuevo);
        articulo.setCosto(costoNuevo);
        log.info("Precio/costo actualizado en artículo {}: precio {} -> {}, costo {} -> {}, motivo: {}",
                articuloId, precioAnterior, precioNuevo, costoAnterior, costoNuevo, historial.getMotivo());
        return ArticuloRespuestaDto.crearDesdeEntidad(articulo);
    }

    /**
     * Lista el historial de cambios de precio y costo (manuales de INV-06 y
     * automáticos por restock de INV-08) de un artículo específico, del más
     * reciente al más antiguo. Permite consultar el historial incluso si el
     * artículo fue dado de baja (regla de INV-05).
     *
     * @param articuloId identificador único del artículo consultado.
     * @return lista de registros históricos del artículo; vacía si aún no tiene
     *         cambios registrados.
     * @throws ArticuloNoEncontradoExcepcion si no existe un artículo con ese
     *                                       identificador.
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Transactional(readOnly = true)
    public List<HistorialPrecioCostoRespuestaDto> listarHistorialPrecioCosto(Long articuloId) {
        obtenerEntidadArticulo(articuloId);
        return historialPrecioCostoRepositorio
                .findByArticuloArticuloIdOrderByFechaCambioDescHistorialPrecioCostoIdDesc(articuloId)
                .stream()
                .map(HistorialPrecioCostoRespuestaDto::crearDesdeEntidad)
                .toList();
    }

    /**
     * Actualiza automáticamente el costo de un artículo cuando llega mercancía
     * en una recepción (INV-07) con un costo distinto al actual y registra el
     * cambio en HistorialPrecioCosto con origen RESTOCK (historia INV-08).
     * Participa en la transacción abierta por RecepcionServicio.
     *
     * @param articulo   entidad Articulo que recibió mercancía.
     * @param recepcion  entidad Recepcion ya persistida que origina el cambio.
     * @param nuevoCosto costo unitario de compra recibido en el restock; si es
     *                   nulo o igual al costo actual no realiza cambios.
     * @return true si el costo cambió y se guardó el registro en el historial;
     *         false si no se proporcionó costo o era igual al actual.
     * @throws RecepcionInvalidaExcepcion si nuevoCosto es negativo.
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Transactional
    public boolean actualizarCostoPorRestock(Articulo articulo, Recepcion recepcion, Double nuevoCosto) {
        if (nuevoCosto == null) {
            return false;
        }
        if (nuevoCosto < 0) {
            throw new RecepcionInvalidaExcepcion("El costo unitario no puede ser negativo");
        }

        Double costoAnterior = articulo.getCosto();
        if (sonMontosIguales(costoAnterior, nuevoCosto)) {
            return false;
        }

        articuloRepositorio.actualizarCosto(articulo.getArticuloId(), nuevoCosto);

        String motivoRestock = "Actualización automática de costo por restock en recepción #"
                + recepcion.getRecepcionId();
        HistorialPrecioCosto historial = HistorialPrecioCosto.builder()
                .articulo(articulo)
                .recepcion(recepcion)
                .precioAnterior(articulo.getPrecio())
                .precioNuevo(articulo.getPrecio())
                .costoAnterior(costoAnterior)
                .costoNuevo(nuevoCosto)
                .origen(OrigenCambioPrecioCosto.RESTOCK)
                .motivo(motivoRestock)
                .fechaCambio(LocalDateTime.now(ZONA_HORARIA_MEXICO))
                .build();
        historialPrecioCostoRepositorio.save(historial);

        log.info("Costo actualizado por restock en artículo {} (recepción {}): {} -> {}",
                articulo.getArticuloId(), recepcion.getRecepcionId(), costoAnterior, nuevoCosto);
        return true;
    }

    /**
     * Obtiene la entidad JPA Articulo por su identificador. Los servicios
     * internos del subsistema (como RecepcionServicio y
     * AjusteInventarioServicio) la utilizan para validar existencia y
     * establecer relaciones JPA sin exponerla en la API.
     *
     * @param articuloId identificador del artículo.
     * @return entidad Articulo encontrada.
     * @throws ArticuloNoEncontradoExcepcion si no existe un artículo con ese
     *                                       identificador.
     * @author Olvera Ramírez Anuar Manuel Equipo 3
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 09-11-2026
     *
     * Fecha modificación: 26-11-2026
     */
    @Transactional(readOnly = true)
    public Articulo obtenerEntidadArticulo(Long articuloId) {
        return articuloRepositorio.findById(articuloId)
                .orElseThrow(() -> new ArticuloNoEncontradoExcepcion(
                        "No existe un artículo con id " + articuloId));
    }

    /**
     * Compara dos valores monetarios Double manejando posibles nulos de forma
     * segura.
     *
     * @param montoA primer valor monetario.
     * @param montoB segundo valor monetario.
     * @return true si ambos montos representan exactamente el mismo valor.
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private boolean sonMontosIguales(Double montoA, Double montoB) {
        if (montoA == null && montoB == null) {
            return true;
        }
        if (montoA == null || montoB == null) {
            return false;
        }
        return Double.compare(montoA, montoB) == 0;
    }

    /**
     * Elimina espacios extremos de un campo de texto opcional, devolviendo null
     * si el valor recibido es nulo o solo contiene espacios en blanco.
     *
     * @param texto cadena opcional recibida desde la solicitud.
     * @return cadena sin espacios extremos o null si estaba vacía.
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 26-11-2026
     *
     * Fecha modificación: 26-11-2026
     */
    private String normalizarTextoOpcional(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        return texto.trim();
    }

    /**
     * Da de baja un artículo de forma lógica (INV-05): cambia activo a false
     * y guarda el motivo y la fecha. Nunca se borra el registro, así que sus
     * recepciones, ajustes e historial de precios siguen consultables. Un
     * artículo inactivo ya no admite recepciones (INV-07), ajustes (INV-11)
     * ni ventas por InventarioAPI.
     *
     * @param articuloId identificador del artículo.
     * @param solicitud  motivo de la baja.
     * @return DTO del artículo ya inactivo.
     * @throws ArticuloNoEncontradoExcepcion   si el artículo no existe.
     * @throws ReglaNegocioInventarioExcepcion si el artículo ya estaba dado de baja.
     * @author Islas López Isis Jezabel Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    @Transactional
    public ArticuloRespuestaDto darDeBajaArticulo(Long articuloId, ArticuloBajaSolicitudDto solicitud) {
        Articulo articulo = obtenerEntidadArticulo(articuloId);
        if (!Boolean.TRUE.equals(articulo.getActivo())) {
            throw new ReglaNegocioInventarioExcepcion(
                    "El artículo " + articuloId + " ya estaba dado de baja");
        }
        articulo.setActivo(false);
        articulo.setMotivoBaja(solicitud.getMotivo().trim());
        articulo.setFechaBaja(LocalDateTime.now(ZONA_HORARIA_MEXICO));
        Articulo guardado = articuloRepositorio.save(articulo);
        log.info("Artículo {} dado de baja. Motivo: {}", articuloId, guardado.getMotivoBaja());
        return ArticuloRespuestaDto.crearDesdeEntidad(guardado);
    }

    /**
     * Consulta de inventario con filtros (INV-12): por ID, nombre, proveedor,
     * marca o próximos a caducar. Todos los filtros son opcionales y se pueden
     * combinar; sin filtros regresa todos los artículos activos. Cada
     * resultado incluye sus existencias actuales y la marca proximoACaducar.
     *
     * @param articuloId    ID exacto del artículo, opcional.
     * @param nombre        parte del nombre, opcional.
     * @param proveedor     parte del proveedor, opcional.
     * @param marca         parte de la marca, opcional.
     * @param diasCaducidad si viene, solo perecederos que caducan en esos días.
     * @return lista de artículos; vacía si nada coincide (no es error).
     * @throws ReglaNegocioInventarioExcepcion si diasCaducidad es menor que cero.
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    @Transactional(readOnly = true)
    public List<ArticuloRespuestaDto> consultarArticulos(Long articuloId, String nombre, String proveedor,
                                                         String marca, Integer diasCaducidad) {
        if (diasCaducidad != null && diasCaducidad < 0) {
            throw new ReglaNegocioInventarioExcepcion("Los días para caducar no pueden ser negativos");
        }
        LocalDate limite = diasCaducidad == null ? null
                : LocalDate.now(ZONA_HORARIA_MEXICO).plusDays(diasCaducidad);
        return articuloRepositorio.consultarArticulos(articuloId, textoFiltro(nombre), textoFiltro(proveedor),
                        textoFiltro(marca), limite).stream()
                .map(ArticuloRespuestaDto::crearDesdeEntidad)
                .toList();
    }

    /**
     * Convierte un filtro opcional en texto para LIKE: null o vacío no filtra.
     *
     * @param valor texto recibido.
     * @return texto sin espacios extremos o cadena vacía.
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    private String textoFiltro(String valor) {
        return valor == null ? "" : valor.trim();
    }
}
