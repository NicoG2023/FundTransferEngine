package com.transferencias.orquestador.dominio.repositorios;

import java.util.Optional;

import com.transferencias.orquestador.dominio.modelo.Transaccion;

public interface RepositorioTransaccion {

    Optional<Transaccion> buscarPorId(String id);

    void guardar(Transaccion transaccion);
}
