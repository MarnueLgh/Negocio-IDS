package mx.unam.fca.scvi.inventario.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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

import java.time.LocalDateTime;

/**
 * Entidad JPA que guarda cada cambio de precio o costo de un artículo
 * (INV-08).
 * Responsabilidad principal: dejar un registro auditable del valor anterior y
 * del nuevo. Si el cambio viene de una recepción, guarda la recepción.
 *
 * @author González Saucedo Oscar Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@Entity
@Table(name = "HistorialPrecioCosto")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HistorialPrecioCosto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long historialPrecioCostoId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "articuloId", nullable = false,
            foreignKey = @ForeignKey(name = "fkHistorialArticulo"))
    private Articulo articulo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recepcionId", foreignKey = @ForeignKey(name = "fkHistorialRecepcion"))
    private Recepcion recepcion;

    @Column(nullable = false, columnDefinition = "DECIMAL(12,2)")
    private Double precioAnterior;

    @Column(nullable = false, columnDefinition = "DECIMAL(12,2)")
    private Double precioNuevo;

    @Column(nullable = false, columnDefinition = "DECIMAL(12,2)")
    private Double costoAnterior;

    @Column(nullable = false, columnDefinition = "DECIMAL(12,2)")
    private Double costoNuevo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private OrigenCambioPrecioCosto origen;

    @Column(nullable = false, length = 255)
    private String motivo;

    @Column(nullable = false)
    private LocalDateTime fechaCambio;
}
