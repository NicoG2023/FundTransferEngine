package com.transferencias.contabilidad.dominio.modelo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.transferencias.contabilidad.dominio.excepciones.FondosInsuficientesException;
import com.transferencias.contabilidad.dominio.excepciones.FondosReservadosInsuficientesException;

class CuentaTest {

    @Test
    void deberiaReservarFondosCuandoHaySaldoDisponible() {
        Cuenta cuenta = new Cuenta(
                "ACC-100",
                new BigDecimal("1000.00"),
                "COP"
        );

        cuenta.reservarFondos(new BigDecimal("100.00"));

        assertEquals(
                new BigDecimal("900.00"),
                cuenta.getSaldoDisponible()
        );
        assertEquals(
                new BigDecimal("100.00"),
                cuenta.getSaldoReservado()
        );
        assertEquals(
                new BigDecimal("1000.00"),
                cuenta.getSaldoTotal()
        );
    }

    @Test
    void deberiaRechazarReservaCuandoNoHaySaldoSuficiente() {
        Cuenta cuenta = new Cuenta(
                "ACC-100",
                new BigDecimal("100.00"),
                "COP"
        );

        BigDecimal montoReserva = new BigDecimal("150.00");

        assertThrows(
                FondosInsuficientesException.class,
                () -> cuenta.reservarFondos(montoReserva)
        );

        // La cuenta debe quedar igual después del intento fallido
        assertEquals(new BigDecimal("100.00"), cuenta.getSaldoDisponible());
        assertEquals(new BigDecimal("0.00"), cuenta.getSaldoReservado());
        assertEquals(new BigDecimal("100.00"), cuenta.getSaldoTotal());
    }

    @Test
    void deberiaLiberarFondosReservados() {
        Cuenta cuenta = new Cuenta(
                "ACC-100",
                new BigDecimal("1000.00"),
                "COP"
        );

        BigDecimal monto = new BigDecimal("100.00");

        cuenta.reservarFondos(monto);
        cuenta.liberarFondos(monto);

        assertEquals(
                new BigDecimal("1000.00"),
                cuenta.getSaldoDisponible()
        );
        assertEquals(
                new BigDecimal("0.00"),
                cuenta.getSaldoReservado()
        );
        assertEquals(
                new BigDecimal("1000.00"),
                cuenta.getSaldoTotal()
        );
    }

    @Test
    void deberiaConfirmarFondosReservados() {
        Cuenta cuenta = new Cuenta(
                "ACC-100",
                new BigDecimal("1000.00"),
                "COP"
        );

        cuenta.reservarFondos(new BigDecimal("100.00"));
        cuenta.confirmarFondos(new BigDecimal("100.00"));

        assertEquals(new BigDecimal("900.00"), cuenta.getSaldoDisponible());
        assertEquals(new BigDecimal("0.00"), cuenta.getSaldoReservado());
        assertEquals(new BigDecimal("900.00"), cuenta.getSaldoTotal());
    }

    @Test
    void deberiaAgregarFondosEnLaCuenta() {
        Cuenta cuenta = new Cuenta(
                "ACC-200",
                new BigDecimal("500.00"),
                "COP"
        );

        cuenta.agregarFondos(new BigDecimal("100.00"));

        assertEquals(
                new BigDecimal("600.00"),
                cuenta.getSaldoDisponible()
        );
        assertEquals(
                new BigDecimal("0.00"),
                cuenta.getSaldoReservado()
        );
        assertEquals(
                new BigDecimal("600.00"),
                cuenta.getSaldoTotal()
        );
    }

    @Test
    void deberiaRechazarLiberacionCuandoNoHayFondosReservadosSuficientes() {
        Cuenta cuenta = new Cuenta(
                "ACC-100",
                new BigDecimal("1000.00"),
                "COP"
        );

        cuenta.reservarFondos(new BigDecimal("100.00"));

        assertThrows(
                FondosReservadosInsuficientesException.class,
                () -> cuenta.liberarFondos(new BigDecimal("150.00"))
        );

        assertEquals(new BigDecimal("900.00"), cuenta.getSaldoDisponible());
        assertEquals(new BigDecimal("100.00"), cuenta.getSaldoReservado());
        assertEquals(new BigDecimal("1000.00"), cuenta.getSaldoTotal());
    }

    @Test
    void deberiaRechazarConfirmacionCuandoNoHayFondosReservadosSuficientes() {
        Cuenta cuenta = new Cuenta(
                "ACC-100",
                new BigDecimal("1000.00"),
                "COP"
        );

        cuenta.reservarFondos(new BigDecimal("100.00"));

        BigDecimal montoConfirmacion = new BigDecimal("150.00");

        assertThrows(
                FondosReservadosInsuficientesException.class,
                () -> cuenta.confirmarFondos(montoConfirmacion)
        );

        assertEquals(
                new BigDecimal("900.00"),
                cuenta.getSaldoDisponible()
        );
        assertEquals(
                new BigDecimal("100.00"),
                cuenta.getSaldoReservado()
        );
        assertEquals(
                new BigDecimal("1000.00"),
                cuenta.getSaldoTotal()
        );
    }
}
