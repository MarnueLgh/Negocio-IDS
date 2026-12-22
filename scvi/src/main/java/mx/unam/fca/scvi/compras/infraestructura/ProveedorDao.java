package mx.unam.fca.scvi.compras.infraestructura;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import mx.unam.fca.scvi.compras.dominio.Proveedor;
import org.springframework.stereotype.Repository;

/**
 * Acceso a datos de la tabla Proveedor. La baja es lógica: se conserva el historial de compras.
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
public class ProveedorDao {

    @PersistenceContext
    private EntityManager em;

    /** Guarda un proveedor. */
    public Proveedor insertarProveedor(Proveedor proveedor) {
        em.persist(proveedor);
        em.flush();
        return proveedor;
    }

    /** Actualiza los datos y condiciones del proveedor. */
    public boolean modificarProveedor(Proveedor p) {
        Proveedor actual = em.find(Proveedor.class, p.getProveedorId());
        if (actual == null) {
            return false;
        }
        actual.setNombre(p.getNombre());
        actual.setDomicilio(p.getDomicilio());
        actual.setTelefono(p.getTelefono());
        actual.setRfc(p.getRfc());
        actual.setContacto(p.getContacto());
        actual.setBanco(p.getBanco());
        actual.setNumeroCuenta(p.getNumeroCuenta());
        actual.setLimiteCredito(p.getLimiteCredito());
        actual.setDiasCredito(p.getDiasCredito());
        actual.setCobraIntereses(p.isCobraIntereses());
        actual.setTasa(p.getTasa());
        actual.setNumeroParcialidades(p.getNumeroParcialidades());
        em.flush();
        return true;
    }

    /** Baja lógica con la fecha y el usuario que la realizó. */
    public boolean borrarProveedor(long proveedorId, long usuarioId, LocalDateTime fecha) {
        Proveedor actual = em.find(Proveedor.class, proveedorId);
        if (actual == null) {
            return false;
        }
        actual.setActivo(false);
        actual.setFechaBaja(fecha);
        actual.setUsuarioBajaId(usuarioId);
        em.flush();
        return true;
    }

    /** Busca por identificador. */
    public Optional<Proveedor> buscarPorId(long proveedorId) {
        return Optional.ofNullable(em.find(Proveedor.class, proveedorId));
    }

    /** Proveedor con ese RFC. */
    public Optional<Proveedor> buscarPorRfc(String rfc) {
        return em.createQuery("SELECT p FROM Proveedor p WHERE p.rfc = :rfc", Proveedor.class)
                .setParameter("rfc", rfc)
                .setMaxResults(1)
                .getResultStream().findFirst();
    }

    /** Proveedor con exactamente ese nombre, sin importar mayúsculas. */
    public Optional<Proveedor> buscarPorNombre(String nombre) {
        return em.createQuery("SELECT p FROM Proveedor p WHERE LOWER(p.nombre) = LOWER(:nombre)", Proveedor.class)
                .setParameter("nombre", nombre)
                .setMaxResults(1)
                .getResultStream().findFirst();
    }

    /** Proveedores cuyo nombre contiene el texto indicado. */
    public List<Proveedor> buscarPorCoincidencia(String nombre) {
        return em.createQuery("SELECT p FROM Proveedor p WHERE LOWER(p.nombre) LIKE LOWER(:nombre) ORDER BY p.nombre",
                        Proveedor.class)
                .setParameter("nombre", "%" + nombre + "%")
                .getResultList();
    }

    /** Proveedores vigentes ordenados por nombre. */
    public List<Proveedor> listarActivos() {
        return em.createQuery("SELECT p FROM Proveedor p WHERE p.activo = TRUE ORDER BY p.nombre", Proveedor.class)
                .getResultList();
    }
}
