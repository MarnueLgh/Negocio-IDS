package mx.unam.fca.scvi.compras.aplicacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import mx.unam.fca.scvi.compras.dominio.CuentaPorPagar;
import mx.unam.fca.scvi.compras.dominio.DetallePagoProveedor;
import mx.unam.fca.scvi.compras.dominio.EstadoCuentaPorPagar;
import mx.unam.fca.scvi.compras.dominio.PagoProveedor;
import mx.unam.fca.scvi.compras.dominio.Proveedor;
import mx.unam.fca.scvi.compras.infraestructura.CuentaPorPagarDao;
import mx.unam.fca.scvi.compras.infraestructura.PagoProveedorDao;
import mx.unam.fca.scvi.ventas.common.NoEncontradoException;
import mx.unam.fca.scvi.ventas.common.ReglaNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Pruebas unitarias de PagoProveedorService (COM-31 a COM-33). Se simulan los DAO, el servicio de cuentas por
 * pagar y el de proveedores con Mockito.
 *
 * Subsistema: Compras.
 *
 * @author Álvarez Aguilar Saúl Antonio Equipo 2
 * @author Pérez Flores Roberto Carlos Equipo 2
 * @author Pérez Muñoz Diego Equipo 2
 *
 * Fecha creación: 15-12-2026
 *
 * Fecha modificación: 15-12-2026
 *
 * Contacto en caso de fallos: Diego_prmz
 */
@ExtendWith(MockitoExtension.class)
class PagoProveedorServiceTest {

    @Mock
    private PagoProveedorDao pagoDao;

    @Mock
    private CuentaPorPagarDao cuentaDao;

    @Mock
    private CuentaPorPagarService cuentaService;

    @Mock
    private ProveedorService proveedorService;

    @InjectMocks
    private PagoProveedorService pagoService;

    private Proveedor proveedor() {
        return new Proveedor(1L, "Ferretera del Centro", "Domicilio", "5512345678", "FCE010203AB1", "Ana",
                "BBVA", "0123456789", BigDecimal.ZERO, 30, true, BigDecimal.TEN, 1, true, null, null);
    }

    /** Cuenta de $100 de capital con $10 de interés acumulado. */
    private CuentaPorPagar cuenta(long id, long proveedorId, EstadoCuentaPorPagar estado) {
        LocalDate hoy = LocalDate.now();
        return new CuentaPorPagar(id, proveedorId, 20L, 1, 1, hoy, hoy, new BigDecimal("100.00"),
                new BigDecimal("10.00"), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, estado, true,
                null, null, null);
    }

    private PagoProveedorService.Solicitud solicitud(long cuentaId, String monto) {
        return new PagoProveedorService.Solicitud(1L, 7L,
                List.of(new PagoProveedorService.Solicitud.Aplicacion(cuentaId, new BigDecimal(monto))));
    }

    private void prepararGuardado() {
        when(pagoDao.insertarPago(any())).thenAnswer(i -> {
            PagoProveedor pago = i.getArgument(0);
            pago.setPagoProveedorId(30L);
            return pago;
        });
        when(pagoDao.getPago(30L)).thenAnswer(i -> Optional.of(
                new PagoProveedor(30L, 1L, LocalDate.now(), BigDecimal.ONE, 7L)));
        when(proveedorService.obtener(1L)).thenReturn(proveedor());
    }

    @Test
    void registrar_pagoParcial_cubrePrimeroElInteres() {
        // Dada una cuenta con $110 de saldo ($10 de interés)
        CuentaPorPagar cuenta = cuenta(5L, 1L, EstadoCuentaPorPagar.PENDIENTE);
        when(cuentaDao.buscarParaActualizar(5L)).thenReturn(Optional.of(cuenta));
        prepararGuardado();

        // Cuando se pagan $30
        pagoService.registrar(solicitud(5L, "30"));

        // Entonces $10 van a interés, $20 a capital y la cuenta queda parcial
        ArgumentCaptor<DetallePagoProveedor> detalle = ArgumentCaptor.forClass(DetallePagoProveedor.class);
        verify(pagoDao).insertarDetalle(detalle.capture());
        assertEquals(new BigDecimal("10.00"), detalle.getValue().getAplicadoInteres());
        assertEquals(new BigDecimal("20.00"), detalle.getValue().getAplicadoCapital());
        assertEquals(30L, detalle.getValue().getPagoProveedorId());
        assertEquals(EstadoCuentaPorPagar.PARCIAL, cuenta.getEstado());
        assertEquals(new BigDecimal("80.00"), cuenta.getSaldo());
    }

    @Test
    void registrar_pagoDelSaldoCompleto_marcaLaCuentaPagada() {
        // Caso límite: el pago es exactamente el saldo
        CuentaPorPagar cuenta = cuenta(5L, 1L, EstadoCuentaPorPagar.PENDIENTE);
        when(cuentaDao.buscarParaActualizar(5L)).thenReturn(Optional.of(cuenta));
        prepararGuardado();

        pagoService.registrar(solicitud(5L, "110.00"));

        assertEquals(EstadoCuentaPorPagar.PAGADA, cuenta.getEstado());
        assertEquals(0, cuenta.getSaldo().signum());
    }

    @Test
    void registrar_montoMayorAlSaldo_lanzaReglaNegocioYNoGuarda() {
        when(cuentaDao.buscarParaActualizar(5L)).thenReturn(Optional.of(cuenta(5L, 1L, EstadoCuentaPorPagar.PENDIENTE)));

        assertThrows(ReglaNegocioException.class, () -> pagoService.registrar(solicitud(5L, "110.01")));
        verify(pagoDao, never()).insertarPago(any());
    }

    @Test
    void registrar_cuentaDeOtroProveedor_lanzaReglaNegocio() {
        when(cuentaDao.buscarParaActualizar(5L)).thenReturn(Optional.of(cuenta(5L, 2L, EstadoCuentaPorPagar.PENDIENTE)));

        assertThrows(ReglaNegocioException.class, () -> pagoService.registrar(solicitud(5L, "10")));
        verify(pagoDao, never()).insertarPago(any());
    }

    @Test
    void registrar_cuentaCancelada_lanzaReglaNegocio() {
        when(cuentaDao.buscarParaActualizar(5L)).thenReturn(Optional.of(cuenta(5L, 1L, EstadoCuentaPorPagar.CANCELADA)));

        assertThrows(ReglaNegocioException.class, () -> pagoService.registrar(solicitud(5L, "10")));
    }

    @Test
    void registrar_cuentaRepetidaEnElPago_lanzaReglaNegocioSinBloquearCuentas() {
        PagoProveedorService.Solicitud repetida = new PagoProveedorService.Solicitud(1L, 7L, List.of(
                new PagoProveedorService.Solicitud.Aplicacion(5L, BigDecimal.ONE),
                new PagoProveedorService.Solicitud.Aplicacion(5L, BigDecimal.ONE)));

        assertThrows(ReglaNegocioException.class, () -> pagoService.registrar(repetida));
        verify(cuentaDao, never()).buscarParaActualizar(5L);
    }

    @Test
    void registrar_cuentaInexistente_lanzaNoEncontrado() {
        when(cuentaDao.buscarParaActualizar(99L)).thenReturn(Optional.empty());

        assertThrows(NoEncontradoException.class, () -> pagoService.registrar(solicitud(99L, "10")));
    }

    @Test
    void consultar_sinProveedor_lanzaReglaNegocio() {
        LocalDate hoy = LocalDate.now();
        when(proveedorService.resolverId(null, null)).thenReturn(null);

        assertThrows(ReglaNegocioException.class, () -> pagoService.consultar(null, null, hoy, hoy));
    }
}
