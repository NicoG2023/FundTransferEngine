package com.transferencias.orquestador.dominio.excepciones;

public class ReservaFondosRechazadaException extends RuntimeException {

    public ReservaFondosRechazadaException(String estado) {
        super("No fue posible reservar los fondos. Estado: " + estado);
    }
}
