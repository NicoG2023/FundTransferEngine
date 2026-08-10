package com.transferencias.orquestador.api.dto;

public record RespuestaErrorTransaccion(
        String codigo,
        String mensaje,
        String idTransaccion
) {
}
