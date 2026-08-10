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
        return Optional.ofNullable(findById(id));
    }

    @Override
    @Transactional
    public void guardar(Transaccion transaccion) {
        Transaccion existente = findById(transaccion.getId());

        if (existente == null) {
            persist(transaccion);
            return;
        }

        update(
                "estado = ?1, fechaActualizacion = ?2 where id = ?3",
                transaccion.getEstado(),
                transaccion.getFechaActualizacion(),
                transaccion.getId()
        );
    }
}
