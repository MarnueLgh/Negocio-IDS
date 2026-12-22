package mx.unam.fca.scvi.ventas.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;
import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Empleado de ventas. Vendedor: atiende una o varias zonas (V-05). Cajero (VendedorCaja): sin zona.
 * zonaId es la zona principal del vendedor y siempre está incluida en zonaIds (tabla VendedorZona).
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
public class Empleado {

    @Id//Jakarta
    @GeneratedValue(strategy = GenerationType.IDENTITY)//Jakarta
    Long empleadoId;
    String nombre;
    String telefono;
    String domicilio;
    @Enumerated(EnumType.STRING)//Jakarta
    TipoEmpleado tipo;
    BigDecimal porcentajeComision;
    boolean activo;
    Long zonaId;
    @ElementCollection(fetch = FetchType.EAGER)//Jakarta
    @CollectionTable(name = "VendedorZona", joinColumns = @JoinColumn(name = "empleadoId"))//Jakarta
    @Column(name = "zonaId", nullable = false)//Jakarta
    Set<Long> zonaIds = new LinkedHashSet<>();

    /**
     * Crea un empleado sin indicar su lista de zonas; EmpleadoService la completa con la zona principal.
     *
     * @param empleadoId         identificador; nulo si es nuevo.
     * @param nombre             nombre completo.
     * @param telefono           teléfono de contacto.
     * @param domicilio          domicilio.
     * @param tipo               vendedor o cajero.
     * @param porcentajeComision porcentaje de comisión, de 0 a 100.
     * @param activo             indica si está dado de alta.
     * @param zonaId             zona principal; nula para un cajero.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    public Empleado(Long empleadoId, String nombre, String telefono, String domicilio, TipoEmpleado tipo,
                    BigDecimal porcentajeComision, boolean activo, Long zonaId) {
        this(empleadoId, nombre, telefono, domicilio, tipo, porcentajeComision, activo, zonaId, null);
    }
}
