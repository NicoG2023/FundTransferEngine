package com.transferencias.contabilidad.dominio.modelo;

import java.math.BigDecimal;

import com.transferencias.contabilidad.dominio.excepciones.EstadoReservaInvalidoException;
import com.transferencias.contabilidad.dominio.modelo.enums.EstadoReserva;

public class Reserva {
    private final String id;
    private final String idTransaccion;
    private final String cuentaOrigen;
    private final String cuentaDestino;
    private final BigDecimal monto;
    private EstadoReserva estado;

    public Reserva(String id, String idTransaccion, String cuentaOrigen, String cuentaDestino, BigDecimal monto){
        this.id = id;
        this.idTransaccion = idTransaccion;
        this.cuentaOrigen = cuentaOrigen;
        this.cuentaDestino = cuentaDestino;
        this.monto = monto;
        this.estado = EstadoReserva.RESERVADA;
    }

    public Reserva(String id,String idTransaccion,String cuentaOrigen,String cuentaDestino,BigDecimal monto,EstadoReserva estado) {
        this.id = id;
        this.idTransaccion = idTransaccion;
        this.cuentaOrigen = cuentaOrigen;
        this.cuentaDestino = cuentaDestino;
        this.monto = monto;
        this.estado = estado;
    }

    public void confirmar() {
        if (estado != EstadoReserva.RESERVADA) {
            throw new EstadoReservaInvalidoException("Solo se puede confirmar una reserva activa");
        }
        estado = EstadoReserva.CONFIRMADA;
    }

    public void compensar(){
        if (estado!= EstadoReserva.RESERVADA) {
            throw new EstadoReservaInvalidoException("Solo se puede compensar una reserva activa");
        }
        estado = EstadoReserva.COMPENSADA;
    }

    public String getId() {
        return id;
    }

    public String getIdTransaccion() {
        return idTransaccion;
    }

    public String getCuentaOrigen() {
        return cuentaOrigen;
    }

    public String getCuentaDestino() {
        return cuentaDestino;
    }

    public BigDecimal getMonto() {
        return monto;
    }

    public EstadoReserva getEstado() {
        return estado;
    }
}
