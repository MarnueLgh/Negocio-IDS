package mx.unam.fca.scvi.inventario.aplicacion;

import mx.unam.fca.scvi.inventario.aplicacion.dto.AnaquelSolicitudDto;
import mx.unam.fca.scvi.inventario.dominio.Almacen;
import mx.unam.fca.scvi.inventario.dominio.Bodega;
import mx.unam.fca.scvi.inventario.infraestructura.IAlmacenRepositorio;
import mx.unam.fca.scvi.inventario.infraestructura.IBodegaRepositorio;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Prueba de integración de INV-03 con H2: el mismo pasillo y estante puede
 * existir en una bodega y en un almacén distintos, y el filtro por ubicación
 * regresa solo los de esa ubicación.
 *
 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AnaquelIntegracionTest {

    @Autowired
    private AnaquelServicio anaquelServicio;

    @Autowired
    private IBodegaRepositorio bodegaRepositorio;

    @Autowired
    private IAlmacenRepositorio almacenRepositorio;

    @Test
    void mismoPasilloEnBodegaYAlmacen_seGuardanPorSeparado() {
        Bodega bodega = bodegaRepositorio.save(Bodega.builder().nombre("Bodega INV03").build());
        Almacen almacen = almacenRepositorio.save(Almacen.builder().nombre("Almacén INV03").direccion("Coyoacán").build());

        anaquelServicio.registrarAnaquel(new AnaquelSolicitudDto("B", "1", bodega.getBodegaId(), null));
        anaquelServicio.registrarAnaquel(new AnaquelSolicitudDto("B", "1", null, almacen.getAlmacenId()));
        anaquelServicio.registrarAnaquel(new AnaquelSolicitudDto("B", "2", bodega.getBodegaId(), null));

        assertEquals(2, anaquelServicio.listarAnaqueles(bodega.getBodegaId(), null).size());
        assertEquals(1, anaquelServicio.listarAnaqueles(null, almacen.getAlmacenId()).size());
    }
}
