package mx.unam.fca.scvi.inventario.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Representa un almacén de distribución dentro del subsistema de Inventario
 * (historia INV-02).
 * Responsabilidad principal: mapear la entidad Almacen y almacenar los datos
 * de los almacenes de distribución desde donde se surten ventas y aplicaciones
 * internas.
 * Reglas de negocio: es una entidad independiente de Bodega (no comparten
 * tabla con bandera), el nombre es único y todo almacén nace activo.
 *
 * @author González Cruz Daniel Equipo 3
 * @author González Saucedo Oscar Equipo 1
 * @author Islas López Isis Jezabel Equipo 1
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 07-11-2026
 * Fecha modificación: 26-11-2026
 */
@Entity
@Table(name = "Almacen", uniqueConstraints = {
        @UniqueConstraint(name = "uqAlmacenNombre", columnNames = {"nombre"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Almacen {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long almacenId;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false, length = 255)
    private String direccion;

    /** Un almacén nuevo nace activo por defecto. */
    @Builder.Default
    @Column(nullable = false)
    private Boolean activo = true;
}
