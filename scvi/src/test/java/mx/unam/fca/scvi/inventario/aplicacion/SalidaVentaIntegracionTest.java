package mx.unam.fca.scvi.inventario.aplicacion;

import mx.unam.fca.scvi.inventario.aplicacion.dto.AjusteSolicitudDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.RecepcionSolicitudDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.TraspasoSolicitudDto;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.ExistenciasInsuficientesExcepcion;
import mx.unam.fca.scvi.inventario.dominio.Almacen;
import mx.unam.fca.scvi.inventario.dominio.Articulo;
import mx.unam.fca.scvi.inventario.dominio.Bodega;
import mx.unam.fca.scvi.inventario.dominio.EstadoMercancia;
import mx.unam.fca.scvi.inventario.dominio.TipoAjuste;
import mx.unam.fca.scvi.inventario.dominio.TipoArticulo;
import mx.unam.fca.scvi.inventario.dominio.Ubicacion;
import mx.unam.fca.scvi.inventario.infraestructura.IAlmacenRepositorio;
import mx.unam.fca.scvi.inventario.infraestructura.IArticuloRepositorio;
import mx.unam.fca.scvi.inventario.infraestructura.IBodegaRepositorio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Pruebas de integración de INV-15 con H2: la venta sale del almacén que la
 * surte y del total del artículo, y los ajustes mantienen sincronizada la
 * bodega. Flujo completo recepción → traspaso → venta.
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SalidaVentaIntegracionTest {

    private static final LocalDate HOY = LocalDate.now(ZoneId.of("America/Mexico_City"));

    @Autowired private InventarioAPI inventarioAPI;
    @Autowired private RecepcionServicio recepcionServicio;
    @Autowired private TraspasoServicio traspasoServicio;
    @Autowired private AjusteInventarioServicio ajusteServicio;
    @Autowired private ExistenciaUbicacionServicio existenciaUbicacionServicio;
    @Autowired private IArticuloRepositorio articuloRepositorio;
    @Autowired private IBodegaRepositorio bodegaRepositorio;
    @Autowired private IAlmacenRepositorio almacenRepositorio;

    private Articulo articulo;
    private Bodega bodega;
    private Almacen almacen;

    @BeforeEach
    void prepararFlujo() {
        articulo = articuloRepositorio.save(Articulo.builder()
                .nombre("Café molido").codigoBarras("7501500000015").marca("Marca INV15")
                .proveedor("Cafetalera del Sur").unidadMedida("bolsa").existencias(0)
                .existenciasMinimas(10).existenciasMaximas(200).precio(95.0).costo(70.0)
                .tipo(TipoArticulo.NO_PERECEDERO).build());
        bodega = bodegaRepositorio.save(Bodega.builder().nombre("Bodega INV15").build());
        almacen = almacenRepositorio.save(Almacen.builder().nombre("Almacén INV15").direccion("Centro").build());

        RecepcionSolicitudDto recepcion = new RecepcionSolicitudDto();
        recepcion.setArticuloId(articulo.getArticuloId());
        recepcion.setBodegaId(bodega.getBodegaId());
        recepcion.setCantidad(50);
        recepcion.setFechaRecepcion(HOY);
        recepcion.setUbicacion("Pasillo C");
        recepcion.setEstado(EstadoMercancia.BUENO);
        recepcionServicio.registrarRecepcion(recepcion);

        traspasoServicio.registrarTraspaso(TraspasoSolicitudDto.builder()
                .articuloId(articulo.getArticuloId()).bodegaOrigenId(bodega.getBodegaId())
                .almacenDestinoId(almacen.getAlmacenId()).cantidad(20).fechaTraspaso(HOY)
                .encargado("Isis Islas").motivo("Surtir ventas").build());
    }

    private int enAlmacen() {
        return existenciaUbicacionServicio.consultar(articulo.getArticuloId(), new Ubicacion(null, almacen));
    }

    private int total() {
        return articuloRepositorio.findById(articulo.getArticuloId()).orElseThrow().getExistencias();
    }

    @Test
    void ventaConStockEnAlmacen_descuentaAlmacenYTotal() {
        int restantes = inventarioAPI.registrarSalidaVenta(articulo.getArticuloId(), almacen.getAlmacenId(), 5);

        assertEquals(45, restantes);
        assertEquals(45, total());
        assertEquals(15, enAlmacen());
    }

    @Test
    void ventaMayorAloDelAlmacen_lanzaExistenciasInsuficientesYNoDescuenta() {
        assertThrows(ExistenciasInsuficientesExcepcion.class,
                () -> inventarioAPI.registrarSalidaVenta(articulo.getArticuloId(), almacen.getAlmacenId(), 21));

        assertEquals(50, total());
        assertEquals(20, enAlmacen());
    }

    @Test
    void ajusteDeSalidaEnBodega_tambienDescuentaLaBodega() {
        AjusteSolicitudDto ajuste = new AjusteSolicitudDto();
        ajuste.setArticuloId(articulo.getArticuloId());
        ajuste.setBodegaId(bodega.getBodegaId());
        ajuste.setTipo(TipoAjuste.DECREMENTO);
        ajuste.setCantidad(10);
        ajuste.setFechaAjuste(HOY);
        ajuste.setEncargado("Oscar González");
        ajuste.setMotivo("Merma por humedad");

        ajusteServicio.registrarAjuste(ajuste);

        assertEquals(20, existenciaUbicacionServicio.consultar(articulo.getArticuloId(), new Ubicacion(bodega, null)));
        assertEquals(40, total());
    }
}
