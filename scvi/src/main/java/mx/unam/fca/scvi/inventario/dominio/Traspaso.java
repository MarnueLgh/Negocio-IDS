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

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Traspaso de mercancía de una bodega o almacén origen a un almacén de
 * distribución (historia INV-09). Registro auditable: fecha, encargado,
 * origen, destino, artículo, cantidad y motivo.

 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@Entity
@Table(name = "Traspaso")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Traspaso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long traspasoId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "articuloId", nullable = false, foreignKey = @ForeignKey(name = "fkTraspasoArticulo"))
    private Articulo articulo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bodegaOrigenId", foreignKey = @ForeignKey(name = "fkTraspasoBodegaOrigen"))
    private Bodega bodegaOrigen;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "almacenOrigenId", foreignKey = @ForeignKey(name = "fkTraspasoAlmacenOrigen"))
    private Almacen almacenOrigen;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "almacenDestinoId", nullable = false, foreignKey = @ForeignKey(name = "fkTraspasoAlmacenDestino"))
    private Almacen almacenDestino;

    @Column(nullable = false)
    private Integer cantidad;

    @Column(nullable = false)
    private LocalDate fechaTraspaso;

    @Column(nullable = false, length = 100)
    private String encargado;

    @Column(nullable = false, length = 255)
    private String motivo;

    @Column(nullable = false)
    private LocalDateTime fechaRegistro;
}
