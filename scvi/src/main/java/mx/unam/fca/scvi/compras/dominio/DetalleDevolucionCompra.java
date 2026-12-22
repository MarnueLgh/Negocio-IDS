package mx.unam.fca.scvi.compras.dominio;

import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

/**
 * Entidad que mapea la tabla DetalleDevolucionCompra.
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
public class DetalleDevolucionCompra {
    @Id//Jakarta
    @GeneratedValue(strategy = GenerationType.IDENTITY)//Jakarta
    Long detalleDevolucionCompraId;
    Long devolucionCompraId;
    Long articuloId;
    int cantidad;
    BigDecimal costoUnitario;
    BigDecimal importe;

    public DetalleDevolucionCompra conDevolucion(Long id) {
        return new DetalleDevolucionCompra(detalleDevolucionCompraId, id, articuloId, cantidad, costoUnitario, importe);
    }
}
