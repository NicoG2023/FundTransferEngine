package com.transferencias.contabilidad.dominio.modelo;

import java.math.BigDecimal;

import com.transferencias.contabilidad.dominio.excepciones.FondosInsuficientesException;

public class Cuenta {

    private final String id;
    private BigDecimal saldoDisponible;
    private BigDecimal saldoReservado;
    private BigDecimal saldoTotal;
    private final String moneda;

    public Cuenta(String id, BigDecimal saldoInicial, String moneda) {
        this.id = id;
        this.saldoDisponible = saldoInicial;
        this.saldoReservado = BigDecimal.ZERO.setScale(saldoInicial.scale());
        this.saldoTotal = saldoInicial;
        this.moneda = moneda;
    }

    public void reservarFondos(BigDecimal monto) {
        if (saldoDisponible.compareTo(monto) < 0) {
            throw new FondosInsuficientesException();
        }

        saldoDisponible = saldoDisponible.subtract(monto);
        saldoReservado = saldoReservado.add(monto);
    }

    public BigDecimal getSaldoDisponible() {
        return saldoDisponible;
    }

    public BigDecimal getSaldoReservado() {
        return saldoReservado;
    }

    public BigDecimal getSaldoTotal() {
        return saldoTotal;
    }
}
