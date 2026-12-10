package mx.unam.fca.scvi.inventario.aplicacion;

import lombok.RequiredArgsConstructor;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.AlmacenNoEncontradoExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.BodegaNoEncontradaExcepcion;
import mx.unam.fca.scvi.inventario.aplicacion.excepcion.UbicacionInvalidaExcepcion;
import mx.unam.fca.scvi.inventario.dominio.Almacen;
import mx.unam.fca.scvi.inventario.dominio.Bodega;
import mx.unam.fca.scvi.inventario.dominio.Ubicacion;
import mx.unam.fca.scvi.inventario.infraestructura.IAlmacenRepositorio;
import mx.unam.fca.scvi.inventario.infraestructura.IBodegaRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Resuelve y valida la ubicación física (bodega o almacén) que reciben los
 * anaqueles (INV-03), los traspasos (INV-09) y los conteos físicos (INV-10).
 * Concentra la regla "exactamente una ubicación" en un solo lugar.

 * @author González de Santiago Zurisadai Equipo 1
 *
 * Fecha creación: 10-12-2026
 * Fecha modificación: 10-12-2026
 */
@Service
@RequiredArgsConstructor
public class UbicacionServicio {

    private final IBodegaRepositorio bodegaRepositorio;
    private final IAlmacenRepositorio almacenRepositorio;

    /**
     * Valida que venga exactamente una ubicación y que exista.
     *
     * @param bodegaId  identificador de bodega o null.
     * @param almacenId identificador de almacén o null.
     * @return ubicación encontrada.
     * @throws UbicacionInvalidaExcepcion   si vienen las dos o ninguna (400).
     * @throws BodegaNoEncontradaExcepcion  si la bodega no existe (404).
     * @throws AlmacenNoEncontradoExcepcion si el almacén no existe o está inactivo (404).

     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    @Transactional(readOnly = true)
    public Ubicacion resolver(Long bodegaId, Long almacenId) {
        if ((bodegaId == null) == (almacenId == null)) {
            throw new UbicacionInvalidaExcepcion("Indique una bodega o un almacén, pero no ambos");
        }
        if (bodegaId != null) {
            return new Ubicacion(buscarBodega(bodegaId), null);
        }
        return new Ubicacion(null, buscarAlmacen(almacenId));
    }

    /**
     * Busca una bodega por su identificador.
     *
     * @param bodegaId identificador de la bodega.
     * @return bodega encontrada.

     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    public Bodega buscarBodega(Long bodegaId) {
        return bodegaRepositorio.findById(bodegaId)
                .orElseThrow(() -> new BodegaNoEncontradaExcepcion("No existe una bodega con id " + bodegaId));
    }

    /**
     * Busca un almacén activo por su identificador.
     *
     * @param almacenId identificador del almacén.
     * @return almacén encontrado.

     * @author González de Santiago Zurisadai Equipo 1
     *
     * Fecha creación: 10-12-2026
     * Fecha modificación: 10-12-2026
     */
    public Almacen buscarAlmacen(Long almacenId) {
        return almacenRepositorio.findById(almacenId)
                .filter(almacen -> Boolean.TRUE.equals(almacen.getActivo()))
                .orElseThrow(() -> new AlmacenNoEncontradoExcepcion("No existe un almacén activo con id " + almacenId));
    }
}
