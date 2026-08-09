package com.transferencias.contabilidad.dominio.excepciones;

public class CuentaNoEncontradaException extends RuntimeException{
    public CuentaNoEncontradaException(String idCuenta) {
        super("No se encontró la cuenta " + idCuenta);
    }
}
