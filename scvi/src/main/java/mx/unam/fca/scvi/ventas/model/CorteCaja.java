package mx.unam.fca.scvi.ventas.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Inicio y corte de caja: importeEsperado = importeInicial + ventas cobradas en efectivo.
 *
 * Subsistema: Ventas.
 *
 * @author Álvarez Aguilar Saúl Antonio Equipo 2
 * @author Pérez Flores Roberto Carlos Equipo 2
 * @author Pérez Muñoz Diego Equipo 2
 * @author González Cruz Daniel Equipo 3
 *
 * Fecha creación: 15-11-2026
 *
 * Fecha modificación: 21-12-2026
 *
 * Contacto en caso de fallos: Diego_prmz
 */
@Entity //Jakarta
//Lombok
@Data //Getters and setters
@NoArgsConstructor //Constructor vacío
@AllArgsConstructor //Constructor con todos
@ToString //To String
public class CorteCaja {

    @Id//Jakarta
    @GeneratedValue(strategy = GenerationType.IDENTITY)//Jakarta
    Long corteCajaId;
    int cajaId;
    Long cajeroId;
    LocalDateTime fechaApertura;
    LocalDateTime horaCorte;
    BigDecimal importeInicial;
    /** Número de ventas completadas del corte. */
    int totalVentas;
    /** Importe de esas ventas en todas las formas de pago; inicia en cero (V-07). */
    BigDecimal importeVentas;
    BigDecimal importeEsperado;
    BigDecimal importeFisico;
    BigDecimal diferencia;
    boolean hayDiferencia;
    @Enumerated(EnumType.STRING)//Jakarta
    EstadoCorte estado;
}
