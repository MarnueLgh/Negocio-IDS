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
 * Entidad que mapea la tabla CuentaPorPagar: una parcialidad de la deuda generada por una compra.
 * saldo = montoOriginal + interesAcumulado - montoPagado - montoCancelado.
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
public class CuentaPorPagar {
    @Id//Jakarta
    @GeneratedValue(strategy = GenerationType.IDENTITY)//Jakarta
    Long cuentaPorPagarId;
    Long proveedorId;
    Long compraId;
    int numeroParcialidad;
    int totalParcialidades;
    LocalDate fechaGeneracion;
    LocalDate fechaLimite;
    BigDecimal montoOriginal;
    BigDecimal interesAcumulado;
    BigDecimal montoPagado;
    BigDecimal interesPagado;
    BigDecimal montoCancelado;
    @Enumerated(EnumType.STRING)//Jakarta
    EstadoCuentaPorPagar estado;
    boolean interesGenerado;
    LocalDateTime fechaCancelacion;
    Long usuarioCancelacionId;
    String motivoCancelacion;

    /** Total que falta por pagar. */
    public BigDecimal getSaldo() {
        return montoOriginal.add(interesAcumulado).subtract(montoPagado).subtract(montoCancelado);
    }

    /** Interés acumulado que todavía no se paga; un pago lo cubre antes que el capital. */
    public BigDecimal getInteresPendiente() {
        return interesAcumulado.subtract(interesPagado);
    }

    /** Las cuentas con interés pendiente se presentan primero. */
    public boolean isPrioritaria() {
        return admitePagos() && getInteresPendiente().signum() > 0;
    }

    public boolean admitePagos() {
        return estado == EstadoCuentaPorPagar.PENDIENTE || estado == EstadoCuentaPorPagar.PARCIAL;
    }

    public boolean vencida(LocalDate hoy) {
        return admitePagos() && hoy.isAfter(fechaLimite);
    }
}
