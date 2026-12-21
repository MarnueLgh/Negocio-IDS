package mx.unam.fca.scvi.compras.api;

import mx.unam.fca.scvi.ventas.common.GlobalExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Respuestas de error de Compras, con el mismo formato que Ventas (hereda sus manejadores sin modificarlos).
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
@RestControllerAdvice(basePackages = "mx.unam.fca.scvi.compras")
public class ComprasExceptionHandler extends GlobalExceptionHandler {
}
