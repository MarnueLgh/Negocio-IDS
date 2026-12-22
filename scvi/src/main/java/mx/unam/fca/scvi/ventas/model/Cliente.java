package mx.unam.fca.scvi.ventas.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;
import java.math.BigDecimal;

/**
 * Entidad que mapea la tabla Cliente (script scvi/sql/04_crear_ventas_zonas_empleados_clientes.sql).
 * El RFC es único y el cliente pertenece a una sola zona.
 * vendedorId es el vendedor asignado (V-04), opcional; solo se asigna y se consulta en AsignacionVendedorService.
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
public class Cliente {

    @Id//Jakarta
    @GeneratedValue(strategy = GenerationType.IDENTITY)//Jakarta
    Long clienteId;
    String nombre;
    String rfc;
    String domicilio;
    String telefono;
    String telefonoAlterno;
    String contacto;
    BigDecimal limiteCredito;
    int diasCredito;
    boolean activo;
    Long zonaId;
    @JsonIgnore//Jackson
    Long vendedorId;

    /**
     * Crea un cliente sin vendedor asignado.
     *
     * @param clienteId       identificador; nulo si es nuevo.
     * @param nombre          nombre o razón social.
     * @param rfc             RFC.
     * @param domicilio       domicilio.
     * @param telefono        teléfono principal.
     * @param telefonoAlterno teléfono alterno; opcional.
     * @param contacto        persona de contacto; opcional.
     * @param limiteCredito   límite de crédito.
     * @param diasCredito     días de crédito.
     * @param activo          indica si está dado de alta.
     * @param zonaId          zona a la que pertenece.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    public Cliente(Long clienteId, String nombre, String rfc, String domicilio, String telefono,
                   String telefonoAlterno, String contacto, BigDecimal limiteCredito, int diasCredito, boolean activo,
                   Long zonaId) {
        this(clienteId, nombre, rfc, domicilio, telefono, telefonoAlterno, contacto, limiteCredito, diasCredito,
                activo, zonaId, null);
    }

    /** Un monto/plazo es válido si no rebasa el límite de crédito ni los días de crédito otorgados. */
    public boolean validarCredito(BigDecimal monto, int dias) {
        return monto.compareTo(limiteCredito) <= 0 && dias <= diasCredito;
    }
}
