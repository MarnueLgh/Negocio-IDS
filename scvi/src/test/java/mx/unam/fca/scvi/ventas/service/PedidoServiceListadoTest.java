package mx.unam.fca.scvi.ventas.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import mx.unam.fca.scvi.ventas.common.NoEncontradoException;
import mx.unam.fca.scvi.ventas.dao.PedidoDao;
import mx.unam.fca.scvi.ventas.model.EstadoPedido;
import mx.unam.fca.scvi.ventas.model.ResumenPedido;
import mx.unam.fca.scvi.ventas.model.SentidoOrden;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Pruebas unitarias de PedidoService para V-37 (listar pedidos generales), con el DAO simulado.
 *
 * Subsistema: Ventas.
 *
 * @author González Cruz Daniel Equipo 3
 *
 * Fecha creación: 08-12-2026
 *
 * Fecha modificación: 08-12-2026
 */
@ExtendWith(MockitoExtension.class)
class PedidoServiceListadoTest {

    @Mock
    private PedidoDao pedidoDao;
    @InjectMocks
    private PedidoService pedidoService;

    /**
     * Devuelve los pedidos en el sentido solicitado.
     *
     * @param sentido sentido del orden cronológico.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @ParameterizedTest
    @EnumSource(SentidoOrden.class)
    void listaLosPedidosEnElSentidoSolicitado(SentidoOrden sentido) {
        List<ResumenPedido> pedidos = List.of(new ResumenPedido(1L, 2L, "Cliente", LocalDate.of(2026, 12, 1),
                new BigDecimal("116.00"), EstadoPedido.CANCELADO));
        when(pedidoDao.listar(sentido)).thenReturn(pedidos);

        assertEquals(pedidos, pedidoService.listar(sentido));
    }

    /**
     * Sin pedidos registrados avisa que no hay datos, como las demás consultas de Ventas.
     *
     * @author González Cruz Daniel Equipo 3
     *
     * Fecha creación: 08-12-2026
     *
     * Fecha modificación: 08-12-2026
     */
    @Test
    void avisaCuandoNoHayPedidos() {
        when(pedidoDao.listar(SentidoOrden.DESCENDENTE)).thenReturn(List.of());

        assertThrows(NoEncontradoException.class, () -> pedidoService.listar(SentidoOrden.DESCENDENTE));
    }
}
