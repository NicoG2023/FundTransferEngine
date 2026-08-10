package com.transferencias.contabilidad.infraestructura.persistencia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.transferencias.contabilidad.dominio.modelo.Cuenta;
import com.transferencias.contabilidad.infraestructura.persistencia.repositorios.RepositorioCuentaPostgres;

import io.quarkus.test.TestReactiveTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.vertx.RunOnVertxContext;
import io.quarkus.test.vertx.UniAsserter;
import jakarta.inject.Inject;

@QuarkusTest
class RepositorioCuentaPostgresTest {

    @Inject
    RepositorioCuentaPostgres repositorioCuenta;

    @Test
    @RunOnVertxContext
    @TestReactiveTransaction
    void deberiaGuardarYBuscarCuenta(UniAsserter asserter) {
        String idCuenta = "ACC-100";

        Cuenta cuenta = new Cuenta(
                idCuenta,
                new BigDecimal("1000.00"),
                "COP"
        );

        asserter.execute(() ->
                repositorioCuenta.guardar(cuenta)
        );

        asserter.assertThat(
                () -> repositorioCuenta.buscarPorId(idCuenta),
                resultado -> {
                    assertTrue(resultado.isPresent());

                    Cuenta cuentaEncontrada = resultado.get();

                    assertEquals(
                            new BigDecimal("1000.00"),
                            cuentaEncontrada.getSaldoDisponible()
                    );

                    assertEquals(
                            new BigDecimal("0.00"),
                            cuentaEncontrada.getSaldoReservado()
                    );

                    assertEquals(
                            new BigDecimal("1000.00"),
                            cuentaEncontrada.getSaldoTotal()
                    );
                }
        );
    }

    @Test
    @RunOnVertxContext
    @TestReactiveTransaction
    void deberiaActualizarCuentaExistente(UniAsserter asserter) {
        Cuenta cuenta = new Cuenta(
                "ACC-100",
                new BigDecimal("1000.00"),
                "COP"
        );

        asserter.execute(() -> repositorioCuenta.guardar(cuenta));

        asserter.execute(() -> {
            cuenta.reservarFondos(new BigDecimal("100.00"));

            return repositorioCuenta.guardar(cuenta);
        });

        asserter.assertThat(
                () -> repositorioCuenta.buscarPorId("ACC-100"),
                resultado -> {
                    assertTrue(resultado.isPresent());

                    Cuenta actualizada = resultado.get();

                    assertEquals(
                            new BigDecimal("900.00"),
                            actualizada.getSaldoDisponible()
                    );
                    assertEquals(
                            new BigDecimal("100.00"),
                            actualizada.getSaldoReservado()
                    );
                    assertEquals(
                            new BigDecimal("1000.00"),
                            actualizada.getSaldoTotal()
                    );
                }
        );
    }

    @Test
    @RunOnVertxContext
    @TestReactiveTransaction
    void deberiaTenerLasCuentasIniciales(UniAsserter asserter) {

        // Estas cuentas vienen cargadas desde los datos iniciales
        asserter.assertThat(
                () -> repositorioCuenta.buscarPorId("ACC-100"),
                resultado -> {
                    assertTrue(resultado.isPresent());

                    Cuenta primeraCuenta = resultado.get();

                    assertEquals(
                            new BigDecimal("1000.00"),
                            primeraCuenta.getSaldoDisponible()
                    );
                    assertEquals(
                            new BigDecimal("0.00"),
                            primeraCuenta.getSaldoReservado()
                    );
                }
        );

        asserter.assertThat(
                () -> repositorioCuenta.buscarPorId("ACC-200"),
                resultado -> {
                    assertTrue(resultado.isPresent());

                    Cuenta segundaCuenta = resultado.get();

                    assertEquals(
                            new BigDecimal("500.00"),
                            segundaCuenta.getSaldoDisponible()
                    );

                    assertEquals(
                            new BigDecimal("0.00"),
                            segundaCuenta.getSaldoReservado()
                    );
                }
        );
    }
}
