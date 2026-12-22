package mx.unam.fca.scvi.ventas.controller;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.List;
import mx.unam.fca.scvi.ventas.model.Empleado;
import mx.unam.fca.scvi.ventas.model.TipoEmpleado;

/**
 * Cuerpo JSON para registrar/modificar vendedores y cajeros.
 * zonaId es la zona principal y zonaIds, opcional, todas las zonas del vendedor (V-05).
 *
 * Subsistema: Ventas.
 *
 * @author Álvarez Aguilar Saúl Antonio Equipo 2
 * @author Pérez Flores Roberto Carlos Equipo 2
 * @author Pérez Muñoz Diego Equipo 2
 * @author González Cruz Daniel Equipo 3
 *
 * Fecha creación: 15-11-2026
 *
 * Fecha modificación: 21-12-2026
 *
 * Contacto en caso de fallos: Diego_prmz
 */
public record EmpleadoRequest(String nombre, String telefono, String domicilio, BigDecimal porcentajeComision,
                              Long zonaId, Boolean activo, List<Long> zonaIds) {

    public Empleado aEmpleado(TipoEmpleado tipo) {
        return new Empleado(null, nombre, telefono, domicilio, tipo, porcentajeComision, true, zonaId,
                zonaIds == null ? null : new LinkedHashSet<>(zonaIds));
    }
}
