package com.transferencias.contabilidad.infraestructura.persistencia.repositorios;

import java.util.Optional;

import com.transferencias.contabilidad.dominio.modelo.Reserva;
import com.transferencias.contabilidad.dominio.repositorios.RepositorioReserva;
import com.transferencias.contabilidad.infraestructura.persistencia.entidades.ReservaEntidad;

import io.quarkus.hibernate.reactive.panache.PanacheRepositoryBase;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class RepositorioReservaPostgres
        implements RepositorioReserva,
        PanacheRepositoryBase<ReservaEntidad, String> {

    @Override
    public Uni<Optional<Reserva>> buscarPorIdTransaccion(
            String idTransaccion
    ) {
        return find("idTransaccion", idTransaccion)
                .firstResult()
                .map(entidad -> {
                    if (entidad == null) {
                        return Optional.empty();
                    }

                    return Optional.of(entidad.aDominio());
                });
    }

    @Override
    public Uni<Void> guardar(Reserva reserva) {
        return findById(reserva.getId())
                .chain(reservaGuardada -> {
                    if (reservaGuardada == null) {
                        ReservaEntidad nuevaReserva =
                                ReservaEntidad.desdeDominio(reserva);

                        return persist(nuevaReserva)
                                .replaceWithVoid();
                    }

                    reservaGuardada.actualizarDesdeDominio(reserva);

                    return Uni.createFrom().voidItem();
                });
    }
}
