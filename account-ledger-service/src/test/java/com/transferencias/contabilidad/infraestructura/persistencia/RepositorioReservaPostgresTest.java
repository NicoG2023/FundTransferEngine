package com.transferencias.contabilidad.infraestructura.persistencia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.transferencias.contabilidad.dominio.modelo.Reserva;
import com.transferencias.contabilidad.dominio.modelo.enums.EstadoReserva;
import com.transferencias.contabilidad.infraestructura.persistencia.repositorios.RepositorioReservaPostgres;

import io.quarkus.test.TestReactiveTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.vertx.RunOnVertxContext;
import io.quarkus.test.vertx.UniAsserter;
import jakarta.inject.Inject;

@QuarkusTest
class RepositorioReservaPostgresTest {

    @Inject
    RepositorioReservaPostgres repositorioReserva;

    @Test
    @RunOnVertxContext
    @TestReactiveTransaction
    void deberiaGuardarYBuscarReservaPorTransaccion(UniAsserter asserter) {
        String idTransaccion = "TX-001";

        Reserva reserva = new Reserva(
                "RES-001",
                idTransaccion,
                "ACC-100",
                "ACC-200",
                new BigDecimal("100.00")
        );

        asserter.execute(() ->
                repositorioReserva.guardar(reserva)
        );

        asserter.assertThat(
                () -> repositorioReserva.buscarPorIdTransaccion(idTransaccion),
                resultado -> {
                    assertTrue(resultado.isPresent());

                    Reserva reservaEncontrada = resultado.get();

                    assertEquals("RES-001", reservaEncontrada.getId());
                    assertEquals("TX-001", reservaEncontrada.getIdTransaccion());
                    assertEquals("ACC-100", reservaEncontrada.getCuentaOrigen());
                    assertEquals("ACC-200", reservaEncontrada.getCuentaDestino());

                    assertEquals(
                            new BigDecimal("100.00"),
                            reservaEncontrada.getMonto()
                    );

                    assertEquals(
                            EstadoReserva.RESERVADA,
                            reservaEncontrada.getEstado()
                    );
                }
        );
    }

    @Test
    @RunOnVertxContext
    @TestReactiveTransaction
    void deberiaActualizarEstadoDeReserva(UniAsserter asserter) {
        Reserva reserva = new Reserva(
                "RES-002",
                "TX-002",
                "ACC-100",
                "ACC-200",
                new BigDecimal("100.00")
        );

        asserter.execute(() -> repositorioReserva.guardar(reserva));

        asserter.execute(() -> {
            reserva.confirmar();

            return repositorioReserva.guardar(reserva);
        });

        asserter.assertThat(
                () -> repositorioReserva.buscarPorIdTransaccion("TX-002"),
                resultado -> {
                    assertTrue(resultado.isPresent());

                    Reserva actualizada = resultado.get();

                    assertEquals(
                            EstadoReserva.CONFIRMADA,
                            actualizada.getEstado()
                    );
                }
        );
    }
}
