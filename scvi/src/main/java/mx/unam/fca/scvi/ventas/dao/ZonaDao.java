package mx.unam.fca.scvi.ventas.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Optional;
import mx.unam.fca.scvi.ventas.model.Cliente;
import mx.unam.fca.scvi.ventas.model.Empleado;
import mx.unam.fca.scvi.ventas.model.Zona;
import org.springframework.stereotype.Repository;

/**
 * Acceso a datos de la tabla Zona y movimiento de clientes y vendedores entre zonas.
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
public class ZonaDao {

    @PersistenceContext
    private EntityManager em;

    public Zona insertarZona(Zona zona) {
        em.persist(zona);
        em.flush();
        return zona;
    }

    public boolean modificarZona(Zona zona) {
        Zona actual = em.find(Zona.class, zona.getZonaId());
        if (actual == null) {
            return false;
        }
        actual.setNombre(zona.getNombre());
        actual.setActivo(zona.isActivo());
        em.flush();
        return true;
    }

    public boolean borrarZona(long zonaId) {
        Zona actual = em.find(Zona.class, zonaId);
        if (actual == null) {
            return false;
        }
        em.remove(actual);
        em.flush();
        return true;
    }

    public List<Zona> listarZonas() {
        return em.createQuery("SELECT z FROM Zona z ORDER BY z.nombre", Zona.class).getResultList();
    }

    public Optional<Zona> buscarPorId(long zonaId) {
        return Optional.ofNullable(em.find(Zona.class, zonaId));
    }

    public Optional<Zona> buscarPorNombre(String nombre) {
        return em.createQuery("SELECT z FROM Zona z WHERE LOWER(z.nombre) = LOWER(:nombre)", Zona.class)
                .setParameter("nombre", nombre)
                .setMaxResults(1)
                .getResultStream().findFirst();
    }

    public int contarClientes(long zonaId) {
        return em.createQuery("SELECT COUNT(c) FROM Cliente c WHERE c.zonaId = :zona", Long.class)
                .setParameter("zona", zonaId)
                .getSingleResult().intValue();
    }

    public int contarEmpleados(long zonaId) {
        return em.createQuery("SELECT COUNT(e) FROM Empleado e JOIN e.zonaIds z WHERE z = :zona", Long.class)
                .setParameter("zona", zonaId)
                .getSingleResult().intValue();
    }

    public boolean clienteEnZona(long clienteId, long zonaId) {
        Long total = em.createQuery("SELECT COUNT(c) FROM Cliente c WHERE c.clienteId = :cliente AND c.zonaId = :zona",
                        Long.class)
                .setParameter("cliente", clienteId)
                .setParameter("zona", zonaId)
                .getSingleResult();
        return total > 0;
    }

    public int moverClientes(long zonaOrigenId, long zonaDestinoId) {
        List<Cliente> clientes = em.createQuery("SELECT c FROM Cliente c WHERE c.zonaId = :zona", Cliente.class)
                .setParameter("zona", zonaOrigenId)
                .getResultList();
        clientes.forEach(c -> c.setZonaId(zonaDestinoId));
        em.flush();
        return clientes.size();
    }

    /**
     * Cambia la zona origen por la destino en los vendedores que la atienden; conserva sus demás zonas (V-05).
     * Si un vendedor ya atendía ambas, solo se quita la zona origen.
     *
     * @param zonaOrigenId  zona que dejan de atender.
     * @param zonaDestinoId zona que pasan a atender.
     * @return número de vendedores que atendían la zona origen.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    public int moverVendedores(long zonaOrigenId, long zonaDestinoId) {
        List<Empleado> empleados = em.createQuery("SELECT e FROM Empleado e JOIN e.zonaIds z WHERE z = :zona",
                        Empleado.class)
                .setParameter("zona", zonaOrigenId)
                .getResultList();
        for (Empleado empleado : empleados) {
            empleado.getZonaIds().remove(zonaOrigenId);
            empleado.getZonaIds().add(zonaDestinoId);
            if (empleado.getZonaId() == zonaOrigenId) {
                empleado.setZonaId(zonaDestinoId);
            }
        }
        em.flush();
        return empleados.size();
    }

    public boolean moverCliente(long clienteId, long zonaDestinoId) {
        Cliente cliente = em.find(Cliente.class, clienteId);
        if (cliente == null) {
            return false;
        }
        cliente.setZonaId(zonaDestinoId);
        em.flush();
        return true;
    }
}
