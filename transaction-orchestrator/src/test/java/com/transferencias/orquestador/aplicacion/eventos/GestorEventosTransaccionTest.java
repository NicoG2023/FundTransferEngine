package com.transferencias.orquestador.aplicacion.eventos;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.transferencias.orquestador.dominio.modelo.enums.EstadoTransaccion;

class GestorEventosTransaccionTest {

    @Test
    void deberiaEmitirEventosDeDistintasTransaccionesEnElMismoFlujo() {
        GestorEventosTransaccion gestorEventos =
                new GestorEventosTransaccion();

        List<EventoTransaccion> eventosRecibidos = new ArrayList<>();

        var suscripcion = gestorEventos.escuchar()
                .subscribe()
                .with(eventosRecibidos::add);


        EventoTransaccion primerEvento = new EventoTransaccion(
                "TX-001",
                EstadoTransaccion.PENDING,
                LocalDateTime.now()
        );

        EventoTransaccion segundoEvento = new EventoTransaccion(
                "TX-002",
                EstadoTransaccion.RESERVED,
                LocalDateTime.now()
        );


        gestorEventos.recibir(primerEvento);
        gestorEventos.recibir(segundoEvento);


        assertEquals(2, eventosRecibidos.size());

        EventoTransaccion recibidoPrimero = eventosRecibidos.get(0);
        EventoTransaccion recibidoSegundo = eventosRecibidos.get(1);

        assertEquals("TX-001", recibidoPrimero.idTransaccion());
        assertEquals("TX-002", recibidoSegundo.idTransaccion());

        suscripcion.cancel();
    }
}
