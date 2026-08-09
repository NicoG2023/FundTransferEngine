package com.transferencias.contabilidad.dominio.repositorios;

import java.util.Optional;
import com.transferencias.contabilidad.dominio.modelo.Cuenta;
import io.smallrye.mutiny.Uni;

public interface RepositorioCuenta {
    Uni<Optional<Cuenta>> buscarPorId(String id);

    Uni<Void> guardar(Cuenta cuenta);
}
