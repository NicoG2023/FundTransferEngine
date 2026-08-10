package com.transferencias.orquestador.api;

import com.transferencias.orquestador.api.dto.RespuestaError;
import com.transferencias.orquestador.api.dto.RespuestaTransaccion;
import com.transferencias.orquestador.api.dto.SolicitudTransaccion;
import com.transferencias.orquestador.aplicacion.ServicioSagaTransaccion;
import com.transferencias.orquestador.aplicacion.eventos.EventoTransaccion;
import com.transferencias.orquestador.aplicacion.eventos.GestorEventosTransaccion;
import com.transferencias.orquestador.dominio.modelo.Transaccion;
import com.transferencias.orquestador.dominio.repositorios.RepositorioTransaccion;

import org.jboss.resteasy.reactive.RestStreamElementType;

import io.smallrye.common.annotation.RunOnVirtualThread;
import io.smallrye.mutiny.Multi;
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
        Transaccion nuevaTransaccion = servicioSaga.ejecutar(
                solicitud.cuentaOrigen(),
                solicitud.cuentaDestino(),
                solicitud.monto(),
                solicitud.moneda()
        );

        RespuestaTransaccion respuesta =
                RespuestaTransaccion.desdeDominio(nuevaTransaccion);

        return Response.status(Response.Status.CREATED)
                .entity(respuesta)
                .build();
    }

    @GET
    @Path("/{id}")
    @RunOnVirtualThread
    public Response buscarPorId(@PathParam("id") String id) {
        var transaccionEncontrada = repositorio.buscarPorId(id);

        if (transaccionEncontrada.isPresent()) {
            Transaccion transaccion = transaccionEncontrada.get();

            RespuestaTransaccion respuesta =
                    RespuestaTransaccion.desdeDominio(transaccion);

            return Response.ok(respuesta).build();
        }

        RespuestaError error = new RespuestaError(
                "TRANSACCION_NO_ENCONTRADA",
                "No existe la transaccion " + id
        );

        return Response.status(Response.Status.NOT_FOUND)
                .entity(error)
                .build();
    }

    @GET
    @Path("/{id}/events")
    @Produces(MediaType.SERVER_SENT_EVENTS)
    @RestStreamElementType(MediaType.APPLICATION_JSON)
    public Multi<EventoTransaccion> eventos(
            @PathParam("id") String id
    ) {
        Multi<EventoTransaccion> eventosTransaccion =
                gestorEventos.escuchar(id);

        return eventosTransaccion;
    }
}
