package mx.unam.fca.scvi.inventario.aplicacion.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import mx.unam.fca.scvi.inventario.dominio.TipoAjuste;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas de las reglas de Jakarta Validation de AjusteSolicitudDto (INV-11).
 *
 * @author Islas López Isis Jezabel Equipo 1
 *
 * Fecha creación: 01-12-2026
 *
 * Fecha modificación: 08-12-2026
 */
class AjusteSolicitudDtoTest {

    private static ValidatorFactory fabricaValidadores;
    private static Validator validador;

    @BeforeAll
    static void crearValidador() {
        fabricaValidadores = Validation.buildDefaultValidatorFactory();
        validador = fabricaValidadores.getValidator();
    }

    @AfterAll
    static void cerrarValidador() {
        fabricaValidadores.close();
    }

    private AjusteSolicitudDto crearSolicitudValida() {
        return AjusteSolicitudDto.builder()
                .articuloId(1L)
                .bodegaId(1L)
                .tipo(TipoAjuste.DECREMENTO)
                .cantidad(3)
                .fechaAjuste(LocalDate.now())
                .encargado("Carlos Mendoza")
                .motivo("Merma detectada en conteo cíclico")
                .ubicacion("Pasillo 2, Anaquel A")
                .build();
    }

    private String obtenerUnicoMensaje(AjusteSolicitudDto solicitud) {
        var violaciones = validador.validate(solicitud);
        assertEquals(1, violaciones.size(), () -> "Violaciones: " + violaciones);
        return violaciones.iterator().next().getMessage();
    }

    @Test
    void solicitudCompletaNoTieneViolaciones() {
        assertTrue(validador.validate(crearSolicitudValida()).isEmpty());
    }

    @Test
    void solicitudSinUbicacionOpcionalEsValida() {
        AjusteSolicitudDto solicitud = crearSolicitudValida();
        solicitud.setUbicacion(null);

        assertTrue(validador.validate(solicitud).isEmpty());
    }

    @Test
    void fechaAjusteNulaEsInvalida() {
        AjusteSolicitudDto solicitud = crearSolicitudValida();
        solicitud.setFechaAjuste(null);

        assertEquals("La fecha de ajuste es obligatoria", obtenerUnicoMensaje(solicitud));
    }

    @Test
    void encargadoEnBlancoEsInvalido() {
        AjusteSolicitudDto solicitud = crearSolicitudValida();
        solicitud.setEncargado("   ");

        assertEquals("El encargado es obligatorio", obtenerUnicoMensaje(solicitud));
    }

    @Test
    void motivoEnBlancoEsInvalido() {
        AjusteSolicitudDto solicitud = crearSolicitudValida();
        solicitud.setMotivo("");

        assertEquals("El motivo del ajuste es obligatorio", obtenerUnicoMensaje(solicitud));
    }

    @Test
    void cantidadCeroEsInvalida() {
        AjusteSolicitudDto solicitud = crearSolicitudValida();
        solicitud.setCantidad(0);

        assertEquals("La cantidad debe ser mayor que cero", obtenerUnicoMensaje(solicitud));
    }

    @Test
    void cantidadNegativaEsInvalida() {
        AjusteSolicitudDto solicitud = crearSolicitudValida();
        solicitud.setCantidad(-2);

        assertEquals("La cantidad debe ser mayor que cero", obtenerUnicoMensaje(solicitud));
    }

    @Test
    void tipoNuloEsInvalido() {
        AjusteSolicitudDto solicitud = crearSolicitudValida();
        solicitud.setTipo(null);

        assertEquals("El tipo de ajuste es obligatorio", obtenerUnicoMensaje(solicitud));
    }
}
