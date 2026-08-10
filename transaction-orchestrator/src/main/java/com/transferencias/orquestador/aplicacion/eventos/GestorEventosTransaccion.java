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

    private final Map<String, BroadcastProcessor<EventoTransaccion>> flujos =
            new ConcurrentHashMap<>();

    @Incoming("eventos-transaccion")
    public void recibir(EventoTransaccion evento) {
        String idTransaccion = evento.idTransaccion();

        List<EventoTransaccion> historial =
                historiales.computeIfAbsent(
                        idTransaccion,
                        id -> new ArrayList<>()
                );

        historial.add(evento);

        BroadcastProcessor<EventoTransaccion> flujo =
                flujos.computeIfAbsent(
                        idTransaccion,
                        id -> BroadcastProcessor.create()
                );

        flujo.onNext(evento);

        if (esEstadoFinal(evento.estado())) {
            flujo.onComplete();
            flujos.remove(idTransaccion);
        }
    }

    public Multi<EventoTransaccion> escuchar(String idTransaccion) {
        List<EventoTransaccion> historial =
                historiales.getOrDefault(
                        idTransaccion,
                        List.of()
                );

        // Se copia para no trabajar directamente sobre el historial guardado
        List<EventoTransaccion> eventosGuardados =
                new ArrayList<>(historial);

        if (tieneEstadoFinal(eventosGuardados)) {
            return Multi.createFrom()
                    .iterable(eventosGuardados);
        }

        BroadcastProcessor<EventoTransaccion> flujo =
                flujos.computeIfAbsent(
                        idTransaccion,
                        id -> BroadcastProcessor.create()
                );

        Multi<EventoTransaccion> eventosAnteriores =
                Multi.createFrom().iterable(eventosGuardados);

        return Multi.createBy()
                .concatenating()
                .streams(
                        eventosAnteriores,
                        flujo
                );
    }

    private boolean tieneEstadoFinal(List<EventoTransaccion> eventos) {
        for (EventoTransaccion evento : eventos) {
            if (esEstadoFinal(evento.estado())) {
                return true;
            }
        }

        return false;
    }

    private boolean esEstadoFinal(EstadoTransaccion estado) {
        if (estado == EstadoTransaccion.COMPLETED) {
            return true;
        }

        if (estado == EstadoTransaccion.CANCELLED_COMPENSATED) {
            return true;
        }

        return estado == EstadoTransaccion.REJECTED;
    }
}
