package mx.unam.fca.scvi.inventario.aplicacion;

import mx.unam.fca.scvi.inventario.aplicacion.dto.ArticuloBajaSolicitudDto;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.ArticuloNoEncontradoExcepcion;
import mx.unam.fca.scvi.inventario.dominio.Articulo;
import mx.unam.fca.scvi.inventario.dominio.TipoArticulo;
import mx.unam.fca.scvi.inventario.infraestructura.IArticuloRepositorio;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prueba de integración de INV-05 con H2: después de la baja el artículo
 * sigue en la base (historial intacto) pero ya no admite operaciones nuevas.
 *
 * @author Islas López Isis Jezabel Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class BajaArticuloIntegracionTest {

    @Autowired
    private ArticuloServicio articuloServicio;

    @Autowired
    private InventarioAPI inventarioAPI;

    @Autowired
    private IArticuloRepositorio articuloRepositorio;

    @Test
    void articuloDadoDeBaja_noAdmiteSalidasYSigueConsultable() {
        // Arrange
        Articulo articulo = articuloRepositorio.save(Articulo.builder()
                .nombre("Frijol negro").codigoBarras("7500000000505").marca("La Costeña")
                .proveedor("Abarrotes del Centro").unidadMedida("kg").existencias(20)
                .existenciasMinimas(5).existenciasMaximas(60).precio(32.0).costo(25.0)
                .tipo(TipoArticulo.NO_PERECEDERO).build());

        // Act
        articuloServicio.darDeBajaArticulo(articulo.getArticuloId(), new ArticuloBajaSolicitudDto("Descontinuado"));

        // Assert
        assertThrows(ArticuloNoEncontradoExcepcion.class,
                () -> inventarioAPI.descontarExistencias(articulo.getArticuloId(), 1));
        assertTrue(articuloRepositorio.findById(articulo.getArticuloId()).isPresent());
        assertFalse(articuloRepositorio.findById(articulo.getArticuloId()).get().getActivo());
    }
}
