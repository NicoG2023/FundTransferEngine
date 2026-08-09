package com.transferencias.contabilidad.dominio.modelo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.transferencias.contabilidad.dominio.excepciones.FondosInsuficientesException;

class CuentaTest {
    //este test verifica que la cuenta pueda reservar fondos cuando hay saldo disponible
    //es decir, se empieza con un saldo de 1000, y al reservar un saldo (en este caso 100),
    //el saldo disponible deberia ser de 900, y el saldo reservado de 100.
    @Test
    void deberiaReservarFondosCuandoHaySaldoDisponible() {
        Cuenta cuenta =new Cuenta("ACC-100", new BigDecimal("1000.00"),"COP");

        cuenta.reservarFondos(new BigDecimal("100.00"));

        assertEquals(new BigDecimal("900.00"),cuenta.getSaldoDisponible());
        assertEquals(new BigDecimal("100.00"),cuenta.getSaldoReservado());
        assertEquals(new BigDecimal("1000.00"),cuenta.getSaldoTotal());
    }

    //para este caso, lanza una excepcion (FondosInsuficientesException) personalizada
    //para distinguir que falla con una regla de negocio
    @Test
    void deberiaRechazarReservaCuandoNoHaySaldoSuficiente() {
        Cuenta cuenta =new Cuenta("ACC-100", new BigDecimal("100.00"),"COP");

        assertThrows(FondosInsuficientesException.class,
                () -> cuenta.reservarFondos(new BigDecimal("150.00")));

        assertEquals(new BigDecimal("100.00"),cuenta.getSaldoDisponible());
        assertEquals(new BigDecimal("0.00"), cuenta.getSaldoReservado());
        assertEquals(new BigDecimal("100.00"),cuenta.getSaldoTotal());
    }
}
