package com.transferencias.contabilidad.dominio.excepciones;

public class ReservaNoEncontradaException extends RuntimeException {
    public ReservaNoEncontradaException(String idTransaccion) {
        super("No se encontró una reserva para la transacción " +idTransaccion);
    }
}
