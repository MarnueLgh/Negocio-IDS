package mx.unam.fca.scvi.ventas.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import mx.unam.fca.scvi.ventas.common.ReglaNegocioException;
import mx.unam.fca.scvi.ventas.common.Reglas;
import mx.unam.fca.scvi.ventas.dao.CorteCajaDao;
import mx.unam.fca.scvi.ventas.dao.VentaDao;
import mx.unam.fca.scvi.ventas.model.CorteCaja;
import mx.unam.fca.scvi.ventas.model.Empleado;
import mx.unam.fca.scvi.ventas.model.EstadoCorte;
import mx.unam.fca.scvi.ventas.model.TipoEmpleado;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Inicio y corte de caja. Al inicio del día se entrega un importe al cajero; al corte debe coincidir
 * importe inicial + ventas cobradas en efectivo con el efectivo físico. Si no, queda registrada la diferencia.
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
public class CorteCajaService {

    private final CorteCajaDao corteDao;
    private final VentaDao ventaDao;
    private final EmpleadoService empleadoService;

    public CorteCajaService(CorteCajaDao corteDao, VentaDao ventaDao, EmpleadoService empleadoService) {
        this.corteDao = corteDao;
        this.ventaDao = ventaDao;
        this.empleadoService = empleadoService;
    }

    /**
     * Abre una caja con su fondo inicial y con el número e importe de ventas en cero (tabla CorteCaja).
     * Después de un corte el cajero puede abrir de nuevo, por lo que se permiten varios cortes al día.
     *
     * @param cajeroId       identificador del cajero.
     * @param cajaId         número de la caja.
     * @param importeInicial fondo inicial, cero o mayor.
     * @return caja abierta.
     * @throws mx.unam.fca.scvi.ventas.common.NoEncontradoException si el cajero no existe.
     * @throws mx.unam.fca.scvi.ventas.common.ReglaNegocioException si el fondo es inválido, el cajero está dado de baja
     * o ya hay una caja abierta para el cajero o la caja.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    public CorteCaja abrir(Long cajeroId, int cajaId, BigDecimal importeInicial) {
        Reglas.exigir(cajeroId != null, "El cajero es obligatorio");
        Reglas.exigir(importeInicial != null && importeInicial.signum() >= 0,
                "El importe inicial de caja no puede ser negativo");
        Empleado cajero = empleadoService.obtener(TipoEmpleado.CAJERO, cajeroId);
        Reglas.exigir(cajero.isActivo(), "El cajero está dado de baja");
        Reglas.exigir(corteDao.buscarAbiertoDeCajero(cajeroId).isEmpty(), "El cajero ya tiene una caja abierta");
        Reglas.exigir(corteDao.buscarAbiertoDeCaja(cajaId).isEmpty(), "La caja " + cajaId + " ya está abierta");
        return corteDao.insertar(new CorteCaja(null, cajaId, cajeroId, LocalDateTime.now(), null, importeInicial,
                0, BigDecimal.ZERO, null, null, null, false, EstadoCorte.ABIERTA));
    }

    /**
     * Hace el corte: registra el número y el importe de las ventas, y compara el efectivo físico con el esperado
     * (fondo inicial más ventas cobradas en efectivo). Las ventas con tarjeta o transferencia cuentan en el importe de
     * ventas, pero no en el efectivo esperado. Modifica la tabla CorteCaja, que queda cerrada.
     *
     * @param corteId       identificador de la caja abierta.
     * @param importeFisico efectivo contado, cero o mayor.
     * @return corte con su cajero, fondo inicial, ventas y diferencia.
     * @throws mx.unam.fca.scvi.ventas.common.NoEncontradoException si el corte no existe.
     * @throws mx.unam.fca.scvi.ventas.common.ReglaNegocioException si ya se hizo el corte o el efectivo es inválido.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    public CorteCaja cerrar(long corteId, BigDecimal importeFisico) {
        CorteCaja corte = obtener(corteId);
        Reglas.exigir(corte.getEstado() == EstadoCorte.ABIERTA, "El corte ya fue realizado");
        Reglas.exigir(importeFisico != null && importeFisico.signum() >= 0,
                "El efectivo físico no puede ser negativo");
        CorteCajaDao.ResumenCorte resumen = corteDao.resumenVentas(corteId);
        BigDecimal esperado = corte.getImporteInicial().add(resumen.efectivo());
        BigDecimal diferencia = importeFisico.subtract(esperado);
        CorteCaja cerrado = new CorteCaja(corteId, corte.getCajaId(), corte.getCajeroId(), corte.getFechaApertura(),
                LocalDateTime.now(), corte.getImporteInicial(), resumen.ventas(), resumen.totalVentas(),
                esperado, importeFisico, diferencia, diferencia.signum() != 0, EstadoCorte.CERRADA);
        corteDao.registrarCierre(cerrado);
        return cerrado;
    }

    public CorteCaja obtener(long corteId) {
        return Reglas.encontrado(corteDao.buscarPorId(corteId), "Corte de caja " + corteId + " no encontrado");
    }

    /** Reporte 8: diferencias al corte de caja en un periodo. */
    public List<CorteCaja> cortes(LocalDate desde, LocalDate hasta, boolean soloConDiferencia) {
        Reglas.periodo(desde, hasta);
        return Reglas.conDatos(corteDao.listarCortes(desde, hasta, soloConDiferencia));
    }

    /** Reporte 7: caja de ventas directas por periodo. */
    public List<Map<String, Object>> ventasPorCaja(LocalDate desde, LocalDate hasta) {
        Reglas.periodo(desde, hasta);
        return Reglas.conDatos(ventaDao.ventasPorCaja(desde, hasta));
    }
}
