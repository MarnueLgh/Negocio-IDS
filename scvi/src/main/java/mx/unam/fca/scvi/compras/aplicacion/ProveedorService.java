package mx.unam.fca.scvi.compras.aplicacion;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;
import mx.unam.fca.scvi.compras.infraestructura.ProveedorDao;
import mx.unam.fca.scvi.compras.dominio.ArticuloCompra;
import mx.unam.fca.scvi.compras.dominio.Proveedor;
import mx.unam.fca.scvi.inventario.aplicacion.dto.ArticuloSolicitudDto;
import mx.unam.fca.scvi.ventas.common.Dinero;
import mx.unam.fca.scvi.ventas.common.Reglas;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Proveedores y sus condiciones de pago (COM-01 a COM-07 y COM-09).
 * La baja es lógica: el historial de órdenes y compras se sigue consultando.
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
@Service
@Transactional
public class ProveedorService {

    /** Datos que se muestran en la lista de proveedores (COM-05). */
    public record Resumen(long proveedorId, String nombre, String telefono, String contacto) {
    }

    private static final Pattern RFC = Pattern.compile("^[A-ZÑ&]{3,4}[0-9]{6}[A-Z0-9]{3}$");
    private static final Pattern TELEFONO = Pattern.compile("^[0-9 +()-]{7,20}$");
    private static final Pattern CUENTA = Pattern.compile("^[0-9]{10,20}$");

    private final ProveedorDao proveedorDao;
    private final InventarioComprasGateway inventario;

    public ProveedorService(ProveedorDao proveedorDao, InventarioComprasGateway inventario) {
        this.proveedorDao = proveedorDao;
        this.inventario = inventario;
    }

    /** COM-01. */
    public Proveedor registrar(Proveedor datos) {
        Proveedor proveedor = normalizar(null, datos);
        validarDuplicados(proveedor);
        return proveedorDao.insertarProveedor(proveedor);
    }

    /** COM-02: mismas validaciones que el alta; el identificador no cambia. */
    public Proveedor modificar(long proveedorId, Proveedor datos) {
        obtenerActivo(proveedorId);
        Proveedor proveedor = normalizar(proveedorId, datos);
        validarDuplicados(proveedor);
        proveedorDao.modificarProveedor(proveedor);
        return obtener(proveedorId);
    }

    /** COM-03: baja lógica con fecha y usuario. */
    public void baja(long proveedorId, Long usuarioId) {
        obtenerActivo(proveedorId);
        Reglas.exigir(usuarioId != null, "El usuario que realiza la baja es obligatorio");
        proveedorDao.borrarProveedor(proveedorId, usuarioId, LocalDateTime.now());
    }

    /** COM-04: ficha completa por identificador. */
    @Transactional(readOnly = true)
    public Proveedor obtener(long proveedorId) {
        return Reglas.encontrado(proveedorDao.buscarPorId(proveedorId), "Proveedor " + proveedorId + " no encontrado");
    }

    /** Proveedor que existe y no está dado de baja: requisito para operar con él. */
    @Transactional(readOnly = true)
    public Proveedor obtenerActivo(long proveedorId) {
        Proveedor proveedor = obtener(proveedorId);
        Reglas.exigir(proveedor.isActivo(), "El proveedor " + proveedorId + " está dado de baja");
        return proveedor;
    }

    /** COM-04: búsqueda por nombre o parte del nombre. */
    @Transactional(readOnly = true)
    public List<Proveedor> buscarPorNombre(String nombre) {
        return Reglas.conDatos(proveedorDao.buscarPorCoincidencia(Reglas.texto(nombre, "nombre")));
    }

    /** Filtro opcional "por ID o por nombre" de las consultas; devuelve null si no se indicó ninguno. */
    @Transactional(readOnly = true)
    public Long resolverId(Long proveedorId, String nombre) {
        if (proveedorId != null) {
            Reglas.existe(proveedorDao.buscarPorId(proveedorId));
            return proveedorId;
        }
        if (nombre == null || nombre.isBlank()) {
            return null;
        }
        return Reglas.encontrado(proveedorDao.buscarPorNombre(nombre.trim()), Reglas.SIN_DATOS).getProveedorId();
    }

    /** COM-05: proveedores vigentes. */
    @Transactional(readOnly = true)
    public List<Resumen> listar() {
        return Reglas.conDatos(proveedorDao.listarActivos().stream()
                .map(p -> new Resumen(p.getProveedorId(), p.getNombre(), p.getTelefono(), p.getContacto()))
                .toList());
    }

    /** COM-06: artículos de Inventario cuyo proveedor es este. */
    @Transactional(readOnly = true)
    public List<ArticuloCompra> articulos(long proveedorId) {
        Proveedor proveedor = obtener(proveedorId);
        return Reglas.conDatos(delProveedor(inventario.listar(), proveedor));
    }

    /** COM-07: la lista de bajo stock la proporciona Inventario; aquí solo se filtra por proveedor. */
    @Transactional(readOnly = true)
    public List<ArticuloCompra> bajoStock(Long proveedorId) {
        List<ArticuloCompra> articulos = inventario.listarBajoStock();
        if (proveedorId != null) {
            articulos = delProveedor(articulos, obtener(proveedorId));
        }
        return Reglas.conDatos(articulos);
    }

    /** COM-09: da de alta en Inventario un artículo nuevo de este proveedor, antes de agregarlo a una orden. */
    public ArticuloCompra registrarArticulo(long proveedorId, ArticuloSolicitudDto solicitud) {
        Proveedor proveedor = obtenerActivo(proveedorId);
        Reglas.exigir(solicitud.getExistencias() != null && solicitud.getExistencias() == 0,
                "Un artículo nuevo se registra con 0 existencias: entran con la recepción");
        solicitud.setProveedor(proveedor.getNombre());
        return inventario.registrarArticulo(solicitud);
    }

    /** Inventario guarda el proveedor como texto, por eso la liga es por nombre. */
    private List<ArticuloCompra> delProveedor(List<ArticuloCompra> articulos, Proveedor proveedor) {
        return articulos.stream()
                .filter(a -> a.proveedor() != null && a.proveedor().trim().equalsIgnoreCase(proveedor.getNombre()))
                .toList();
    }

    private void validarDuplicados(Proveedor proveedor) {
        proveedorDao.buscarPorRfc(proveedor.getRfc())
                .filter(otro -> !otro.getProveedorId().equals(proveedor.getProveedorId()))
                .ifPresent(otro -> Reglas.exigir(false, "Ya existe un proveedor con el RFC " + otro.getRfc()));
        proveedorDao.buscarPorNombre(proveedor.getNombre())
                .filter(otro -> !otro.getProveedorId().equals(proveedor.getProveedorId()))
                .ifPresent(otro -> Reglas.exigir(false, "Ya existe un proveedor llamado " + otro.getNombre()));
    }

    private Proveedor normalizar(Long proveedorId, Proveedor datos) {
        Reglas.exigir(datos != null, "Los datos del proveedor son obligatorios");
        String nombre = Reglas.texto(datos.getNombre(), "nombre");
        String domicilio = Reglas.texto(datos.getDomicilio(), "domicilio");
        String telefono = Reglas.texto(datos.getTelefono(), "telefono");
        String rfc = Reglas.texto(datos.getRfc(), "rfc").toUpperCase();
        String contacto = Reglas.texto(datos.getContacto(), "contacto");
        String banco = Reglas.texto(datos.getBanco(), "banco");
        String numeroCuenta = Reglas.texto(datos.getNumeroCuenta(), "numeroCuenta");
        Reglas.exigir(nombre.length() <= 100, "El nombre admite máximo 100 caracteres");
        Reglas.exigir(domicilio.length() <= 200, "El domicilio admite máximo 200 caracteres");
        Reglas.exigir(contacto.length() <= 120, "El contacto admite máximo 120 caracteres");
        Reglas.exigir(banco.length() <= 60, "El banco admite máximo 60 caracteres");
        Reglas.exigir(TELEFONO.matcher(telefono).matches(), "El teléfono no es válido");
        Reglas.exigir(RFC.matcher(rfc).matches(), "El RFC no tiene un formato válido");
        Reglas.exigir(CUENTA.matcher(numeroCuenta).matches(), "El número de cuenta debe tener de 10 a 20 dígitos");
        BigDecimal limite = datos.getLimiteCredito() == null ? BigDecimal.ZERO : datos.getLimiteCredito();
        Reglas.exigir(limite.signum() >= 0, "El límite de crédito no puede ser negativo");
        Reglas.exigir(datos.getDiasCredito() >= 0, "Los días de crédito no pueden ser negativos");
        BigDecimal tasa = BigDecimal.ZERO;
        if (datos.isCobraIntereses()) {
            tasa = datos.getTasa();
            Reglas.exigir(tasa != null && tasa.signum() > 0 && tasa.compareTo(BigDecimal.valueOf(100)) <= 0,
                    "Si el proveedor cobra intereses, la tasa debe ser mayor a 0 y máximo 100");
        }
        // Sin crédito no hay parcialidades: toda compra genera una sola cuenta.
        int parcialidades = datos.getDiasCredito() == 0 ? 1 : Math.max(1, datos.getNumeroParcialidades());
        Reglas.exigir(parcialidades <= 36, "El número de parcialidades no puede ser mayor a 36");
        return new Proveedor(proveedorId, nombre, domicilio, telefono, rfc, contacto, banco, numeroCuenta,
                Dinero.redondear(limite), datos.getDiasCredito(), datos.isCobraIntereses(), Dinero.redondear(tasa),
                parcialidades, true, null, null);
    }
}
