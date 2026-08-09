package com.transferencias.contabilidad.dominio.excepciones;

public class EstadoReservaInvalidoException extends RuntimeException {
    public EstadoReservaInvalidoException(String mensaje) {
        super(mensaje);
    }
}
