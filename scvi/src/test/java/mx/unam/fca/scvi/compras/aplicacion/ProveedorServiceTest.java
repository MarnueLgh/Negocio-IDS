package mx.unam.fca.scvi.compras.aplicacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import mx.unam.fca.scvi.compras.dominio.ArticuloCompra;
import mx.unam.fca.scvi.compras.dominio.Proveedor;
import mx.unam.fca.scvi.compras.infraestructura.ProveedorDao;
import mx.unam.fca.scvi.inventario.aplicacion.dto.ArticuloSolicitudDto;
import mx.unam.fca.scvi.ventas.common.NoEncontradoException;
import mx.unam.fca.scvi.ventas.common.ReglaNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

/**
 * Pruebas unitarias de ProveedorService (COM-01 a COM-07 y COM-09). Se simulan el DAO de proveedores y
 * la conexión con Inventario con Mockito.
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
class ProveedorServiceTest {

    @Mock
    private ProveedorDao proveedorDao;

    @Mock
    private InventarioComprasGateway inventario;

    @InjectMocks
    private ProveedorService proveedorService;

    private Proveedor datos(int diasCredito, int parcialidades) {
        return new Proveedor(null, " Ferretera del Centro ", "Av. Universidad 3000", "5512345678",
                "fce010203ab1", "Ana López", "BBVA", "0123456789", new BigDecimal("50000"), diasCredito,
                false, null, parcialidades, false, null, null);
    }

    private Proveedor activo(long id, String nombre) {
        return new Proveedor(id, nombre, "Domicilio", "5512345678", "FCE010203AB1", "Ana", "BBVA",
                "0123456789", BigDecimal.ZERO, 30, false, BigDecimal.ZERO, 1, true, null, null);
    }

    private ArticuloCompra articulo(long id, String proveedor) {
        return new ArticuloCompra(id, "COD-" + id, "Artículo " + id, proveedor, BigDecimal.TEN, 1, 5, 100, true);
    }

    @Test
    void registrar_datosValidos_normalizaYGuardaActivo() {
        // Dado un proveedor nuevo con RFC en minúsculas y nombre con espacios
        when(proveedorDao.buscarPorRfc("FCE010203AB1")).thenReturn(Optional.empty());
        when(proveedorDao.buscarPorNombre("Ferretera del Centro")).thenReturn(Optional.empty());
        when(proveedorDao.insertarProveedor(any())).thenAnswer(i -> i.getArgument(0));

        // Cuando se registra
        Proveedor guardado = proveedorService.registrar(datos(0, 5));

        // Entonces se guarda normalizado, activo y sin parcialidades porque no da crédito
        assertEquals("Ferretera del Centro", guardado.getNombre());
        assertEquals("FCE010203AB1", guardado.getRfc());
        assertTrue(guardado.isActivo());
        assertEquals(1, guardado.getNumeroParcialidades());
    }

    @Test
    void registrar_rfcDeOtroProveedor_lanzaReglaNegocioYNoGuarda() {
        when(proveedorDao.buscarPorRfc("FCE010203AB1")).thenReturn(Optional.of(activo(9L, "Otro")));

        assertThrows(ReglaNegocioException.class, () -> proveedorService.registrar(datos(0, 1)));
        verify(proveedorDao, never()).insertarProveedor(any());
    }

    @Test
    void registrar_rfcConFormatoInvalido_lanzaReglaNegocioSinConsultarLaBase() {
        Proveedor invalido = datos(0, 1);
        invalido.setRfc("123");

        assertThrows(ReglaNegocioException.class, () -> proveedorService.registrar(invalido));
        verifyNoInteractions(proveedorDao);
    }

    @Test
    void registrar_cobraInteresesSinTasa_lanzaReglaNegocio() {
        Proveedor sinTasa = datos(30, 2);
        sinTasa.setCobraIntereses(true);

        assertThrows(ReglaNegocioException.class, () -> proveedorService.registrar(sinTasa));
        verifyNoInteractions(proveedorDao);
    }

    @Test
    void registrar_treintaYSeisParcialidades_seAceptaYTreintaYSieteNo() {
        // Caso límite: 36 es el máximo permitido
        when(proveedorDao.buscarPorRfc(any())).thenReturn(Optional.empty());
        when(proveedorDao.buscarPorNombre(any())).thenReturn(Optional.empty());
        when(proveedorDao.insertarProveedor(any())).thenAnswer(i -> i.getArgument(0));

        assertEquals(36, proveedorService.registrar(datos(30, 36)).getNumeroParcialidades());
        assertThrows(ReglaNegocioException.class, () -> proveedorService.registrar(datos(30, 37)));
    }

    @Test
    void registrar_errorDeBaseDeDatos_propagaLaExcepcion() {
        when(proveedorDao.buscarPorRfc(any())).thenReturn(Optional.empty());
        when(proveedorDao.buscarPorNombre(any())).thenReturn(Optional.empty());
        when(proveedorDao.insertarProveedor(any())).thenThrow(new DataIntegrityViolationException("uqProveedorRfc"));

        assertThrows(DataIntegrityViolationException.class, () -> proveedorService.registrar(datos(0, 1)));
    }

    @Test
    void baja_proveedorActivo_haceBajaLogicaConUsuario() {
        when(proveedorDao.buscarPorId(1L)).thenReturn(Optional.of(activo(1L, "Ferretera del Centro")));

        proveedorService.baja(1L, 7L);

        verify(proveedorDao).borrarProveedor(eq(1L), eq(7L), any(LocalDateTime.class));
    }

    @Test
    void baja_proveedorInexistente_lanzaNoEncontrado() {
        when(proveedorDao.buscarPorId(99L)).thenReturn(Optional.empty());

        assertThrows(NoEncontradoException.class, () -> proveedorService.baja(99L, 7L));
        verify(proveedorDao, never()).borrarProveedor(anyLong(), anyLong(), any());
    }

    @Test
    void bajoStock_conProveedor_filtraPorNombreSinImportarMayusculas() {
        when(proveedorDao.buscarPorId(1L)).thenReturn(Optional.of(activo(1L, "Ferretera del Centro")));
        when(inventario.listarBajoStock()).thenReturn(List.of(articulo(1, "FERRETERA DEL CENTRO "),
                articulo(2, "Otra empresa")));

        List<ArticuloCompra> resultado = proveedorService.bajoStock(1L);

        assertEquals(1, resultado.size());
        assertEquals(1L, resultado.get(0).articuloId());
    }

    @Test
    void listar_sinProveedores_lanzaNoEncontrado() {
        when(proveedorDao.listarActivos()).thenReturn(List.of());

        assertThrows(NoEncontradoException.class, () -> proveedorService.listar());
    }

    @Test
    void registrarArticulo_conExistencias_lanzaReglaNegocioSinLlamarAInventario() {
        when(proveedorDao.buscarPorId(1L)).thenReturn(Optional.of(activo(1L, "Ferretera del Centro")));
        ArticuloSolicitudDto solicitud = new ArticuloSolicitudDto();
        solicitud.setExistencias(5);

        assertThrows(ReglaNegocioException.class, () -> proveedorService.registrarArticulo(1L, solicitud));
        verifyNoInteractions(inventario);
    }

    @Test
    void registrarArticulo_nuevo_seRegistraConElNombreDelProveedor() {
        when(proveedorDao.buscarPorId(1L)).thenReturn(Optional.of(activo(1L, "Ferretera del Centro")));
        when(inventario.registrarArticulo(any())).thenReturn(articulo(3, "Ferretera del Centro"));
        ArticuloSolicitudDto solicitud = new ArticuloSolicitudDto();
        solicitud.setExistencias(0);
        solicitud.setProveedor("lo que mande el cliente");

        proveedorService.registrarArticulo(1L, solicitud);

        ArgumentCaptor<ArticuloSolicitudDto> enviado = ArgumentCaptor.forClass(ArticuloSolicitudDto.class);
        verify(inventario).registrarArticulo(enviado.capture());
        assertEquals("Ferretera del Centro", enviado.getValue().getProveedor());
    }
}
