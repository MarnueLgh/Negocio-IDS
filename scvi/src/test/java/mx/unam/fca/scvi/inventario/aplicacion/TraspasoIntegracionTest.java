package mx.unam.fca.scvi.inventario.aplicacion;

import mx.unam.fca.scvi.inventario.aplicacion.dto.RecepcionSolicitudDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.TraspasoRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.dto.TraspasoSolicitudDto;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.ExistenciasInsuficientesExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.UbicacionInvalidaExcepcion;
import mx.unam.fca.scvi.inventario.dominio.Almacen;
import mx.unam.fca.scvi.inventario.dominio.Articulo;
import mx.unam.fca.scvi.inventario.dominio.Bodega;
import mx.unam.fca.scvi.inventario.dominio.EstadoMercancia;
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
 * Pruebas de integración de los traspasos (INV-09) con H2. La mercancía entra
 * a la bodega por una recepción real (INV-07) y luego se traspasa a un
 * almacén. Cada prueba corresponde a un criterio de aceptación.
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TraspasoIntegracionTest {

    private static final LocalDate HOY = LocalDate.now(ZoneId.of("America/Mexico_City"));

    @Autowired
    private TraspasoServicio traspasoServicio;

    @Autowired
    private RecepcionServicio recepcionServicio;

    @Autowired
    private ExistenciaUbicacionServicio existenciaUbicacionServicio;

    @Autowired
    private IArticuloRepositorio articuloRepositorio;

    @Autowired
    private IBodegaRepositorio bodegaRepositorio;

    @Autowired
    private IAlmacenRepositorio almacenRepositorio;

    private Articulo articulo;
    private Bodega bodega;
    private Almacen almacenNorte;
    private Almacen almacenSur;

    @BeforeEach
    void prepararDatos() {
        articulo = articuloRepositorio.save(Articulo.builder()
                .nombre("Atún en agua").codigoBarras("7500900000009").marca("Dolores")
                .proveedor("Abarrotes del Centro").unidadMedida("lata").existencias(0)
                .existenciasMinimas(5).existenciasMaximas(200).precio(22.0).costo(15.0)
                .tipo(TipoArticulo.NO_PERECEDERO).build());
        bodega = bodegaRepositorio.save(Bodega.builder().nombre("Bodega INV09").build());
        almacenNorte = almacenRepositorio.save(Almacen.builder().nombre("Almacén Norte INV09").direccion("Norte").build());
        almacenSur = almacenRepositorio.save(Almacen.builder().nombre("Almacén Sur INV09").direccion("Sur").build());

        RecepcionSolicitudDto recepcion = new RecepcionSolicitudDto();
        recepcion.setArticuloId(articulo.getArticuloId());
        recepcion.setBodegaId(bodega.getBodegaId());
        recepcion.setCantidad(50);
        recepcion.setFechaRecepcion(HOY);
        recepcion.setUbicacion("Pasillo A");
        recepcion.setEstado(EstadoMercancia.BUENO);
        recepcionServicio.registrarRecepcion(recepcion);
    }

    private TraspasoSolicitudDto solicitud(Long bodegaOrigen, Long almacenOrigen, Long destino, int cantidad) {
        return TraspasoSolicitudDto.builder()
                .articuloId(articulo.getArticuloId()).bodegaOrigenId(bodegaOrigen).almacenOrigenId(almacenOrigen)
                .almacenDestinoId(destino).cantidad(cantidad).fechaTraspaso(HOY)
                .encargado("Zurisadai González").motivo("Surtir piso de venta").build();
    }

    @Test
    void traspasoConStockSuficiente_descuentaOrigenYSumaDestino() {
        TraspasoRespuestaDto resultado = traspasoServicio.registrarTraspaso(
                solicitud(bodega.getBodegaId(), null, almacenNorte.getAlmacenId(), 20));

        assertEquals(30, resultado.getExistenciasOrigen());
        assertEquals(20, resultado.getExistenciasDestino());
        assertEquals(30, existenciaUbicacionServicio.consultar(articulo.getArticuloId(), new Ubicacion(bodega, null)));
        assertEquals(50, articuloRepositorio.findById(articulo.getArticuloId()).orElseThrow().getExistencias());
    }

    @Test
    void cantidadMayorALaDisponible_lanzaExistenciasInsuficientesYNoMueveNada() {
        assertThrows(ExistenciasInsuficientesExcepcion.class, () -> traspasoServicio.registrarTraspaso(
                solicitud(bodega.getBodegaId(), null, almacenNorte.getAlmacenId(), 51)));

        assertEquals(50, existenciaUbicacionServicio.consultar(articulo.getArticuloId(), new Ubicacion(bodega, null)));
        assertEquals(0, existenciaUbicacionServicio.consultar(articulo.getArticuloId(), new Ubicacion(null, almacenNorte)));
    }

    @Test
    void traspasoEntreAlmacenes_quedaRegistradoConTodosLosDatos() {
        traspasoServicio.registrarTraspaso(solicitud(bodega.getBodegaId(), null, almacenNorte.getAlmacenId(), 10));

        TraspasoRespuestaDto resultado = traspasoServicio.registrarTraspaso(
                solicitud(null, almacenNorte.getAlmacenId(), almacenSur.getAlmacenId(), 4));
        TraspasoRespuestaDto consultado = traspasoServicio.obtenerTraspaso(resultado.getTraspasoId());

        assertEquals("Almacén Almacén Norte INV09", consultado.getOrigen());
        assertEquals("Almacén Almacén Sur INV09", consultado.getDestino());
        assertEquals(4, consultado.getCantidad());
        assertEquals("Zurisadai González", consultado.getEncargado());
        assertEquals("Surtir piso de venta", consultado.getMotivo());
        assertEquals(6, resultado.getExistenciasOrigen());
    }

    @Test
    void mismoAlmacenOrigenYDestino_lanzaUbicacionInvalida() {
        assertThrows(UbicacionInvalidaExcepcion.class, () -> traspasoServicio.registrarTraspaso(
                solicitud(null, almacenNorte.getAlmacenId(), almacenNorte.getAlmacenId(), 1)));
    }
}
