package com.transferencias.orquestador.aplicacion.eventos;

import java.time.LocalDateTime;

import org.eclipse.microprofile.reactive.messaging.Channel;

import com.transferencias.orquestador.dominio.modelo.enums.EstadoTransaccion;

import io.smallrye.reactive.messaging.MutinyEmitter;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class PublicadorEventosTransaccion {

    private final MutinyEmitter<EventoTransaccion> emisorEventos;

    @Inject
    public PublicadorEventosTransaccion(
            @Channel("eventos-transaccion")
            MutinyEmitter<EventoTransaccion> emisorEventos
    ) {
        this.emisorEventos = emisorEventos;
    }

    public void publicar(
            String idTransaccion,
            EstadoTransaccion estado
    ) {
        LocalDateTime fechaEvento = LocalDateTime.now();

        EventoTransaccion evento = new EventoTransaccion(
                idTransaccion,
                estado,
                fechaEvento
        );

        emisorEventos.sendAndAwait(evento);
    }
}
