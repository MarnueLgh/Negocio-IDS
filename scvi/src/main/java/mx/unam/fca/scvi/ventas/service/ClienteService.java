package mx.unam.fca.scvi.ventas.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.regex.Pattern;
import mx.unam.fca.scvi.ventas.common.Reglas;
import mx.unam.fca.scvi.ventas.dao.ClienteDao;
import mx.unam.fca.scvi.ventas.dao.ZonaDao;
import mx.unam.fca.scvi.ventas.model.Cliente;
import mx.unam.fca.scvi.ventas.model.Zona;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reglas de negocio de los clientes: RFC válido y único, crédito no negativo y zona activa.
 * Permite buscar clientes por nombre o RFC y actualizar solo sus datos de contacto y crédito (V-22).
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
@Service
@Transactional
public class ClienteService {

    private static final Pattern RFC = Pattern.compile("^[A-ZÑ&]{3,4}[0-9]{6}[A-Z0-9]{3}$");
    /** Longitudes y monto máximos según las columnas de la tabla Cliente. */
    private static final int LONGITUD_MAXIMA_TELEFONO = 20;
    private static final int LONGITUD_MAXIMA_CONTACTO = 120;
    private static final int DECIMALES_MAXIMOS = 2;
    private static final BigDecimal LIMITE_CREDITO_MAXIMO = new BigDecimal("9999999999.99");

    private final ClienteDao clienteDao;
    private final ZonaDao zonaDao;

    public ClienteService(ClienteDao clienteDao, ZonaDao zonaDao) {
        this.clienteDao = clienteDao;
        this.zonaDao = zonaDao;
    }

    public Cliente registrar(Cliente datos) {
        return clienteDao.insertarCliente(normalizar(null, datos, true));
    }

    public Cliente modificar(long clienteId, Cliente datos) {
        Cliente actual = obtener(clienteId);
        Cliente nuevo = normalizar(clienteId, datos, actual.isActivo());
        clienteDao.modificarCliente(nuevo);
        return nuevo;
    }

    /**
     * Actualiza el teléfono, el contacto y el límite de crédito de un cliente existente (V-22).
     * Un dato nulo conserva su valor actual y un contacto en blanco se elimina, porque es opcional.
     * Solo modifica la tabla Cliente: las ventas, pedidos, facturas y cuentas por cobrar ya registradas
     * no cambian, y el nuevo límite se aplica únicamente a los pedidos posteriores.
     *
     * @param clienteId     identificador del cliente que se desea actualizar.
     * @param telefono      nuevo teléfono, de hasta 20 caracteres y no vacío, o null para conservarlo.
     * @param contacto      nuevo contacto, de hasta 120 caracteres, o null para conservarlo.
     * @param limiteCredito nuevo límite de crédito, no negativo y con máximo 2 decimales, o null para conservarlo.
     * @return cliente con los datos actualizados.
     * @throws mx.unam.fca.scvi.ventas.common.NoEncontradoException si el cliente no existe.
     * @throws mx.unam.fca.scvi.ventas.common.ReglaNegocioException si no se envía ningún dato o alguno es inválido.
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    public Cliente actualizarContactoYCredito(long clienteId, String telefono, String contacto,
                                              BigDecimal limiteCredito) {
        Cliente cliente = obtener(clienteId);
        Reglas.exigir(telefono != null || contacto != null || limiteCredito != null,
                "Debe enviar al menos un dato por modificar: telefono, contacto o limiteCredito");
        // Se valida todo antes de asignar para no dejar la entidad modificada a medias.
        String telefonoNuevo = telefono == null ? cliente.getTelefono() : Reglas.texto(telefono, "telefono");
        Reglas.exigir(telefono == null || telefonoNuevo.length() <= LONGITUD_MAXIMA_TELEFONO,
                "El teléfono no puede exceder " + LONGITUD_MAXIMA_TELEFONO + " caracteres");
        String contactoNuevo = cliente.getContacto();
        if (contacto != null) {
            contactoNuevo = contacto.isBlank() ? null : contacto.trim();
            Reglas.exigir(contacto.trim().length() <= LONGITUD_MAXIMA_CONTACTO,
                    "El contacto no puede exceder " + LONGITUD_MAXIMA_CONTACTO + " caracteres");
        }
        if (limiteCredito != null) {
            validarLimiteCredito(limiteCredito);
            cliente.setLimiteCredito(limiteCredito);
        }
        cliente.setTelefono(telefonoNuevo);
        cliente.setContacto(contactoNuevo);
        clienteDao.modificarCliente(cliente);
        return cliente;
    }

    public void baja(long clienteId) {
        obtener(clienteId);
        clienteDao.borrarCliente(clienteId);
    }

    public Cliente obtener(long clienteId) {
        return Reglas.encontrado(clienteDao.buscarCliente(clienteId), "Cliente " + clienteId + " no encontrado");
    }

    public List<Cliente> listar() {
        return clienteDao.listar();
    }

    public List<Cliente> listarPorZona(long zonaId) {
        return clienteDao.listarPorZona(zonaId);
    }

    /**
     * Busca clientes cuyo nombre o RFC contiene el criterio indicado (V-22).
     *
     * @param criterio texto, completo o parcial, del nombre o del RFC; es obligatorio.
     * @return clientes que coinciden, ordenados por nombre.
     * @throws mx.unam.fca.scvi.ventas.common.ReglaNegocioException si el criterio está vacío.
     * @throws mx.unam.fca.scvi.ventas.common.NoEncontradoException si ningún cliente coincide.
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Transactional(readOnly = true)
    public List<Cliente> buscarPorNombreORfc(String criterio) {
        return Reglas.conDatos(clienteDao.buscarPorNombreORfc(Reglas.texto(criterio, "criterio")));
    }

    /**
     * Comprueba que el límite de crédito no sea negativo y quepa sin redondeo en la columna DECIMAL(12,2).
     *
     * @param limiteCredito monto que se desea validar.
     * @throws mx.unam.fca.scvi.ventas.common.ReglaNegocioException si el monto no cumple alguna condición.
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private void validarLimiteCredito(BigDecimal limiteCredito) {
        Reglas.exigir(limiteCredito.signum() >= 0, "El límite de crédito no puede ser negativo");
        Reglas.exigir(limiteCredito.compareTo(LIMITE_CREDITO_MAXIMO) <= 0,
                "El límite de crédito no puede exceder " + LIMITE_CREDITO_MAXIMO);
        Reglas.exigir(limiteCredito.stripTrailingZeros().scale() <= DECIMALES_MAXIMOS,
                "El límite de crédito admite máximo " + DECIMALES_MAXIMOS + " decimales");
    }

    private Cliente normalizar(Long clienteId, Cliente d, boolean activo) {
        String rfc = Reglas.texto(d.getRfc(), "rfc").toUpperCase();
        Reglas.exigir(RFC.matcher(rfc).matches(), "El RFC no tiene un formato válido");
        clienteDao.buscarPorRfc(rfc).ifPresent(otro ->
                Reglas.exigir(clienteId != null && otro.getClienteId().equals(clienteId),
                        "Ya existe un cliente con ese RFC"));
        BigDecimal limite = d.getLimiteCredito() == null ? BigDecimal.ZERO : d.getLimiteCredito();
        Reglas.exigir(limite.signum() >= 0, "El límite de crédito no puede ser negativo");
        Reglas.exigir(d.getDiasCredito() >= 0, "Los días de crédito no pueden ser negativos");
        Reglas.exigir(d.getZonaId() != null, "El cliente debe pertenecer a una zona");
        Zona zona = Reglas.encontrado(zonaDao.buscarPorId(d.getZonaId()), "Zona " + d.getZonaId() + " no encontrada");
        Reglas.exigir(zona.isActivo(), "La zona " + zona.getNombre() + " está inactiva");
        return new Cliente(clienteId,
                Reglas.texto(d.getNombre(), "nombre"), rfc,
                Reglas.texto(d.getDomicilio(), "domicilio"),
                Reglas.texto(d.getTelefono(), "telefono"),
                d.getTelefonoAlterno(), d.getContacto(), limite, d.getDiasCredito(), activo, d.getZonaId());
    }
}
