package com.transferencias.contabilidad.dominio.modelo;

import java.math.BigDecimal;

import com.transferencias.contabilidad.dominio.excepciones.FondosInsuficientesException;
import com.transferencias.contabilidad.dominio.excepciones.FondosReservadosInsuficientesException;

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

    public Cuenta(String id,BigDecimal saldoDisponible,BigDecimal saldoReservado,BigDecimal saldoTotal,String moneda) {
        this.id = id;
        this.saldoDisponible = saldoDisponible;
        this.saldoReservado = saldoReservado;
        this.saldoTotal = saldoTotal;
        this.moneda = moneda;
    }

    public void reservarFondos(BigDecimal monto) {
        if (saldoDisponible.compareTo(monto) < 0) {
            throw new FondosInsuficientesException();
        }

        saldoDisponible = saldoDisponible.subtract(monto);
        saldoReservado = saldoReservado.add(monto);
    }

    public void liberarFondos(BigDecimal monto) {
        if(saldoReservado.compareTo(monto)< 0) {
            throw new FondosReservadosInsuficientesException();
        }
        saldoReservado = saldoReservado.subtract(monto);
        saldoDisponible = saldoDisponible.add(monto);
    }

    public void confirmarFondos(BigDecimal monto){
        if(saldoReservado.compareTo(monto) <0) {
            throw new FondosReservadosInsuficientesException();
        }
        saldoReservado = saldoReservado.subtract(monto);
        saldoTotal = saldoTotal.subtract(monto);
    }

    public void agregarFondos(BigDecimal monto) {
        saldoDisponible = saldoDisponible.add(monto);
        saldoTotal = saldoTotal.add(monto);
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

    public String getId() {
        return id;
    }

    public String getMoneda() {
        return moneda;
    }
}
