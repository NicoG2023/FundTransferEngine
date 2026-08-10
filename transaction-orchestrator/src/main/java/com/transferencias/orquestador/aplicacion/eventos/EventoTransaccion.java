package com.transferencias.orquestador.aplicacion.eventos;

import java.time.LocalDateTime;

import com.transferencias.orquestador.dominio.modelo.enums.EstadoTransaccion;

public record EventoTransaccion(
        String idTransaccion,
        EstadoTransaccion estado,
        LocalDateTime fecha
) {
}
