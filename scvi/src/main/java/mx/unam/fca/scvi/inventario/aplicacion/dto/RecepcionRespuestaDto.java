package mx.unam.fca.scvi.inventario.aplicacion.dto;

import lombok.Builder;
import lombok.Value;
import mx.unam.fca.scvi.inventario.dominio.Articulo;
import mx.unam.fca.scvi.inventario.dominio.Bodega;
import mx.unam.fca.scvi.inventario.dominio.EstadoMercancia;
import mx.unam.fca.scvi.inventario.dominio.Recepcion;

import java.time.LocalDate;

/**
 * Datos de una recepción que devuelve la API.
 * Responsabilidad principal: exponer la recepción sin serializar la entidad
 * Recepcion ni sus relaciones LAZY con Articulo y Bodega, como recomienda el
 * manual de JPA de la materia. Es inmutable (@Value).
 * Reglas de negocio: excedeMaximo indica que, tras sumar esta recepción, las
 * existencias del artículo superan sus existencias máximas; costoActualizado
 * indica si el costo del artículo cambió automáticamente por restock (INV-08).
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
@Value
@Builder
public class RecepcionRespuestaDto {

    Long recepcionId;
    Long articuloId;
    String nombreArticulo;
    Long bodegaId;
    String nombreBodega;
    Integer cantidad;
    LocalDate fechaRecepcion;
    String ubicacion;
    EstadoMercancia estado;
    String lote;
    LocalDate fechaCaducidad;
    Double costoUnitario;
    boolean costoActualizado;
    boolean excedeMaximo;
}