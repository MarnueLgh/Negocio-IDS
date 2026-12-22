package mx.unam.fca.scvi.compras.infraestructura;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import mx.unam.fca.scvi.compras.dominio.CuentaPorPagar;
import mx.unam.fca.scvi.compras.dominio.EstadoCuentaPorPagar;
import org.springframework.stereotype.Repository;

/**
 * Acceso a datos de la tabla CuentaPorPagar.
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
@Repository
public class CuentaPorPagarDao {

    @PersistenceContext
    private EntityManager em;

    private static final List<EstadoCuentaPorPagar> CON_SALDO =
            List.of(EstadoCuentaPorPagar.PENDIENTE, EstadoCuentaPorPagar.PARCIAL);

    /** Guarda una cuenta por pagar. */
    public CuentaPorPagar insertarCuenta(CuentaPorPagar cuenta) {
        em.persist(cuenta);
        em.flush();
        return cuenta;
    }

    /** Busca por identificador. */
    public Optional<CuentaPorPagar> buscarPorId(long cuentaPorPagarId) {
        return Optional.ofNullable(em.find(CuentaPorPagar.class, cuentaPorPagarId));
    }

    /** Bloquea la fila hasta terminar la transacción para que dos pagos no usen el mismo saldo. */
    public Optional<CuentaPorPagar> buscarParaActualizar(long cuentaPorPagarId) {
        CuentaPorPagar cuenta = em.find(CuentaPorPagar.class, cuentaPorPagarId);
        if (cuenta != null) {
            em.refresh(cuenta, LockModeType.PESSIMISTIC_WRITE);
        }
        return Optional.ofNullable(cuenta);
    }

    /** Registros de una compra. */
    public List<CuentaPorPagar> porCompra(long compraId) {
        return em.createQuery("SELECT c FROM CuentaPorPagar c WHERE c.compraId = :compra "
                        + "ORDER BY c.numeroParcialidad", CuentaPorPagar.class)
                .setParameter("compra", compraId)
                .getResultList();
    }

    /** Cuentas con saldo, por fecha límite. Proveedor y periodo son opcionales (null = sin filtrar). */
    public List<CuentaPorPagar> pendientes(Long proveedorId, LocalDate desde, LocalDate hasta) {
        StringBuilder jpql = new StringBuilder("SELECT c FROM CuentaPorPagar c WHERE c.estado IN :estados");
        if (proveedorId != null) {
            jpql.append(" AND c.proveedorId = :proveedor");
        }
        if (desde != null) {
            jpql.append(" AND c.fechaLimite BETWEEN :desde AND :hasta");
        }
        jpql.append(" ORDER BY c.fechaLimite, c.cuentaPorPagarId");
        TypedQuery<CuentaPorPagar> consulta = em.createQuery(jpql.toString(), CuentaPorPagar.class)
                .setParameter("estados", CON_SALDO);
        if (proveedorId != null) {
            consulta.setParameter("proveedor", proveedorId);
        }
        if (desde != null) {
            consulta.setParameter("desde", desde).setParameter("hasta", hasta);
        }
        return consulta.getResultList();
    }

    /** Envía a la base los cambios de las entidades administradas. */
    public void guardarCambios() {
        em.flush();
    }
}
