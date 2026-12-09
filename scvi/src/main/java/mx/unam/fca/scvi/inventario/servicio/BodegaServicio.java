package mx.unam.fca.scvi.inventario.servicio;

import mx.unam.fca.scvi.inventario.modelo.Bodega;
import mx.unam.fca.scvi.inventario.repositorio.IBodegaRepositorio;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Servicio principal para la gestión de reglas de negocio de Bodegas (INV-01).
 *
 * Subsistema: Inventario.
 *
 * @author González Cruz Daniel Equipo 3
 *
 * Fecha creación: 10-11-2026
 *
 * Fecha modificación: 08-12-2026
 */
@Service
public class BodegaServicio {

    private final IBodegaRepositorio bodegaRepositorio;

    @Autowired
    public BodegaServicio(IBodegaRepositorio bodegaRepositorio) {
        this.bodegaRepositorio = bodegaRepositorio;
    }

    /**
     * Valida y registra una nueva bodega en el sistema.
     * Siempre crea una bodega nueva: ignora el identificador que se reciba.
     *
     * @param bodega Objeto bodega con los datos de entrada.
     * @return La bodega persistida con su identificador único.
     * @throws IllegalArgumentException si los datos son inválidos o el nombre ya existe.
     */
    @Transactional
    public Bodega registrarBodega(Bodega bodega) {
        if (bodega.getNombre() == null || bodega.getNombre().trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre de la bodega es un campo obligatorio.");
        }

        if (bodegaRepositorio.existsByNombre(bodega.getNombre())) {
            throw new IllegalArgumentException("Ya existe una bodega registrada con el nombre proporcionado.");
        }

        bodega.setBodegaId(null);
        return bodegaRepositorio.save(bodega);
    }

    /**
     * Recupera el listado completo de bodegas registradas.
     *
     * @return lista de bodegas; vacía si no hay ninguna.
     */
    @Transactional(readOnly = true)
    public List<Bodega> listarBodegas() {
        return bodegaRepositorio.findAll();
    }

    /**
     * Consulta una bodega específica mediante su identificador.
     *
     * @param id identificador de la bodega.
     * @return bodega encontrada.
     * @throws IllegalArgumentException si no existe.
     */
    @Transactional(readOnly = true)
    public Bodega consultarBodega(Long id) {
        return bodegaRepositorio.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró ninguna bodega con el identificador: " + id));
    }
}
