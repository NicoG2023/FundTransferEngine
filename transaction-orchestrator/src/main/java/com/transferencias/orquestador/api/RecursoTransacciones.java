package com.transferencias.orquestador.api;

import com.transferencias.orquestador.api.dto.RespuestaError;
import com.transferencias.orquestador.api.dto.RespuestaTransaccion;
import com.transferencias.orquestador.api.dto.SolicitudTransaccion;
import com.transferencias.orquestador.aplicacion.ServicioSagaTransaccion;
import com.transferencias.orquestador.dominio.modelo.Transaccion;
import com.transferencias.orquestador.dominio.repositorios.RepositorioTransaccion;
import com.transferencias.orquestador.aplicacion.eventos.EventoTransaccion;
import com.transferencias.orquestador.aplicacion.eventos.GestorEventosTransaccion;

import io.smallrye.mutiny.Multi;

import org.jboss.resteasy.reactive.RestStreamElementType;

import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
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
    public Response crear(@Valid SolicitudTransaccion solicitud) {
        Transaccion transaccion = servicioSaga.ejecutar(
                solicitud.cuentaOrigen(),
                solicitud.cuentaDestino(),
                solicitud.monto(),
                solicitud.moneda()
        );

        return Response.status(Response.Status.CREATED)
                .entity(
                        RespuestaTransaccion.desdeDominio(transaccion)
                )
                .build();
    }

    @GET
    @Path("/{id}")
    @RunOnVirtualThread
    public Response buscarPorId(@PathParam("id") String id) {
        return repositorio.buscarPorId(id)
                .map(transaccion ->
                        Response.ok(
                                RespuestaTransaccion.desdeDominio(transaccion)
                        ).build()
                )
                .orElseGet(() ->
                        Response.status(Response.Status.NOT_FOUND)
                                .entity(
                                        new RespuestaError(
                                                "TRANSACCION_NO_ENCONTRADA",
                                                "No existe la transaccion " + id
                                        )
                                )
                                .build()
                );
    }

    @GET
    @Path("/{id}/events")
    @Produces(MediaType.SERVER_SENT_EVENTS)
    @RestStreamElementType(MediaType.APPLICATION_JSON)
    public Multi<EventoTransaccion> eventos(
            @PathParam("id") String id
    ) {
        return gestorEventos.escuchar(id);
    }
}
