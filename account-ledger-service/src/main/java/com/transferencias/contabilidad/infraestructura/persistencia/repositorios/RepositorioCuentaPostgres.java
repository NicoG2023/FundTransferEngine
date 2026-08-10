package com.transferencias.contabilidad.infraestructura.persistencia.repositorios;

import java.util.Optional;

import com.transferencias.contabilidad.dominio.modelo.Cuenta;
import com.transferencias.contabilidad.dominio.repositorios.RepositorioCuenta;
import com.transferencias.contabilidad.infraestructura.persistencia.entidades.CuentaEntidad;

import io.quarkus.hibernate.reactive.panache.PanacheRepositoryBase;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class RepositorioCuentaPostgres
        implements RepositorioCuenta,
        PanacheRepositoryBase<CuentaEntidad, String> {

    @Override
    public Uni<Optional<Cuenta>> buscarPorId(String id) {
        return findById(id)
                .map(entidad -> {
                    if (entidad == null) {
                        return Optional.empty();
                    }

                    Cuenta cuenta = entidad.aDominio();

                    return Optional.of(cuenta);
                });
    }

    @Override
    public Uni<Void> guardar(Cuenta cuenta) {
        String idCuenta = cuenta.getId();

        return findById(idCuenta)
                .chain(entidadGuardada -> {
                    if (entidadGuardada == null) {
                        CuentaEntidad nuevaCuenta =
                                CuentaEntidad.desdeDominio(cuenta);

                        return persist(nuevaCuenta)
                                .replaceWithVoid();
                    }

                    entidadGuardada.actualizarDesdeDominio(cuenta);

                    return Uni.createFrom().voidItem();
                });
    }
}
