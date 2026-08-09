package com.transferencias.contabilidad.dominio.excepciones;

public class FondosInsuficientesException extends RuntimeException {
    public FondosInsuficientesException() {
        super("La cuenta no tiene saldo suficiente");
    }
}
