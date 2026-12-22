package mx.unam.fca.scvi.ventas.service;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import mx.unam.fca.scvi.ventas.common.Reglas;
import mx.unam.fca.scvi.ventas.dao.EmpleadoDao;
import mx.unam.fca.scvi.ventas.dao.VendedorCajaDao;
import mx.unam.fca.scvi.ventas.dao.VendedorDao;
import mx.unam.fca.scvi.ventas.dao.ZonaDao;
import mx.unam.fca.scvi.ventas.model.Empleado;
import mx.unam.fca.scvi.ventas.model.TipoEmpleado;
import mx.unam.fca.scvi.ventas.model.Zona;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * CRUD de vendedores (con una o varias zonas) y cajeros (sin zona).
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
public class EmpleadoService {

    private static final BigDecimal CIEN = new BigDecimal("100");

    private final VendedorDao vendedorDao;
    private final VendedorCajaDao cajeroDao;
    private final ZonaDao zonaDao;

    public EmpleadoService(VendedorDao vendedorDao, VendedorCajaDao cajeroDao, ZonaDao zonaDao) {
        this.vendedorDao = vendedorDao;
        this.cajeroDao = cajeroDao;
        this.zonaDao = zonaDao;
    }

    public Empleado registrar(TipoEmpleado tipo, Empleado datos) {
        BigDecimal porcentaje = datos.getPorcentajeComision();
        Reglas.exigir(porcentaje != null && porcentaje.signum() >= 0 && porcentaje.compareTo(CIEN) <= 0,
                "El porcentaje de comisión debe estar entre 0 y 100");
        Set<Long> zonaIds = validarZonas(tipo, datos, null);
        Empleado nuevo = new Empleado(null,
                Reglas.texto(datos.getNombre(), "nombre"),
                Reglas.texto(datos.getTelefono(), "telefono"),
                Reglas.texto(datos.getDomicilio(), "domicilio"),
                tipo, porcentaje, true, elegirZonaPrincipal(datos, null, zonaIds), zonaIds);
        return dao(tipo).insertar(nuevo);
    }

    /** La comisión no cambia al modificar: se definió al ingresar. */
    public Empleado modificar(TipoEmpleado tipo, long empleadoId, Empleado datos, Boolean activo) {
        Empleado actual = obtener(tipo, empleadoId);
        Set<Long> zonaIds = validarZonas(tipo, datos, actual);
        Empleado nuevo = new Empleado(empleadoId,
                Reglas.texto(datos.getNombre(), "nombre"),
                Reglas.texto(datos.getTelefono(), "telefono"),
                Reglas.texto(datos.getDomicilio(), "domicilio"),
                tipo, actual.getPorcentajeComision(),
                activo == null ? actual.isActivo() : activo,
                elegirZonaPrincipal(datos, actual, zonaIds), zonaIds);
        dao(tipo).modificar(nuevo);
        return nuevo;
    }

    public void baja(TipoEmpleado tipo, long empleadoId) {
        obtener(tipo, empleadoId);
        dao(tipo).borrar(empleadoId);
    }

    public Empleado obtener(TipoEmpleado tipo, long empleadoId) {
        return Reglas.encontrado(dao(tipo).buscarPorId(empleadoId),
                tipo.name().toLowerCase() + " " + empleadoId + " no encontrado");
    }

    public List<Empleado> listar(TipoEmpleado tipo) {
        return dao(tipo).listar();
    }

    private EmpleadoDao dao(TipoEmpleado tipo) {
        return tipo == TipoEmpleado.VENDEDOR ? vendedorDao : cajeroDao;
    }

    /**
     * Determina y valida las zonas de un vendedor (V-05); un cajero no tiene zonas.
     * Si se envía zonaIds, reemplaza a las zonas actuales. Si solo se envía zonaId y el vendedor aún no la atiende,
     * sustituye a su zona principal y conserva las demás.
     *
     * @param tipo   vendedor o cajero.
     * @param datos  datos recibidos.
     * @param actual empleado registrado; nulo si es nuevo.
     * @return identificadores de las zonas, que incluyen la principal.
     * @throws mx.unam.fca.scvi.ventas.common.ReglaNegocioException si no queda ninguna zona, hay una nula o está inactiva.
     * @throws mx.unam.fca.scvi.ventas.common.NoEncontradoException si alguna zona no existe.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private Set<Long> validarZonas(TipoEmpleado tipo, Empleado datos, Empleado actual) {
        Set<Long> zonaIds = new LinkedHashSet<>();
        if (tipo == TipoEmpleado.CAJERO) {
            return zonaIds;
        }
        Long principal = datos.getZonaId();
        if (datos.getZonaIds() != null) {
            zonaIds.addAll(datos.getZonaIds());
        } else if (actual != null) {
            zonaIds.addAll(actual.getZonaIds());
            if (principal != null && !zonaIds.contains(principal)) {
                zonaIds.remove(actual.getZonaId());
            }
        }
        if (principal != null) {
            zonaIds.add(principal);
        }
        Reglas.exigir(!zonaIds.isEmpty() && !zonaIds.contains(null), "Un vendedor debe pertenecer a una zona");
        for (Long zonaId : zonaIds) {
            Zona zona = Reglas.encontrado(zonaDao.buscarPorId(zonaId), "Zona " + zonaId + " no encontrada");
            Reglas.exigir(zona.isActivo(), "La zona " + zona.getNombre() + " está inactiva");
        }
        return zonaIds;
    }

    /**
     * Elige la zona principal: la indicada; si no, la actual mientras la siga atendiendo; si no, la primera.
     *
     * @param datos   datos recibidos.
     * @param actual  empleado registrado; nulo si es nuevo.
     * @param zonaIds zonas validadas del empleado.
     * @return zona principal; nula si no tiene zonas (cajero).
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    private Long elegirZonaPrincipal(Empleado datos, Empleado actual, Set<Long> zonaIds) {
        if (zonaIds.contains(datos.getZonaId())) {
            return datos.getZonaId();
        }
        if (actual != null && zonaIds.contains(actual.getZonaId())) {
            return actual.getZonaId();
        }
        return zonaIds.stream().findFirst().orElse(null);
    }
}
