package com.transferencias.orquestador.aplicacion.eventos;

import java.time.LocalDateTime;

import org.eclipse.microprofile.reactive.messaging.Channel;

import com.transferencias.orquestador.dominio.modelo.enums.EstadoTransaccion;

import io.smallrye.reactive.messaging.MutinyEmitter;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class PublicadorEventosTransaccion {

    private final MutinyEmitter<EventoTransaccion> emisor;

    @Inject
    public PublicadorEventosTransaccion(
            @Channel("eventos-transaccion")
            MutinyEmitter<EventoTransaccion> emisor
    ) {
        this.emisor = emisor;
    }

    public void publicar(
            String idTransaccion,
            EstadoTransaccion estado
    ) {
        EventoTransaccion evento = new EventoTransaccion(
                idTransaccion,
                estado,
                LocalDateTime.now()
        );

        emisor.sendAndAwait(evento);
    }
}
