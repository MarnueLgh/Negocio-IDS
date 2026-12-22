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
 * Cuántas unidades de un artículo hay físicamente en una bodega o en un
 * almacén (historias INV-09 e INV-10). Las recepciones (INV-07) suman en la
 * bodega que recibe y los traspasos (INV-09) mueven unidades entre
 * ubicaciones. El total del artículo sigue en Articulo.existencias.

 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@Entity
@Table(name = "ExistenciaUbicacion")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExistenciaUbicacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long existenciaUbicacionId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "articuloId", nullable = false, foreignKey = @ForeignKey(name = "fkExistenciaUbicacionArticulo"))
    private Articulo articulo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bodegaId", foreignKey = @ForeignKey(name = "fkExistenciaUbicacionBodega"))
    private Bodega bodega;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "almacenId", foreignKey = @ForeignKey(name = "fkExistenciaUbicacionAlmacen"))
    private Almacen almacen;

    @Column(nullable = false)
    private Integer cantidad;
}
