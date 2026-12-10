package mx.unam.fca.scvi.inventario.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Anaquel identificado por pasillo y estante dentro de una bodega o de un
 * almacén (historia INV-03).
 * Reglas de negocio: pertenece exactamente a una ubicación (bodega o
 * almacén); no se repite el mismo pasillo y estante en la misma ubicación.
 * Se eligió una sola tabla con dos llaves opcionales en lugar de duplicar la
 * tabla para bodegas y almacenes (decisión de refinamiento).

 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@Entity
@Table(name = "Anaquel")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Anaquel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long anaquelId;

    @Column(nullable = false, length = 20)
    private String pasillo;

    @Column(nullable = false, length = 20)
    private String estante;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bodegaId", foreignKey = @ForeignKey(name = "fkAnaquelBodega"))
    private Bodega bodega;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "almacenId", foreignKey = @ForeignKey(name = "fkAnaquelAlmacen"))
    private Almacen almacen;

    @Builder.Default
    @Column(nullable = false)
    private Boolean activo = true;
}
