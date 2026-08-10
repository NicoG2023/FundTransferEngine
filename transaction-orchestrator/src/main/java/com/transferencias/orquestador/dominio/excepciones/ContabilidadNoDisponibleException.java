package com.transferencias.orquestador.dominio.excepciones;

public class ContabilidadNoDisponibleException extends RuntimeException {

    public ContabilidadNoDisponibleException(String mensaje) {
        super(mensaje);
    }
}
