package mx.unam.fca.scvi.compras.aplicacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import mx.unam.fca.scvi.compras.PruebaCompras;
import mx.unam.fca.scvi.compras.dominio.CuentaPorPagar;
import mx.unam.fca.scvi.compras.dominio.EstadoCompra;
import mx.unam.fca.scvi.compras.dominio.EstadoCuentaPorPagar;
import mx.unam.fca.scvi.compras.dominio.EstadoOrden;
import mx.unam.fca.scvi.compras.dominio.Proveedor;
import mx.unam.fca.scvi.compras.dominio.TipoDescuento;
import mx.unam.fca.scvi.inventario.dominio.EstadoMercancia;
import mx.unam.fca.scvi.inventario.aplicacion.dto.RecepcionSolicitudDto;
import mx.unam.fca.scvi.inventario.aplicacion.RecepcionServicio;
import mx.unam.fca.scvi.ventas.common.NoEncontradoException;
import mx.unam.fca.scvi.ventas.common.ReglaNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Pruebas de integración (H2) del flujo de Compras: proveedor, orden, recepción, compra, devolución, cancelación y pagos.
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
@PruebaCompras
class CompraFlujoIntegracionTest {

    @Autowired
    private ProveedorService proveedorService;
    @Autowired
    private OrdenCompraService ordenService;
    @Autowired
    private CompraService compraService;
    @Autowired
    private DevolucionCompraService devolucionService;
    @Autowired
    private CuentaPorPagarService cuentaService;
    @Autowired
    private PagoProveedorService pagoService;
    @Autowired
    private RecepcionServicio recepcionServicio;
    @Autowired
    private JdbcTemplate jdbc;
    @PersistenceContext
    private EntityManager em;

    private Proveedor proveedor;
    private long martillo;
    private long pinzas;
    private long bodega;

    @BeforeEach
    void preparar() {
        proveedor = proveedorService.registrar(datosProveedor("Ferretera del Centro", "FCE010101AB1", true, 3));
        martillo = idArticulo("COM-A");
        pinzas = idArticulo("COM-B");
        bodega = jdbc.queryForObject("SELECT bodegaId FROM Bodega WHERE nombre = 'Bodega de prueba compras'",
                Long.class);
    }

    private Proveedor datosProveedor(String nombre, String rfc, boolean intereses, int parcialidades) {
        return new Proveedor(null, nombre, "Calle 1", "5555555555", rfc, "Contacto", "Banco prueba", "0000000000",
                new BigDecimal("50000.00"), 30, intereses, intereses ? new BigDecimal("10.00") : null, parcialidades,
                true, null, null);
    }

    private long idArticulo(String codigo) {
        return jdbc.queryForObject("SELECT articuloId FROM Articulo WHERE codigoBarras = ?", Long.class, codigo);
    }

    private int existencias(long articuloId) {
        return jdbc.queryForObject("SELECT existencias FROM Articulo WHERE articuloId = ?", Integer.class, articuloId);
    }

    private void assertDinero(String esperado, BigDecimal real) {
        assertEquals(0, new BigDecimal(esperado).compareTo(real), "esperado " + esperado + " pero fue " + real);
    }

    private OrdenCompraService.Solicitud solicitud(long articuloId, int cantidad, String costo, String descuento) {
        return new OrdenCompraService.Solicitud(proveedor.getProveedorId(), 1L, null,
                List.of(new OrdenCompraService.Solicitud.Linea(articuloId, cantidad, new BigDecimal(costo),
                        new BigDecimal(descuento), TipoDescuento.OFERTA)));
    }

    private long recibir(long articuloId, int cantidad) {
        return recepcionServicio.registrarRecepcion(RecepcionSolicitudDto.builder()
                .articuloId(articuloId).bodegaId(bodega).cantidad(cantidad).fechaRecepcion(LocalDate.now())
                .ubicacion("A1").estado(EstadoMercancia.BUENO).build()).getRecepcionId();
    }

    /** Orden de 10 martillos a $100 de la que se reciben "recibidos", ya registrada como compra. */
    private CompraService.Resultado comprar(int recibidos, String factura) {
        long ordenId = ordenService.crear(solicitud(martillo, 10, "100.00", "0")).orden().getOrdenCompraId();
        ordenService.ligarRecepciones(ordenId, List.of(recibir(martillo, recibidos)));
        return compraService.registrar(new CompraService.Solicitud(ordenId, factura, 1L));
    }

    @Test
    void calculaElTotalDeLaOrdenAplicandoElDescuento() {
        OrdenCompraService.Resultado orden = ordenService.crear(solicitud(martillo, 10, "100.00", "50.00"));

        assertDinero("950.00", orden.orden().getTotal());
        assertEquals(EstadoOrden.PENDIENTE, orden.orden().getEstado());
    }

    @Test
    void noPermitePedirPorEncimaDelMaximoContandoLoQueVieneEnCamino() {
        ordenService.crear(solicitud(martillo, 90, "100.00", "0"));

        assertThrows(ReglaNegocioException.class, () -> ordenService.crear(solicitud(martillo, 9, "100.00", "0")));
    }

    @Test
    void noGeneraOrdenesAUnProveedorDadoDeBaja() {
        proveedorService.baja(proveedor.getProveedorId(), 1L);

        assertThrows(ReglaNegocioException.class, () -> ordenService.crear(solicitud(martillo, 1, "100.00", "0")));
    }

    @Test
    void sinRecepcionNoSeRegistraLaCompra() {
        long ordenId = ordenService.crear(solicitud(martillo, 10, "100.00", "0")).orden().getOrdenCompraId();

        assertFalse(ordenService.verificar(ordenId).puedeRegistrarCompra());
        assertThrows(ReglaNegocioException.class,
                () -> compraService.registrar(new CompraService.Solicitud(ordenId, "F-1", 1L)));
    }

    @Test
    void laCompraUsaLoRecibidoYGeneraParcialidadesQueSumanElTotal() {
        CompraService.Resultado compra = comprar(7, "F-2");

        assertDinero("700.00", compra.compra().getTotal());
        assertEquals(3, compra.cuentas().size());
        assertDinero("233.33", compra.cuentas().get(0).getMontoOriginal());
        assertDinero("233.34", compra.cuentas().get(2).getMontoOriginal());
        assertEquals(LocalDate.now().plusDays(90), compra.cuentas().get(2).getFechaLimite());
        assertThrows(ReglaNegocioException.class,
                () -> ordenService.cancelar(compra.compra().getOrdenCompraId(), 1L, "ya no"));
    }

    @Test
    void laDevolucionBajaExistenciasYCancelaLasUltimasParcialidades() {
        CompraService.Resultado compra = comprar(10, "F-3");
        long compraId = compra.compra().getCompraId();

        devolucionService.registrar(compraId, new DevolucionCompraService.Solicitud(1L, "defecto",
                List.of(new DevolucionCompraService.Solicitud.Linea(martillo, 4))));

        List<CuentaPorPagar> cuentas = compraService.obtener(compraId).cuentas();
        assertEquals(EstadoCuentaPorPagar.CANCELADA, cuentas.get(2).getEstado());
        assertDinero("266.67", cuentas.get(1).getSaldo());
        assertEquals(8, existencias(martillo));
        assertThrows(ReglaNegocioException.class, () -> devolucionService.registrar(compraId,
                new DevolucionCompraService.Solicitud(1L, "de más",
                        List.of(new DevolucionCompraService.Solicitud.Linea(martillo, 7)))));
    }

    @Test
    void cancelarLaCompraRegresaExistenciasCancelaCuentasYNoSeRepite() {
        long compraId = comprar(10, "F-4").compra().getCompraId();

        CompraService.Cancelacion cancelacion = compraService.cancelar(compraId, 1L, "factura errónea");

        assertEquals(EstadoCompra.CANCELADA, cancelacion.compra().getEstado());
        assertEquals(2, existencias(martillo));
        assertTrue(compraService.obtener(compraId).cuentas().stream()
                .allMatch(c -> c.getEstado() == EstadoCuentaPorPagar.CANCELADA));
        assertThrows(ReglaNegocioException.class, () -> compraService.cancelar(compraId, 1L, "otra vez"));
        assertThrows(NoEncontradoException.class,
                () -> cuentaService.pendientes(proveedor.getProveedorId(), null, null, null));
    }

    @Test
    void elInteresPasaALaSiguienteCuentaYSePagaAntesQueElCapital() {
        List<CuentaPorPagar> cuentas = comprar(9, "F-5").cuentas();
        long primera = cuentas.get(0).getCuentaPorPagarId();
        long segunda = cuentas.get(1).getCuentaPorPagarId();
        em.find(CuentaPorPagar.class, primera).setFechaLimite(LocalDate.now().minusDays(1));
        em.flush();

        CuentaPorPagar conInteres = cuentaService.obtener(segunda);
        assertDinero("30.00", conInteres.getInteresAcumulado());
        assertDinero("30.00", cuentaService.obtener(segunda).getInteresAcumulado());

        PagoProveedorService.Resultado pago = pagoService.registrar(new PagoProveedorService.Solicitud(
                proveedor.getProveedorId(), 1L,
                List.of(new PagoProveedorService.Solicitud.Aplicacion(segunda, new BigDecimal("100.00")),
                        new PagoProveedorService.Solicitud.Aplicacion(primera, new BigDecimal("300.00")))));

        assertDinero("400.00", pago.pago().getMonto());
        assertDinero("30.00", pago.cuentas().get(1).getAplicadoInteres());
        assertDinero("70.00", pago.cuentas().get(1).getAplicadoCapital());
        assertEquals(EstadoCuentaPorPagar.PAGADA, cuentaService.obtener(primera).getEstado());
        assertEquals(EstadoCuentaPorPagar.PARCIAL, cuentaService.obtener(segunda).getEstado());
    }

    @Test
    void laConsultaDeComprasNoSumaLasCanceladas() {
        comprar(5, "F-6");
        long cancelada = comprar(3, "F-7").compra().getCompraId();
        compraService.cancelar(cancelada, 1L, "duplicada");

        CompraService.Consulta consulta = compraService.consultar(LocalDate.now(), LocalDate.now(),
                proveedor.getProveedorId(), null, martillo, null);

        assertEquals(2, consulta.compras().size());
        assertDinero("500.00", consulta.importeTotal());
        assertDinero("300.00", consulta.importeCancelado());
        assertEquals(5, consulta.cantidadTotalArticulo());
    }

    @Test
    void bajoStockSaleDeInventarioFiltradoPorProveedor() {
        assertEquals(List.of("COM-A"), proveedorService.bajoStock(proveedor.getProveedorId()).stream()
                .map(a -> a.codigo()).toList());
        assertEquals(2, proveedorService.articulos(proveedor.getProveedorId()).size());
        assertTrue(pinzas > 0);
    }

    @Test
    void noRepiteElRfc() {
        assertThrows(ReglaNegocioException.class,
                () -> proveedorService.registrar(datosProveedor("Otro proveedor", "FCE010101AB1", false, 1)));
    }
}
