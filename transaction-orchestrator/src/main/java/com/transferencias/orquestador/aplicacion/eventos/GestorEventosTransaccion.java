package com.transferencias.orquestador.aplicacion.eventos;

import org.eclipse.microprofile.reactive.messaging.Incoming;

import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.operators.multi.processors.BroadcastProcessor;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class GestorEventosTransaccion {

    private final BroadcastProcessor<EventoTransaccion> flujoEventos =
            BroadcastProcessor.create();

    @Incoming("eventos-transaccion")
    public void recibir(EventoTransaccion evento) {
        flujoEventos.onNext(evento);
    }

    public Multi<EventoTransaccion> escuchar() {
        return flujoEventos;
    }
}
