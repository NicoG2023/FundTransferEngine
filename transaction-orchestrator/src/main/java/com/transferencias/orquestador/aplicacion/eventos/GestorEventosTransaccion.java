package com.transferencias.orquestador.aplicacion.eventos;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.eclipse.microprofile.reactive.messaging.Incoming;

import com.transferencias.orquestador.dominio.modelo.enums.EstadoTransaccion;

import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.operators.multi.processors.BroadcastProcessor;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class GestorEventosTransaccion {

    private final Map<String, List<EventoTransaccion>> historiales =
            new ConcurrentHashMap<>();

    private final Map<String, BroadcastProcessor<EventoTransaccion>>
            flujos = new ConcurrentHashMap<>();

    @Incoming("eventos-transaccion")
    public void recibir(EventoTransaccion evento) {
        historiales.computeIfAbsent(
                evento.idTransaccion(),
                id -> new ArrayList<>()
        ).add(evento);

        BroadcastProcessor<EventoTransaccion> flujo =
                flujos.computeIfAbsent(
                        evento.idTransaccion(),
                        id -> BroadcastProcessor.create()
                );

        flujo.onNext(evento);

        if (esEstadoFinal(evento.estado())) {
            flujo.onComplete();
            flujos.remove(evento.idTransaccion());
        }
    }

    public Multi<EventoTransaccion> escuchar(
            String idTransaccion
    ) {
        List<EventoTransaccion> historial =
                historiales.getOrDefault(
                        idTransaccion,
                        List.of()
                );

        List<EventoTransaccion> copia =
                new ArrayList<>(historial);

        if (tieneEstadoFinal(copia)) {
            return Multi.createFrom().iterable(copia);
        }

        BroadcastProcessor<EventoTransaccion> flujo =
                flujos.computeIfAbsent(
                        idTransaccion,
                        id -> BroadcastProcessor.create()
                );

        return Multi.createBy()
                .concatenating()
                .streams(
                        Multi.createFrom().iterable(copia),
                        flujo
                );
    }

    private boolean tieneEstadoFinal(
            List<EventoTransaccion> eventos
    ) {
        return eventos.stream()
                .anyMatch(
                        evento -> esEstadoFinal(
                                evento.estado()
                        )
                );
    }

    private boolean esEstadoFinal(
            EstadoTransaccion estado
    ) {
        return estado == EstadoTransaccion.COMPLETED
                || estado
                == EstadoTransaccion.CANCELLED_COMPENSATED;
    }
}
