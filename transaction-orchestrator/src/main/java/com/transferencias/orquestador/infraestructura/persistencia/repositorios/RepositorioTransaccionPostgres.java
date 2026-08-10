package com.transferencias.orquestador.infraestructura.persistencia.repositorios;

import java.util.Optional;

import com.transferencias.orquestador.dominio.modelo.Transaccion;
import com.transferencias.orquestador.dominio.repositorios.RepositorioTransaccion;

import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class RepositorioTransaccionPostgres
        implements RepositorioTransaccion,
        PanacheRepositoryBase<Transaccion, String> {

    @Override
    public Optional<Transaccion> buscarPorId(String id) {
        Transaccion transaccion = findById(id);

        return Optional.ofNullable(transaccion);
    }

    @Override
    @Transactional
    public void guardar(Transaccion transaccion) {
        String idTransaccion = transaccion.getId();

        Transaccion transaccionGuardada = findById(idTransaccion);

        if (transaccionGuardada == null) {
            persist(transaccion);
            return;
        }

        update(
                "estado = ?1, fechaActualizacion = ?2 where id = ?3",
                transaccion.getEstado(),
                transaccion.getFechaActualizacion(),
                idTransaccion
        );
    }
}
