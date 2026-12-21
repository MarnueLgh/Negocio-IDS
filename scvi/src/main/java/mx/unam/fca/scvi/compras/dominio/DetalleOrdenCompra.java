package mx.unam.fca.scvi.compras.dominio;

import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

/**
 * Entidad que mapea la tabla DetalleOrdenCompra: un artículo de la orden con su costo y descuento.
 *
 * Subsistema: Compras.
 *
 * @author Álvarez Aguilar Saúl Antonio Equipo 2
 * @author Pérez Flores Roberto Carlos Equipo 2
 * @author Pérez Muñoz Diego Equipo 2
 *
 * Fecha creación: 29-11-2026
 *
 * Fecha modificación: 15-12-2026
 *
 * Contacto en caso de fallos: Diego_prmz
 */
@Entity //Jakarta
//Lombok
@Data //Getters and setters
@NoArgsConstructor //Constructor vacío
@AllArgsConstructor //Constructor con todos
@ToString //To String
public class DetalleOrdenCompra {
    @Id//Jakarta
    @GeneratedValue(strategy = GenerationType.IDENTITY)//Jakarta
    Long detalleOrdenCompraId;
    Long ordenCompraId;
    Long articuloId;
    String codigo;
    String descripcion;
    int cantidad;
    BigDecimal costoUnitario;
    BigDecimal descuento;
    @Enumerated(EnumType.STRING)//Jakarta
    TipoDescuento tipoDescuento;
    BigDecimal importe;

    public DetalleOrdenCompra conOrden(Long id) {
        return new DetalleOrdenCompra(detalleOrdenCompraId, id, articuloId, codigo, descripcion, cantidad,
                costoUnitario, descuento, tipoDescuento, importe);
    }
}
