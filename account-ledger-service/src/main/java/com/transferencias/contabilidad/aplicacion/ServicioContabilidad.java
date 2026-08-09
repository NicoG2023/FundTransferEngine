package com.transferencias.contabilidad.aplicacion;

import java.math.BigDecimal;
import java.util.UUID;
import com.transferencias.contabilidad.dominio.modelo.Cuenta;
import com.transferencias.contabilidad.dominio.modelo.Reserva;
import com.transferencias.contabilidad.dominio.repositorios.RepositorioCuenta;
import com.transferencias.contabilidad.dominio.repositorios.RepositorioReserva;

public class ServicioContabilidad {
    private final RepositorioCuenta repositorioCuenta;
    private final RepositorioReserva repositorioReserva;

    public ServicioContabilidad(RepositorioCuenta repositorioCuenta, RepositorioReserva repositorioReserva) {
        this.repositorioCuenta = repositorioCuenta;
        this.repositorioReserva = repositorioReserva;
    }

    public void reservarFondos(String idTransaccion, String cuentaOrigen, String cuentaDestino, BigDecimal monto){
        Cuenta cuenta =repositorioCuenta.buscarPorId(cuentaOrigen).orElseThrow();
        cuenta.reservarFondos(monto);
        Reserva reserva = new Reserva(UUID.randomUUID().toString(), idTransaccion, cuentaOrigen, cuentaDestino, monto);
        repositorioCuenta.guardar(cuenta);
        repositorioReserva.guardar(reserva);
    }

    public void confirmarTransaccion(String idTransaccion){
        Reserva reserva = repositorioReserva.buscarPorIdTransaccion(idTransaccion).orElseThrow();

        Cuenta origen = repositorioCuenta.buscarPorId(reserva.getCuentaOrigen()).orElseThrow();
        Cuenta destino =repositorioCuenta.buscarPorId(reserva.getCuentaDestino()).orElseThrow();

        origen.confirmarFondos(reserva.getMonto());
        destino.agregarFondos(reserva.getMonto());
        reserva.confirmar();

        repositorioCuenta.guardar(origen);
        repositorioCuenta.guardar(destino);
        repositorioReserva.guardar(reserva);
    }

    public void compensarTransaccion(String idTransaccion){
        Reserva reserva= repositorioReserva.buscarPorIdTransaccion(idTransaccion).orElseThrow();
        Cuenta origen = repositorioCuenta.buscarPorId(reserva.getCuentaOrigen()).orElseThrow();

        origen.liberarFondos(reserva.getMonto());
        reserva.compensar();

        repositorioCuenta.guardar(origen);
        repositorioReserva.guardar(reserva);
    }
}
