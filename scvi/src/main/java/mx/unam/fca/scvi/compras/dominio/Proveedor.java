package mx.unam.fca.scvi.compras.dominio;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

/**
 * Entidad que mapea la tabla Proveedor (script scvi/sql/17_crear_compras_proveedores_ordenes.sql).
 * Incluye sus condiciones de pago. La baja es lógica y guarda quién y cuándo la hizo.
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
public class Proveedor {
    @Id//Jakarta
    @GeneratedValue(strategy = GenerationType.IDENTITY)//Jakarta
    Long proveedorId;
    String nombre;
    String domicilio;
    String telefono;
    String rfc;
    String contacto;
    String banco;
    String numeroCuenta;
    BigDecimal limiteCredito;
    int diasCredito;
    boolean cobraIntereses;
    BigDecimal tasa;
    int numeroParcialidades;
    boolean activo;
    LocalDateTime fechaBaja;
    Long usuarioBajaId;
}
