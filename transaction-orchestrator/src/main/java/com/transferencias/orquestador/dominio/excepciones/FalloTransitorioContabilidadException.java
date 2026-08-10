package com.transferencias.orquestador.dominio.excepciones;

public class FalloTransitorioContabilidadException extends RuntimeException {

    public FalloTransitorioContabilidadException(
            String mensaje,
            Throwable causa
    ) {
        super(mensaje, causa);
    }
}
