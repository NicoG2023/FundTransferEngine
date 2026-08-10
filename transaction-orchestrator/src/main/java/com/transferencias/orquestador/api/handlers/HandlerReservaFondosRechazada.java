package com.transferencias.orquestador.api.handlers;

import com.transferencias.orquestador.api.dto.RespuestaErrorTransaccion;
import com.transferencias.orquestador.dominio.excepciones.ReservaFondosRechazadaException;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class HandlerReservaFondosRechazada
        implements ExceptionMapper<ReservaFondosRechazadaException> {

    @Override
    public Response toResponse(ReservaFondosRechazadaException error) {
        RespuestaErrorTransaccion respuesta =
                new RespuestaErrorTransaccion(
                        "RESERVA_RECHAZADA",
                        error.getMessage(),
                        error.getIdTransaccion()
                );

        return Response.status(422)
                .entity(respuesta)
                .build();
    }
}
