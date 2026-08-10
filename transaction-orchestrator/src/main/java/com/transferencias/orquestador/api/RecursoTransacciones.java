package com.transferencias.orquestador.api;

import java.util.UUID;

import org.jboss.resteasy.reactive.RestStreamElementType;

import com.transferencias.orquestador.api.dto.RespuestaError;
import com.transferencias.orquestador.api.dto.RespuestaTransaccion;
import com.transferencias.orquestador.api.dto.SolicitudTransaccion;
import com.transferencias.orquestador.aplicacion.ServicioSagaTransaccion;
import com.transferencias.orquestador.aplicacion.eventos.EventoTransaccion;
import com.transferencias.orquestador.aplicacion.eventos.GestorEventosTransaccion;
import com.transferencias.orquestador.dominio.modelo.Transaccion;
import com.transferencias.orquestador.dominio.repositorios.RepositorioTransaccion;

import io.smallrye.common.annotation.RunOnVirtualThread;
import io.smallrye.mutiny.Multi;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/api/v1/transactions")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class RecursoTransacciones {

    private final ServicioSagaTransaccion servicioSaga;
    private final RepositorioTransaccion repositorio;
    private final GestorEventosTransaccion gestorEventos;

    @Inject
    public RecursoTransacciones(
            ServicioSagaTransaccion servicioSaga,
            RepositorioTransaccion repositorio,
            GestorEventosTransaccion gestorEventos
    ) {
        this.servicioSaga = servicioSaga;
        this.repositorio = repositorio;
        this.gestorEventos = gestorEventos;
    }

    @POST
    @RunOnVirtualThread
    public Response crear(
            @Valid SolicitudTransaccion solicitud,
            @HeaderParam("X-Trace-Id") String traceIdRecibido
    ) {
        String traceId = obtenerTraceId(traceIdRecibido);

        Transaccion transaccion = servicioSaga.ejecutar(
                solicitud.cuentaOrigen(),
                solicitud.cuentaDestino(),
                solicitud.monto(),
                solicitud.moneda(),
                traceId
        );

        RespuestaTransaccion respuesta =
                RespuestaTransaccion.desdeDominio(transaccion);

        return Response.status(Response.Status.CREATED)
                .header("X-Trace-Id", traceId)
                .entity(respuesta)
                .build();
    }

    @GET
    @Path("/{id}")
    @RunOnVirtualThread
    public Response buscarPorId(@PathParam("id") String idTransaccion) {
        var resultado = repositorio.buscarPorId(idTransaccion);

        if (resultado.isPresent()) {
            Transaccion transaccion = resultado.get();

            RespuestaTransaccion respuesta =
                    RespuestaTransaccion.desdeDominio(transaccion);

            return Response.ok(respuesta).build();
        }

        String mensaje = "No existe la transaccion " + idTransaccion;

        RespuestaError error = new RespuestaError(
                "TRANSACCION_NO_ENCONTRADA",
                mensaje
        );

        return Response.status(Response.Status.NOT_FOUND)
                .entity(error)
                .build();
    }

    @GET
    @Path("/stream")
    @Produces(MediaType.SERVER_SENT_EVENTS)
    @RestStreamElementType(MediaType.APPLICATION_JSON)
    public Multi<EventoTransaccion> eventos() {
        Multi<EventoTransaccion> flujoEventos = gestorEventos.escuchar();

        return flujoEventos;
    }

    private String obtenerTraceId(String traceIdRecibido) {
        if (traceIdRecibido == null) {
            return UUID.randomUUID().toString();
        }

        if (traceIdRecibido.isBlank()) {
            return UUID.randomUUID().toString();
        }

        return traceIdRecibido;
    }
}
