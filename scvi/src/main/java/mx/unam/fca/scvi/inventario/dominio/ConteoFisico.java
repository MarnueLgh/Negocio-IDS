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
 * Conteo físico de un artículo en una bodega o almacén (historia INV-10).
 * Guarda lo contado, lo que decía el sistema en ese momento y la diferencia
 * (contado - sistema). No cambia existencias: si hay diferencia, el encargado
 * la corrige con un ajuste de inventario (INV-11).

 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@Entity
@Table(name = "ConteoFisico")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConteoFisico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long conteoFisicoId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "articuloId", nullable = false, foreignKey = @ForeignKey(name = "fkConteoFisicoArticulo"))
    private Articulo articulo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bodegaId", foreignKey = @ForeignKey(name = "fkConteoFisicoBodega"))
    private Bodega bodega;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "almacenId", foreignKey = @ForeignKey(name = "fkConteoFisicoAlmacen"))
    private Almacen almacen;

    @Column(nullable = false)
    private Integer cantidadContada;

    @Column(nullable = false)
    private Integer cantidadSistema;

    @Column(nullable = false)
    private Integer diferencia;

    @Column(nullable = false, length = 100)
    private String encargado;

    @Column(nullable = false)
    private LocalDate fechaConteo;

    @Column(length = 255)
    private String observaciones;

    @Column(nullable = false)
    private LocalDateTime fechaRegistro;
}
