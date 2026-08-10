package com.transferencias.contabilidad.dominio.modelo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.transferencias.contabilidad.dominio.excepciones.EstadoReservaInvalidoException;
import com.transferencias.contabilidad.dominio.modelo.enums.EstadoReserva;

class ReservaTest {

    @Test
    void deberiaCrearReservaEnEstadoReservada() {
        Reserva reserva = new Reserva(
                "RES-001",
                "TX-001",
                "ACC-100",
                "ACC-200",
                new BigDecimal("100.00")
        );

        assertEquals("RES-001", reserva.getId());
        assertEquals("TX-001", reserva.getIdTransaccion());
        assertEquals("ACC-100", reserva.getCuentaOrigen());
        assertEquals("ACC-200", reserva.getCuentaDestino());
        assertEquals(new BigDecimal("100.00"), reserva.getMonto());
        assertEquals(EstadoReserva.RESERVADA, reserva.getEstado());
    }

    @Test
    void deberiaConfirmarUnaReserva() {
        Reserva reserva = new Reserva(
                "RES-001",
                "TX-001",
                "ACC-100",
                "ACC-200",
                new BigDecimal("100.00")
        );

        reserva.confirmar();

        assertEquals(
                EstadoReserva.CONFIRMADA,
                reserva.getEstado()
        );
    }

    @Test
    void deberiaCompensarUnaReserva() {
        Reserva reserva = new Reserva(
                "RES-001",
                "TX-001",
                "ACC-100",
                "ACC-200",
                new BigDecimal("100.00")
        );

        reserva.compensar();

        assertEquals(
                EstadoReserva.COMPENSADA,
                reserva.getEstado()
        );
    }

    @Test
    void deberiaRechazarConfirmacionDeReservaCompensada() {
        Reserva reserva = new Reserva(
                "RES-001",
                "TX-001",
                "ACC-100",
                "ACC-200",
                new BigDecimal("100.00")
        );

        reserva.compensar();

        // Una reserva compensada ya no debería poder confirmarse
        assertThrows(
                EstadoReservaInvalidoException.class,
                reserva::confirmar
        );

        assertEquals(
                EstadoReserva.COMPENSADA,
                reserva.getEstado()
        );
    }

    @Test
    void deberiaRechazarCompensacionDeReservaConfirmada() {
        Reserva reserva = new Reserva(
                "RES-001",
                "TX-001",
                "ACC-100",
                "ACC-200",
                new BigDecimal("100.00")
        );

        reserva.confirmar();

        assertThrows(
                EstadoReservaInvalidoException.class,
                reserva::compensar
        );

        assertEquals(
                EstadoReserva.CONFIRMADA,
                reserva.getEstado()
        );
    }

    @Test
    void deberiaRechazarConfirmacionDeReservaYaConfirmada() {
        Reserva reserva = new Reserva(
                "RES-001",
                "TX-001",
                "ACC-100",
                "ACC-200",
                new BigDecimal("100.00")
        );

        reserva.confirmar();

        assertThrows(
                EstadoReservaInvalidoException.class,
                reserva::confirmar
        );

        assertEquals(
                EstadoReserva.CONFIRMADA,
                reserva.getEstado()
        );
    }

    @Test
    void deberiaRechazarCompensacionDeReservaYaCompensada() {
        Reserva reserva = new Reserva(
                "RES-001",
                "TX-001",
                "ACC-100",
                "ACC-200",
                new BigDecimal("100.00")
        );

        reserva.compensar();

        assertThrows(
                EstadoReservaInvalidoException.class,
                reserva::compensar
        );

        assertEquals(
                EstadoReserva.COMPENSADA,
                reserva.getEstado()
        );
    }
}
