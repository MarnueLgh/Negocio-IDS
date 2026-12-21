package mx.unam.fca.scvi.ventas.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import mx.unam.fca.scvi.ventas.common.Dinero;
import mx.unam.fca.scvi.ventas.common.Reglas;
import mx.unam.fca.scvi.ventas.dao.ClienteDao;
import mx.unam.fca.scvi.ventas.dao.CuentaPorCobrarDao;
import mx.unam.fca.scvi.ventas.model.CuentaPorCobrar;
import mx.unam.fca.scvi.ventas.model.EstadoCuenta;
import mx.unam.fca.scvi.ventas.model.FormaPago;
import mx.unam.fca.scvi.ventas.model.PagoCuentaPorCobrar;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seguimiento de cuentas por cobrar: abonos antes o después de la fecha límite y consulta de vencidas.
 *
 * Subsistema: Ventas.
 *
 * @author Álvarez Aguilar Saúl Antonio Equipo 2
 * @author Pérez Flores Roberto Carlos Equipo 2
 * @author Pérez Muñoz Diego Equipo 2
 *
 * Fecha creación: 15-11-2026
 *
 * Fecha modificación: 21-12-2026
 *
 * Contacto en caso de fallos: Diego_prmz
 */
@Service
@Transactional
public class CuentaPorCobrarService {

    public record ResultadoPago(CuentaPorCobrar cuenta, PagoCuentaPorCobrar pago, String ticket) {
    }

    public record CuentaVencida(CuentaPorCobrar cuenta, long diasRetraso) {
    }

    private final CuentaPorCobrarDao cuentaDao;
    private final ClienteDao clienteDao;

    public CuentaPorCobrarService(CuentaPorCobrarDao cuentaDao, ClienteDao clienteDao) {
        this.cuentaDao = cuentaDao;
        this.clienteDao = clienteDao;
    }

    public ResultadoPago registrarPago(long cuentaId, BigDecimal importe, FormaPago formaPago) {
        CuentaPorCobrar cuenta = obtener(cuentaId);
        Reglas.exigir(cuenta.getEstado() == EstadoCuenta.PENDIENTE || cuenta.getEstado() == EstadoCuenta.PARCIAL,
                "La cuenta no admite pagos (estado " + cuenta.getEstado() + ")");
        Reglas.exigir(formaPago != null, "La forma de pago es obligatoria");
        Reglas.exigir(importe != null && importe.signum() > 0, "El importe del pago debe ser mayor a cero");
        BigDecimal abono = Dinero.redondear(importe);
        Reglas.exigir(abono.compareTo(cuenta.getImportePendiente()) <= 0,
                "El pago excede el saldo pendiente (" + cuenta.getImportePendiente() + ")");

        BigDecimal restante = cuenta.getImportePendiente().subtract(abono);
        EstadoCuenta estado = restante.signum() == 0 ? EstadoCuenta.LIQUIDADA : EstadoCuenta.PARCIAL;
        cuentaDao.actualizarSaldo(cuentaId, restante, estado);
        PagoCuentaPorCobrar pago = cuentaDao.insertarPago(
                new PagoCuentaPorCobrar(null, cuentaId, LocalDate.now(), abono, formaPago));
        CuentaPorCobrar actualizada = new CuentaPorCobrar(cuenta.getCuentaId(), cuenta.getFechaCuenta(),
                cuenta.getFechaFacturacion(), cuenta.getFechaLimite(), estado, cuenta.getImporteOriginal(), restante,
                cuenta.getFacturaId(), cuenta.getClienteId());
        return new ResultadoPago(actualizada, pago, construirTicket(actualizada, pago));
    }

    public static String construirTicket(CuentaPorCobrar cuenta, PagoCuentaPorCobrar pago) {
        StringBuilder sb = new StringBuilder();
        sb.append("PAGO DE CUENTA POR COBRAR\n");
        sb.append("Cuenta: ").append(cuenta.getCuentaId()).append("  Factura: ").append(cuenta.getFacturaId()).append('\n');
        sb.append("Fecha: ").append(pago.getFechaPago()).append('\n');
        sb.append("Forma de pago: ").append(pago.getFormaPago()).append('\n');
        sb.append(String.format(Locale.US, "Abono: $%.2f\n", pago.getImporte()));
        sb.append(String.format(Locale.US, "Restante: $%.2f\n", cuenta.getImportePendiente()));
        return sb.toString();
    }

    public CuentaPorCobrar obtener(long cuentaId) {
        return Reglas.encontrado(cuentaDao.buscarPorId(cuentaId), "Cuenta por cobrar " + cuentaId + " no encontrada");
    }

    /** Reporte 18. */
    public List<CuentaPorCobrar> porCliente(long clienteId) {
        Reglas.existe(clienteDao.buscarCliente(clienteId));
        return Reglas.conDatos(cuentaDao.buscarCuentasCliente(clienteId));
    }

    /** Reporte 19. */
    public List<CuentaPorCobrar> porPeriodo(LocalDate desde, LocalDate hasta) {
        Reglas.periodo(desde, hasta);
        return Reglas.conDatos(cuentaDao.listarPorPeriodo(desde, hasta));
    }

    /** Reporte 20: cuentas que ya debieron pagarse, con sus días de retraso. */
    public List<CuentaVencida> vencidas() {
        LocalDate hoy = LocalDate.now();
        return Reglas.conDatos(cuentaDao.buscarCuentasVencidas(hoy).stream()
                .map(c -> new CuentaVencida(c, c.calcularDiasRetraso(hoy)))
                .toList());
    }
}
