package mx.unam.fca.scvi.compras.dominio;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

/**
 * Entidad que mapea la tabla Compra. Una vez registrada no se edita: solo se cancela o recibe devoluciones.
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
public class Compra {
    @Id//Jakarta
    @GeneratedValue(strategy = GenerationType.IDENTITY)//Jakarta
    Long compraId;
    Long ordenCompraId;
    Long proveedorId;
    String numeroFactura;
    LocalDate fechaOrden;
    LocalDate fechaRecepcion;
    LocalDate fechaCompra;
    BigDecimal total;
    @Enumerated(EnumType.STRING)//Jakarta
    EstadoCompra estado;
    Long usuarioId;
    LocalDateTime fechaCancelacion;
    Long usuarioCancelacionId;
    String motivoCancelacion;
}
