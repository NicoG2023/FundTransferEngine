package com.transferencias.orquestador.api.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.transferencias.orquestador.dominio.modelo.Transaccion;
import com.transferencias.orquestador.dominio.modelo.enums.EstadoTransaccion;

public record RespuestaTransaccion(
        String id,
        String cuentaOrigen,
        String cuentaDestino,
        BigDecimal monto,
        String moneda,
        EstadoTransaccion estado,
        LocalDateTime fechaCreacion,
        LocalDateTime fechaActualizacion
) {

    public static RespuestaTransaccion desdeDominio(Transaccion transaccion) {
        return new RespuestaTransaccion(
                transaccion.getId(),
                transaccion.getCuentaOrigen(),
                transaccion.getCuentaDestino(),
                transaccion.getMonto(),
                transaccion.getMoneda(),
                transaccion.getEstado(),
                transaccion.getFechaCreacion(),
                transaccion.getFechaActualizacion()
        );
    }
}
