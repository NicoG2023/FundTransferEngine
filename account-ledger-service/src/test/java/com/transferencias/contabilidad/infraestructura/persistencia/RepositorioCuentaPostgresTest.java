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
    RepositorioCuentaPostgres repositorio;

    //este test verifica que se pueda guardar y buscar una cuenta por su id
    @Test
    @RunOnVertxContext
    @TestReactiveTransaction
    void deberiaGuardarYBuscarCuenta(UniAsserter asserter) {
        Cuenta cuenta = new Cuenta("ACC-100",new BigDecimal("1000.00"),"COP");

        asserter.execute(() -> repositorio.guardar(cuenta));

        asserter.assertThat(() -> repositorio.buscarPorId("ACC-100"), resultado -> {
                    assertTrue(resultado.isPresent());

                    Cuenta encontrada = resultado.get();
                    assertEquals(new BigDecimal("1000.00"),encontrada.getSaldoDisponible());
                    assertEquals(new BigDecimal("0.00"),encontrada.getSaldoReservado());
                    assertEquals(new BigDecimal("1000.00"),encontrada.getSaldoTotal());
                }
        );
    }

    @Test
    @RunOnVertxContext
    @TestReactiveTransaction
    void deberiaActualizarCuentaExistente(UniAsserter asserter) {
        Cuenta cuenta = new Cuenta("ACC-100",new BigDecimal("1000.00"),"COP");

        asserter.execute(() -> repositorio.guardar(cuenta));
        asserter.execute(() -> {cuenta.reservarFondos(new BigDecimal("100.00"));
            return repositorio.guardar(cuenta);
        });

        asserter.assertThat(() -> repositorio.buscarPorId("ACC-100"),
                resultado -> {
                    assertTrue(resultado.isPresent());
                    Cuenta encontrada = resultado.get();

                    assertEquals(new BigDecimal("900.00"),encontrada.getSaldoDisponible());
                    assertEquals(new BigDecimal("100.00"),encontrada.getSaldoReservado());
                    assertEquals(new BigDecimal("1000.00"),encontrada.getSaldoTotal());
                }
        );
    }

    //este test valida que las cuentas iniciales se hayan cargado correctamente con el script de datos iniciales
    @Test
    @RunOnVertxContext
    @TestReactiveTransaction
    void deberiaTenerLasCuentasIniciales(UniAsserter asserter) {

        asserter.assertThat(() -> repositorio.buscarPorId("ACC-100"),
                resultado -> {
                    assertTrue(resultado.isPresent());
                    Cuenta cuenta = resultado.get();
                    assertEquals(new BigDecimal("1000.00"),cuenta.getSaldoDisponible());
                    assertEquals(new BigDecimal("0.00"),cuenta.getSaldoReservado());
                }
        );
        asserter.assertThat(() -> repositorio.buscarPorId("ACC-200"),
                resultado -> {
                    assertTrue(resultado.isPresent());
                    Cuenta cuenta = resultado.get();
                    assertEquals(new BigDecimal("500.00"),cuenta.getSaldoDisponible());
                    assertEquals(new BigDecimal("0.00"),cuenta.getSaldoReservado());
                }
        );
    }
}
