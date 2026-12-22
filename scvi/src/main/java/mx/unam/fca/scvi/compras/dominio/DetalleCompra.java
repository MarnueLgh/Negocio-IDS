package mx.unam.fca.scvi.compras.dominio;

import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

/**
 * Entidad que mapea la tabla DetalleCompra: lo efectivamente recibido de cada artículo.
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
public class DetalleCompra {
    @Id//Jakarta
    @GeneratedValue(strategy = GenerationType.IDENTITY)//Jakarta
    Long detalleCompraId;
    Long compraId;
    Long articuloId;
    String codigo;
    String descripcion;
    int cantidad;
    BigDecimal costoUnitario;
    BigDecimal descuento;
    BigDecimal importe;

    public DetalleCompra conCompra(Long id) {
        return new DetalleCompra(detalleCompraId, id, articuloId, codigo, descripcion, cantidad, costoUnitario,
                descuento, importe);
    }
}
