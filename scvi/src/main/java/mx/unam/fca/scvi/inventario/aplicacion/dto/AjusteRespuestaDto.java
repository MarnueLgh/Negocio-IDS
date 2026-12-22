package mx.unam.fca.scvi.inventario.aplicacion.dto;

import lombok.Builder;
import lombok.Value;
import mx.unam.fca.scvi.inventario.aplicacion.AjusteInventarioServicio;
import mx.unam.fca.scvi.inventario.dominio.AjusteInventario;
import mx.unam.fca.scvi.inventario.dominio.Articulo;
import mx.unam.fca.scvi.inventario.dominio.TipoAjuste;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Datos de un ajuste de existencias devueltos por AjusteInventarioServicio
 * (historia INV-11).
 * Responsabilidad principal: exponer el movimiento auditable del ajuste sin
 * serializar la entidad JPA AjusteInventario ni sus relaciones LAZY.
 * Reglas de negocio: Incluye existenciasAnteriores y existenciasPosteriores,
 * así como las banderas bajoStock y excedeMaximo para visibilizar si tras el
 * ajuste el artículo quedó en alerta respecto a sus límites configurados.
 *
 * @author Islas López Isis Jezabel Equipo 1
 *
 * Fecha creación: 01-12-2026
 *
 * Fecha modificación: 08-12-2026
 */
@Value
@Builder
public class AjusteRespuestaDto {

    Long ajusteId;
    Long articuloId;
    String nombreArticulo;
    Long bodegaId;
    String nombreBodega;
    TipoAjuste tipo;
    Integer cantidad;
    Integer existenciasAnteriores;
    Integer existenciasPosteriores;
    LocalDate fechaAjuste;
    String encargado;
    String motivo;
    String ubicacion;
    LocalDateTime fechaRegistro;
    boolean bajoStock;
    boolean excedeMaximo;

    /**
     * Crea un DTO a partir de una entidad AjusteInventario.
     * Debe ejecutarse dentro de una transacción abierta o con las
     * relaciones articulo y bodega precargadas.
     *
     * @param ajuste entidad AjusteInventario persistida.
     * @return DTO con la información auditable del ajuste y sus indicadores de
     * límite de stock.
     *
     * @author Islas López Isis Jezabel Equipo 1
     * Fecha creación: 01-12-2026
     * Fecha modificación: 01-12-2026
     */
    public static AjusteRespuestaDto crearDesdeEntidad(AjusteInventario ajuste) {
        Articulo articulo = ajuste.getArticulo();
        Integer posteriores = ajuste.getExistenciasPosteriores();
        boolean esBajoStock = posteriores != null
                && articulo.getExistenciasMinimas() != null
                && posteriores <= articulo.getExistenciasMinimas();
        boolean esExcedeMaximo = posteriores != null
                && articulo.getExistenciasMaximas() != null
                && posteriores > articulo.getExistenciasMaximas();

        return AjusteRespuestaDto.builder()
                .ajusteId(ajuste.getAjusteId())
                .articuloId(articulo.getArticuloId())
                .nombreArticulo(articulo.getNombre())
                .bodegaId(ajuste.getBodega().getBodegaId())
                .nombreBodega(ajuste.getBodega().getNombre())
                .tipo(ajuste.getTipo())
                .cantidad(ajuste.getCantidad())
                .existenciasAnteriores(ajuste.getExistenciasAnteriores())
                .existenciasPosteriores(posteriores)
                .fechaAjuste(ajuste.getFechaAjuste())
                .encargado(ajuste.getEncargado())
                .motivo(ajuste.getMotivo())
                .ubicacion(ajuste.getUbicacion())
                .fechaRegistro(ajuste.getFechaRegistro())
                .bajoStock(esBajoStock)
                .excedeMaximo(esExcedeMaximo)
                .build();
    }
}
