package com.transferencias.orquestador.dominio.excepciones;

public class ReservaFondosRechazadaException extends RuntimeException {

    private final String idTransaccion;

    public ReservaFondosRechazadaException(
            String idTransaccion,
            String estado
    ) {
        super("No fue posible reservar los fondos. Estado: " + estado);
        this.idTransaccion = idTransaccion;
    }

    public String getIdTransaccion() {
        return idTransaccion;
    }
}
