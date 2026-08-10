package com.transferencias.contabilidad.aplicacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import com.transferencias.contabilidad.dominio.modelo.Cuenta;
import com.transferencias.contabilidad.dominio.modelo.enums.EstadoReserva;
import com.transferencias.contabilidad.dominio.modelo.Reserva;
import com.transferencias.contabilidad.dominio.repositorios.RepositorioCuenta;
import com.transferencias.contabilidad.dominio.repositorios.RepositorioReserva;
import io.quarkus.test.TestReactiveTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.vertx.RunOnVertxContext;
import io.quarkus.test.vertx.UniAsserter;
import jakarta.inject.Inject;

//Estos tests basicamente verifican el happy path.
@QuarkusTest
class ServicioContabilidadIntegracionTest {

    @Inject
    ServicioContabilidad servicio;

    @Inject
    RepositorioCuenta repositorioCuenta;

    @Inject
    RepositorioReserva repositorioReserva;

    @Test
    @RunOnVertxContext
    @TestReactiveTransaction
    void deberiaReservarYConfirmarTransferencia(UniAsserter asserter){

        String idTransaccion= "TX-INTEGRACION-001";
        asserter.execute(() -> servicio.reservarFondos(idTransaccion, "ACC-100", "ACC-200", new BigDecimal("100.00")));

        asserter.assertThat(() -> repositorioCuenta.buscarPorId("ACC-100"), resultado -> {
                    assertTrue(resultado.isPresent());
                    Cuenta origen = resultado.get();
                    assertEquals(new BigDecimal("900.00"),origen.getSaldoDisponible());
                    assertEquals(new BigDecimal("100.00"),origen.getSaldoReservado());
                    assertEquals(new BigDecimal("1000.00"),origen.getSaldoTotal());
                }
        );

        asserter.execute(() ->servicio.confirmarTransaccion(idTransaccion));

        asserter.assertThat(() -> repositorioCuenta.buscarPorId("ACC-100"),resultado -> {
                    Cuenta origen = resultado.orElseThrow();
                    assertEquals(new BigDecimal("900.00"),origen.getSaldoDisponible());
                    assertEquals(new BigDecimal("0.00"),origen.getSaldoReservado());
                    assertEquals(new BigDecimal("900.00"),origen.getSaldoTotal());
                }
        );

        asserter.assertThat(() -> repositorioCuenta.buscarPorId("ACC-200"), resultado -> {
                    Cuenta destino = resultado.orElseThrow();
                    assertEquals(new BigDecimal("600.00"),destino.getSaldoDisponible());
                    assertEquals(new BigDecimal("0.00"),destino.getSaldoReservado());
                    assertEquals(new BigDecimal("600.00"),destino.getSaldoTotal());
                }
        );

        asserter.assertThat(() -> repositorioReserva
                        .buscarPorIdTransaccion(idTransaccion), resultado -> {
                    Reserva reserva = resultado.orElseThrow();
                    assertEquals(EstadoReserva.CONFIRMADA, reserva.getEstado());
                }
        );
    }

    @Test
    @RunOnVertxContext
    @TestReactiveTransaction
    void deberiaLiberarFondosAlCompensarTransferencia(UniAsserter asserter) {
        String idTransaccion = "TX-INTEGRACION-002";
        asserter.execute(() -> servicio.reservarFondos(idTransaccion, "ACC-100", "ACC-200", new BigDecimal("100.00")));

        asserter.execute(() -> servicio.compensarTransaccion(idTransaccion));
        asserter.assertThat(() -> repositorioCuenta.buscarPorId("ACC-100"), resultado -> {
            Cuenta origen = resultado.orElseThrow();
            assertEquals(new BigDecimal("1000.00"),origen.getSaldoDisponible());
            assertEquals(new BigDecimal("0.00"),origen.getSaldoReservado());
            assertEquals(new BigDecimal("1000.00"),origen.getSaldoTotal());
        });
        asserter.assertThat(() -> repositorioCuenta.buscarPorId("ACC-200"), resultado -> {
            Cuenta destino = resultado.orElseThrow();
            assertEquals(new BigDecimal("500.00"), destino.getSaldoDisponible());
        });
        asserter.assertThat(() -> repositorioReserva.buscarPorIdTransaccion(idTransaccion), resultado -> {
            Reserva reserva = resultado.orElseThrow();
            assertEquals(EstadoReserva.COMPENSADA, reserva.getEstado());
        });
    }
}
