package com.transferencias.contabilidad.dominio.excepciones;

public class FondosReservadosInsuficientesException extends RuntimeException {
    public FondosReservadosInsuficientesException() {
        super("No hay suficientes fondos reservados");
    }
}
