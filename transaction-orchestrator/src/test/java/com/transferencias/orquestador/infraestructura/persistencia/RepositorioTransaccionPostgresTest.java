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
        String idTransaccion = "TX-PERSISTENCIA-001";

        Transaccion transaccion = new Transaccion(
                idTransaccion,
                "ACC-100",
                "ACC-200",
                new BigDecimal("100.00"),
                "COP"
        );

        repositorio.guardar(transaccion);


        Optional<Transaccion> resultado =
                repositorio.buscarPorId(idTransaccion);

        assertTrue(resultado.isPresent());

        Transaccion transaccionGuardada = resultado.get();

        assertEquals(
                EstadoTransaccion.PENDING,
                transaccionGuardada.getEstado()
        );


        transaccionGuardada.marcarReservada();

        Transaccion reservada = repositorio
                .buscarPorId(idTransaccion)
                .orElseThrow();

        assertEquals(
                EstadoTransaccion.RESERVED,
                reservada.getEstado()
        );


        reservada.completar();

        Transaccion completada = repositorio
                .buscarPorId(idTransaccion)
                .orElseThrow();

        assertEquals(
                EstadoTransaccion.COMPLETED,
                completada.getEstado()
        );
    }
}
