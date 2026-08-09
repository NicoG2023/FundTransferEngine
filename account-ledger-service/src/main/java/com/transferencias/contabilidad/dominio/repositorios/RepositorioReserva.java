package com.transferencias.contabilidad.dominio.repositorios;

import java.util.Optional;
import com.transferencias.contabilidad.dominio.modelo.Reserva;

import io.smallrye.mutiny.Uni;

public interface RepositorioReserva {
    Uni<Optional<Reserva>> buscarPorIdTransaccion(String idTransaccion);

    Uni<Void> guardar(Reserva reserva);
}
