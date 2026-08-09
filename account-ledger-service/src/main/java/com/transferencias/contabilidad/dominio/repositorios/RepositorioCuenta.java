package com.transferencias.contabilidad.dominio.repositorios;

import java.util.Optional;
import com.transferencias.contabilidad.dominio.modelo.Cuenta;

public interface RepositorioCuenta {
    Optional<Cuenta> buscarPorId(String id);

    void guardar(Cuenta cuenta);
}
