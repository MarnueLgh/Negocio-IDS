package mx.unam.fca.scvi.inventario.aplicacion;

import mx.unam.fca.scvi.inventario.aplicacion.dto.ArticuloRespuestaDto;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.ReglaNegocioInventarioExcepcion;
import mx.unam.fca.scvi.inventario.dominio.Articulo;
import mx.unam.fca.scvi.inventario.dominio.TipoArticulo;
import mx.unam.fca.scvi.inventario.infraestructura.IArticuloRepositorio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas de la consulta de inventario con filtros (INV-12) contra H2, para
 * comprobar que la consulta JPQL funciona de verdad con filtros vacíos y
 * combinados. Cada prueba es un criterio de aceptación.
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ConsultaInventarioIntegracionTest {

    private static final LocalDate HOY = LocalDate.now(ZoneId.of("America/Mexico_City"));

    @Autowired
    private ArticuloServicio articuloServicio;

    @Autowired
    private IArticuloRepositorio articuloRepositorio;

    private Articulo leche;

    private Articulo guardar(String nombre, String codigo, String marca, TipoArticulo tipo, LocalDate caducidad) {
        return articuloRepositorio.save(Articulo.builder()
                .nombre(nombre).codigoBarras(codigo).marca(marca).proveedor("Proveedora INV12")
                .unidadMedida("pieza").existencias(12).existenciasMinimas(3).existenciasMaximas(40)
                .precio(28.0).costo(20.0).tipo(tipo).fechaCaducidad(caducidad).build());
    }

    @BeforeEach
    void prepararDatos() {
        leche = guardar("Leche entera INV12", "7501200000001", "MarcaUnoINV12", TipoArticulo.PERECEDERO, HOY.plusDays(15));
        guardar("Yogur natural INV12", "7501200000002", "MarcaUnoINV12", TipoArticulo.PERECEDERO, HOY.plusDays(90));
        guardar("Jabón de barra INV12", "7501200000003", "MarcaDosINV12", TipoArticulo.NO_PERECEDERO, null);
    }

    @Test
    void filtrarPorMarca_soloRegresaEsaMarcaConExistencias() {
        List<ArticuloRespuestaDto> resultado = articuloServicio.consultarArticulos(null, null, null, "marcaunoinv12", null);

        assertEquals(2, resultado.size());
        assertTrue(resultado.stream().allMatch(a -> a.getMarca().equals("MarcaUnoINV12") && a.getExistencias() == 12));
    }

    @Test
    void perecederoQueCaducaEn15Dias_apareceMarcado() {
        List<ArticuloRespuestaDto> resultado = articuloServicio.consultarArticulos(null, "INV12", null, null, 30);

        assertEquals(1, resultado.size());
        assertEquals(leche.getArticuloId(), resultado.get(0).getArticuloId());
        assertTrue(resultado.get(0).isProximoACaducar());
    }

    @Test
    void filtroSinCoincidencias_regresaListaVacia() {
        List<ArticuloRespuestaDto> resultado = articuloServicio.consultarArticulos(null, "no existe INV12", null, null, null);

        assertTrue(resultado.isEmpty());
    }

    @Test
    void filtrarPorIdYProveedor_combinaFiltros() {
        List<ArticuloRespuestaDto> resultado = articuloServicio.consultarArticulos(
                leche.getArticuloId(), null, "proveedora", null, null);

        assertEquals(1, resultado.size());
        assertFalse(articuloServicio.consultarArticulos(null, "Jabón", null, null, null).get(0).isProximoACaducar());
    }

    @Test
    void diasCaducidadNegativos_lanzaReglaNegocio() {
        assertThrows(ReglaNegocioInventarioExcepcion.class,
                () -> articuloServicio.consultarArticulos(null, null, null, null, -1));
    }
}
