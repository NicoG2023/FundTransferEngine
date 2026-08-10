package com.transferencias.orquestador.dominio.modelo.enums;

public enum EstadoTransaccion {
    PENDING,
    RESERVED,
    COMPLETED,
    CANCELLED_COMPENSATED,
    REJECTED
}
