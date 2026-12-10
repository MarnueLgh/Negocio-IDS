package mx.unam.fca.scvi.ventas.service;

import java.util.Optional;
import mx.unam.fca.scvi.ventas.common.NoEncontradoException;
import mx.unam.fca.scvi.ventas.common.Reglas;
import mx.unam.fca.scvi.ventas.dao.ClienteDao;
import mx.unam.fca.scvi.ventas.dao.VendedorDao;
import mx.unam.fca.scvi.ventas.model.Cliente;
import mx.unam.fca.scvi.ventas.model.Empleado;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Asigna un vendedor a cada cliente y lo consulta (V-04).
 * El vendedor debe estar activo y atender la zona del cliente, tanto al asignarlo como al consultarlo.
 *
 * Subsistema: Ventas.
 *
 * @author González Cruz Daniel Equipo 3
 *
 * Fecha creación: 08-12-2026
 *
 * Fecha modificación: 08-12-2026
 */
@Service
@Transactional
public class AsignacionVendedorService {

    /**
     * Vendedor asignado a un cliente, con los datos para contactarlo.
     *
     * @param clienteId  identificador del cliente.
     * @param cliente    nombre del cliente.
     * @param vendedorId identificador del vendedor.
     * @param vendedor   nombre del vendedor.
     * @param telefono   teléfono del vendedor.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    public record VendedorAsignado(Long clienteId, String cliente, Long vendedorId, String vendedor,
                                   String telefono) {
    }

    private final ClienteDao clienteDao;
    private final VendedorDao vendedorDao;

    /**
     * Crea el servicio con sus accesos a datos.
     *
     * @param clienteDao  acceso a los clientes.
     * @param vendedorDao acceso a los vendedores.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    public AsignacionVendedorService(ClienteDao clienteDao, VendedorDao vendedorDao) {
        this.clienteDao = clienteDao;
        this.vendedorDao = vendedorDao;
    }

    /**
     * Consulta el vendedor asignado a un cliente.
     * Una asignación deja de ser válida si el vendedor se da de baja o ya no atiende la zona del cliente.
     *
     * @param clienteId identificador del cliente.
     * @return vendedor asignado y sus datos de contacto.
     * @throws mx.unam.fca.scvi.ventas.common.NoEncontradoException si el cliente no existe, no tiene vendedor
     * asignado o su asignación ya no es válida.
     *
     * @author González Cruz Daniel Equipo 3
     * @auhor Becerra Cruz Lizeth Adriana Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Transactional(readOnly = true)
    public VendedorAsignado consultarVendedor(long clienteId) {
        Cliente cliente = obtenerCliente(clienteId);
        Long vendedorId = cliente.getVendedorId();
        if (cliente.getVendedorId() == null) {
            throw new NoEncontradoException("El cliente " + cliente.getNombre() + " no tiene vendedor asignado");
        }
        Optional<Empleado> vendedor = vendedorDao.buscarPorId(cliente.getVendedorId())
                .filter(empleado :: isActivo)
                .filter(empleado -> atiendeZona(empleado, cliente));
        return crearRespuesta(cliente, Reglas.encontrado(vendedor, "El vendedor asignado al cliente "
                + cliente.getNombre() + " está dado de baja o ya no atiende su zona; asigne otro vendedor"));
    }

    /**
     * Asigna un vendedor a un cliente; sustituye al anterior si ya tenía uno.
     *
     * @param clienteId  identificador del cliente.
     * @param vendedorId identificador del vendedor; es obligatorio.
     * @return vendedor asignado y sus datos de contacto.
     * @throws mx.unam.fca.scvi.ventas.common.NoEncontradoException si el cliente o el vendedor no existen.
     * @throws mx.unam.fca.scvi.ventas.common.ReglaNegocioException si falta el vendedor, alguno está dado de baja o
     * el vendedor no atiende la zona del cliente.
     *
     * @author González Cruz Daniel Equipo 3
     * @author Becerra Cruz Lizeth Adriana Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    public VendedorAsignado asignarVendedor(long clienteId, Long vendedorId) {
        Reglas.exigir(vendedorId != null, "El campo 'vendedorId' es obligatorio");
        Cliente cliente = obtenerCliente(clienteId);
        Reglas.exigir(cliente.isActivo(), "El cliente está dado de baja");
        
        Empleado vendedor = Reglas.encontrado(vendedorDao.buscarPorId(vendedorId),
                "Vendedor " + vendedorId + " no encontrado");
        Reglas.exigir(vendedor.isActivo(), "El vendedor está dado de baja");
        Reglas.exigir(atiendeZona(vendedor, cliente), "El vendedor no atiende la zona del cliente");
        clienteDao.actualizarVendedor(clienteId, vendedorId);
        return crearRespuesta(cliente, vendedor);
    }

    /**
     * Quita el vendedor asignado a un cliente; no hace nada si no tenía uno.
     *
     * @param clienteId identificador del cliente.
     * @throws mx.unam.fca.scvi.ventas.common.NoEncontradoException si el cliente no existe.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    public void eliminarAsignacion(long clienteId) {
        obtenerCliente(clienteId);
        clienteDao.actualizarVendedor(clienteId, null);
    }

    /**
     * Obtiene un cliente existente.
     *
     * @param clienteId identificador del cliente.
     * @return cliente.
     * @throws mx.unam.fca.scvi.ventas.common.NoEncontradoException si el cliente no existe.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private Cliente obtenerCliente(long clienteId) {
        return Reglas.encontrado(clienteDao.buscarCliente(clienteId), "Cliente " + clienteId + " no encontrado");
    }

    /**
     * Indica si el vendedor atiende la zona del cliente.
     *
     * @param vendedor vendedor por comprobar.
     * @param cliente  cliente.
     * @return true si la zona del cliente es una de las del vendedor.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private boolean atiendeZona(Empleado vendedor, Cliente cliente) {
        return vendedor.getZonaIds().contains(cliente.getZonaId());
        /*
        if (vendedor == null || cliente == null) {
        return false;
        }
        Set<Long> zonas = vendedor.getZonaIds();
        Long zonaCliente = cliente.getZonaId();
        return zonas != null && zonaCliente != null && zonas.contains(zonaCliente);
        */
    }

    /**
     * Reúne los datos del cliente y de su vendedor.
     *
     * @param cliente  cliente.
     * @param vendedor vendedor asignado.
     * @return datos de la asignación.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private VendedorAsignado crearRespuesta(Cliente cliente, Empleado vendedor) {
        return new VendedorAsignado(cliente.getClienteId(), cliente.getNombre(), vendedor.getEmpleadoId(),
                vendedor.getNombre(), vendedor.getTelefono());
    }
}
