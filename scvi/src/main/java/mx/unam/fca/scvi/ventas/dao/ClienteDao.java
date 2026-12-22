package mx.unam.fca.scvi.ventas.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import mx.unam.fca.scvi.ventas.model.Cliente;
import org.springframework.stereotype.Repository;

/**
 * Acceso a datos de la tabla Cliente.
 * La baja es lógica: el cliente queda inactivo y se conserva su historial de ventas.
 *
 * Subsistema: Ventas.
 *
 * @author Álvarez Aguilar Saúl Antonio Equipo 2
 * @author Pérez Flores Roberto Carlos Equipo 2
 * @author Pérez Muñoz Diego Equipo 2
 * @author González Cruz Daniel Equipo 3
 *
 * Fecha creación: 15-11-2026
 *
 * Fecha modificación: 21-12-2026
 *
 * Contacto en caso de fallos: Diego_prmz
 */
@Repository
public class ClienteDao {

    @PersistenceContext
    private EntityManager em;

    public Cliente insertarCliente(Cliente c) {
        em.persist(c);
        em.flush();
        return c;
    }

    public boolean modificarCliente(Cliente c) {
        Cliente actual = em.find(Cliente.class, c.getClienteId());
        if (actual == null) {
            return false;
        }
        actual.setNombre(c.getNombre());
        actual.setRfc(c.getRfc());
        actual.setDomicilio(c.getDomicilio());
        actual.setTelefono(c.getTelefono());
        actual.setTelefonoAlterno(c.getTelefonoAlterno());
        actual.setContacto(c.getContacto());
        actual.setLimiteCredito(c.getLimiteCredito());
        actual.setDiasCredito(c.getDiasCredito());
        actual.setActivo(c.isActivo());
        actual.setZonaId(c.getZonaId());
        em.flush();
        return true;
    }

    /** Baja lógica: el historial de ventas del cliente se conserva. */
    public boolean borrarCliente(long clienteId) {
        Cliente actual = em.find(Cliente.class, clienteId);
        if (actual == null) {
            return false;
        }
        actual.setActivo(false);
        em.flush();
        return true;
    }

    public Optional<Cliente> buscarCliente(long clienteId) {
        return Optional.ofNullable(em.find(Cliente.class, clienteId));
    }

    public Optional<Cliente> buscarPorRfc(String rfc) {
        return em.createQuery("SELECT c FROM Cliente c WHERE c.rfc = :rfc", Cliente.class)
                .setParameter("rfc", rfc)
                .setMaxResults(1)
                .getResultStream().findFirst();
    }

    /**
     * Busca en la tabla Cliente los registros cuyo nombre o RFC contiene el criterio, sin distinguir
     * mayúsculas de minúsculas. Los comodines de LIKE (% y _) se tratan como texto normal.
     *
     * @param criterio texto, completo o parcial, del nombre o del RFC.
     * @return clientes que coinciden, activos e inactivos, ordenados por nombre; lista vacía si no hay ninguno.
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    public List<Cliente> buscarPorNombreORfc(String criterio) {
        String criterioEscapado = criterio.toLowerCase(Locale.ROOT)
                .replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return em.createQuery("SELECT c FROM Cliente c WHERE LOWER(c.nombre) LIKE :patron ESCAPE '!'"
                        + " OR LOWER(c.rfc) LIKE :patron ESCAPE '!' ORDER BY c.nombre, c.clienteId", Cliente.class)
                .setParameter("patron", "%" + criterioEscapado + "%")
                .getResultList();
    }

    public List<Cliente> listar() {
        return em.createQuery("SELECT c FROM Cliente c ORDER BY c.nombre", Cliente.class).getResultList();
    }

    public List<Cliente> listarPorZona(long zonaId) {
        return em.createQuery("SELECT c FROM Cliente c WHERE c.zonaId = :zona ORDER BY c.nombre", Cliente.class)
                .setParameter("zona", zonaId)
                .getResultList();
    }

    /**
     * Guarda el vendedor asignado a un cliente en la tabla Cliente (V-04).
     *
     * @param clienteId  identificador del cliente.
     * @param vendedorId identificador del vendedor; nulo para quitar la asignación.
     * @return true si el cliente existe; false en caso contrario.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    public boolean actualizarVendedor(long clienteId, Long vendedorId) {
        Cliente actual = em.find(Cliente.class, clienteId);
        if (actual == null) {
            return false;
        }
        actual.setVendedorId(vendedorId);
        em.flush();
        return true;
    }
}
