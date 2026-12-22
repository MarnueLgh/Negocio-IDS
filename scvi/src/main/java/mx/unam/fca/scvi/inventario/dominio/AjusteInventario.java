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

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Registro auditable de un ajuste de existencias por discrepancia en bodega
 * (historia INV-11).
 * Responsabilidad principal: mapear la tabla AjusteInventario
 * (script scvi/sql/07_crear_ajuste_inventario.sql) conservando la trazabilidad
 * de fecha, encargado, motivo, artículo, bodega, tipo, cantidad y saldo antes
 * y después del ajuste.
 * Reglas de negocio: las existencias del artículo solo se modifican mediante
 * movimientos auditables, nunca por edición directa.
 *
 * @author Islas López Isis Jezabel Equipo 1
 *
 * Fecha creación: 01-12-2026
 *
 * Fecha modificación: 08-12-2026
 */
@Entity
@Table(name = "AjusteInventario")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AjusteInventario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long ajusteId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "articuloId", nullable = false,
            foreignKey = @ForeignKey(name = "fkAjusteArticulo"))
    private Articulo articulo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bodegaId", nullable = false,
            foreignKey = @ForeignKey(name = "fkAjusteBodega"))
    private Bodega bodega;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private TipoAjuste tipo;

    @Column(nullable = false)
    private Integer cantidad;

    @Column(nullable = false)
    private Integer existenciasAnteriores;

    @Column(nullable = false)
    private Integer existenciasPosteriores;

    @Column(nullable = false)
    private LocalDate fechaAjuste;

    @Column(nullable = false, length = 100)
    private String encargado;

    @Column(nullable = false, length = 255)
    private String motivo;

    // Detalle opcional de pasillo o anaquel dentro de la bodega.
    @Column(length = 50)
    private String ubicacion;

    @Column(nullable = false)
    private LocalDateTime fechaRegistro;
}
