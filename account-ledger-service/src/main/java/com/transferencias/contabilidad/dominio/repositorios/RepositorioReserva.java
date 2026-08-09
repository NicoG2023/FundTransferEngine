package com.transferencias.contabilidad.dominio.repositorios;

import java.util.Optional;
import com.transferencias.contabilidad.dominio.modelo.Reserva;

public interface RepositorioReserva {
    Optional<Reserva> buscarPorIdTransaccion(String idTransaccion);

    void guardar(Reserva reserva);
}
