package com.transferencias.contabilidad.infraestructura.persistencia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import com.transferencias.contabilidad.dominio.modelo.enums.EstadoReserva;
import com.transferencias.contabilidad.dominio.modelo.Reserva;
import com.transferencias.contabilidad.infraestructura.persistencia.repositorios.RepositorioReservaPostgres;
import io.quarkus.test.TestReactiveTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.vertx.RunOnVertxContext;
import io.quarkus.test.vertx.UniAsserter;
import jakarta.inject.Inject;

@QuarkusTest
class RepositorioReservaPostgresTest {

    @Inject
    RepositorioReservaPostgres repositorio;

    @Test
    @RunOnVertxContext
    @TestReactiveTransaction
    void deberiaGuardarYBuscarReservaPorTransaccion(UniAsserter asserter) {
        Reserva reserva = new Reserva("RES-001","TX-001","ACC-100","ACC-200",new BigDecimal("100.00"));

        asserter.execute(()-> repositorio.guardar(reserva));
        asserter.assertThat(() -> repositorio.buscarPorIdTransaccion("TX-001"),resultado -> {
                    assertTrue(resultado.isPresent());
                    Reserva encontrada = resultado.get();

                    assertEquals("RES-001", encontrada.getId());
                    assertEquals("TX-001", encontrada.getIdTransaccion());
                    assertEquals("ACC-100", encontrada.getCuentaOrigen());
                    assertEquals("ACC-200", encontrada.getCuentaDestino());
                    assertEquals(new BigDecimal("100.00"), encontrada.getMonto());
                    assertEquals(EstadoReserva.RESERVADA, encontrada.getEstado());
                }
        );
    }

    @Test
    @RunOnVertxContext
    @TestReactiveTransaction
    void deberiaActualizarEstadoDeReserva(UniAsserter asserter) {
        Reserva reserva = new Reserva("RES-002","TX-002","ACC-100","ACC-200",new BigDecimal("100.00"));

        asserter.execute(()-> repositorio.guardar(reserva));
        asserter.execute(() -> {
            reserva.confirmar();
            return repositorio.guardar(reserva);
        });

        asserter.assertThat(()-> repositorio.buscarPorIdTransaccion("TX-002"), resultado -> {
            assertTrue(resultado.isPresent());
            Reserva encontrada= resultado.get();

            assertEquals(EstadoReserva.CONFIRMADA,encontrada.getEstado());
        });
    }
}
