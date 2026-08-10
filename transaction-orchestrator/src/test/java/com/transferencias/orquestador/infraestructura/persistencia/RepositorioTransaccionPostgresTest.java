package com.transferencias.orquestador.infraestructura.persistencia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.transferencias.orquestador.dominio.modelo.Transaccion;
import com.transferencias.orquestador.dominio.modelo.enums.EstadoTransaccion;
import com.transferencias.orquestador.dominio.repositorios.RepositorioTransaccion;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@QuarkusTest
class RepositorioTransaccionPostgresTest {

    @Inject
    RepositorioTransaccion repositorio;

    @Test
    @Transactional
    void deberiaGuardarBuscarYActualizarTransaccion() {
        Transaccion transaccion = new Transaccion(
                "TX-PERSISTENCIA-001",
                "ACC-100",
                "ACC-200",
                new BigDecimal("100.00"),
                "COP"
        );

        repositorio.guardar(transaccion);

        Optional<Transaccion> resultado =
                repositorio.buscarPorId("TX-PERSISTENCIA-001");

        assertTrue(resultado.isPresent());

        Transaccion guardada = resultado.get();

        assertEquals(
                EstadoTransaccion.PENDING,
                guardada.getEstado()
        );

        guardada.marcarReservada();

        Transaccion actualizada = repositorio
                .buscarPorId("TX-PERSISTENCIA-001")
                .orElseThrow();

        assertEquals(
                EstadoTransaccion.RESERVED,
                actualizada.getEstado()
        );

        actualizada.completar();

        Transaccion completada = repositorio
                .buscarPorId("TX-PERSISTENCIA-001")
                .orElseThrow();

        assertEquals(
                EstadoTransaccion.COMPLETED,
                completada.getEstado()
        );
    }
}
