package mx.unam.fca.scvi.inventario.aplicacion.dto;

import lombok.Builder;
import lombok.Value;
import mx.unam.fca.scvi.inventario.dominio.Articulo;
import mx.unam.fca.scvi.inventario.dominio.TipoArticulo;

import java.time.LocalDate;

/**
 * Datos de un artículo que devuelve la API del subsistema de Inventario.
 * Responsabilidad principal: exponer el catálogo y los reportes de artículos
 * sin devolver directamente la entidad JPA Articulo. Es inmutable (@Value).
 * Reglas de negocio: incluye la bandera calculada bajoStock (true cuando las
 * existencias son menores o iguales a las existencias mínimas), preparando la
 * visibilidad de alertas de la historia INV-14.
 *
 * @author González Saucedo Oscar Equipo 1
 * @author Islas López Isis Jezabel Equipo 1
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 26-11-2026
 * Fecha modificación: 26-11-2026
 */
@Value
@Builder
public class ArticuloRespuestaDto {

    Long articuloId;
    String nombre;
    String descripcion;
    String codigoBarras;
    String marca;
    String proveedor;
    String unidadMedida;
    String tamanio;
    Integer existencias;
    Integer existenciasMinimas;
    Integer existenciasMaximas;
    Double precio;
    Double costo;
    TipoArticulo tipo;
    LocalDate fechaCaducidad;
    Boolean activo;
    boolean bajoStock;

    /**
     * Crea un DTO de respuesta inmutable a partir de una entidad Articulo,
     * calculando si el artículo se encuentra en nivel de bajo stock.
     *
     * @param articulo entidad Articulo persistida en la base de datos.
     * @return DTO con los datos públicos del artículo y su indicador bajoStock.
     * @author González Saucedo Oscar Equipo 1
     * @author Islas López Isis Jezabel Equipo 1
     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 26-11-2026
     * Fecha modificación: 26-11-2026
     */
    public static ArticuloRespuestaDto crearDesdeEntidad(Articulo articulo) {
        boolean esBajoStock = articulo.getExistencias() != null
                && articulo.getExistenciasMinimas() != null
                && articulo.getExistencias() <= articulo.getExistenciasMinimas();

        return ArticuloRespuestaDto.builder()
                .articuloId(articulo.getArticuloId())
                .nombre(articulo.getNombre())
                .descripcion(articulo.getDescripcion())
                .codigoBarras(articulo.getCodigoBarras())
                .marca(articulo.getMarca())
                .proveedor(articulo.getProveedor())
                .unidadMedida(articulo.getUnidadMedida())
                .tamanio(articulo.getTamanio())
                .existencias(articulo.getExistencias())
                .existenciasMinimas(articulo.getExistenciasMinimas())
                .existenciasMaximas(articulo.getExistenciasMaximas())
                .precio(articulo.getPrecio())
                .costo(articulo.getCosto())
                .tipo(articulo.getTipo())
                .fechaCaducidad(articulo.getFechaCaducidad())
                .activo(articulo.getActivo())
                .bajoStock(esBajoStock)
                .build();
    }
}
