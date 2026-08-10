package com.transferencias.contabilidad.aplicacion;

import java.math.BigDecimal;
import java.util.UUID;

import com.transferencias.contabilidad.dominio.excepciones.CuentaNoEncontradaException;
import com.transferencias.contabilidad.dominio.excepciones.ReservaNoEncontradaException;
import com.transferencias.contabilidad.dominio.modelo.Cuenta;
import com.transferencias.contabilidad.dominio.modelo.Reserva;
import com.transferencias.contabilidad.dominio.repositorios.RepositorioCuenta;
import com.transferencias.contabilidad.dominio.repositorios.RepositorioReserva;

import io.quarkus.hibernate.reactive.panache.common.WithTransaction;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class ServicioContabilidad {

    private final RepositorioCuenta repositorioCuenta;
    private final RepositorioReserva repositorioReserva;

    @Inject
    public ServicioContabilidad(
            RepositorioCuenta repositorioCuenta,
            RepositorioReserva repositorioReserva
    ) {
        this.repositorioCuenta = repositorioCuenta;
        this.repositorioReserva = repositorioReserva;
    }

    @WithTransaction
    public Uni<Void> reservarFondos(
            String idTransaccion,
            String cuentaOrigen,
            String cuentaDestino,
            BigDecimal monto
    ) {
        return buscarCuenta(cuentaOrigen)
                .onItem()
                .transformToUni(cuenta -> {
                    cuenta.reservarFondos(monto);

                    String idReserva = UUID.randomUUID().toString();

                    Reserva reserva = new Reserva(
                            idReserva,
                            idTransaccion,
                            cuentaOrigen,
                            cuentaDestino,
                            monto
                    );

                    return repositorioCuenta.guardar(cuenta)
                            .chain(() -> repositorioReserva.guardar(reserva));
                });
    }

    @WithTransaction
    public Uni<Void> confirmarTransaccion(String idTransaccion) {
        return buscarReserva(idTransaccion)
                .onItem()
                .transformToUni(reserva -> {
                    String cuentaOrigen = reserva.getCuentaOrigen();
                    String cuentaDestino = reserva.getCuentaDestino();

                    return buscarCuenta(cuentaOrigen)
                            .onItem()
                            .transformToUni(origen ->
                                    confirmarConCuentaOrigen(
                                            reserva,
                                            origen,
                                            cuentaDestino
                                    )
                            );
                });
    }

    private Uni<Void> confirmarConCuentaOrigen(
            Reserva reserva,
            Cuenta origen,
            String idCuentaDestino
    ) {
        return buscarCuenta(idCuentaDestino)
                .onItem()
                .transformToUni(destino -> {
                    BigDecimal monto = reserva.getMonto();

                    origen.confirmarFondos(monto);
                    destino.agregarFondos(monto);
                    reserva.confirmar();

                    return repositorioCuenta.guardar(origen)
                            .chain(() -> repositorioCuenta.guardar(destino))
                            .chain(() -> repositorioReserva.guardar(reserva));
                });
    }

    @WithTransaction
    public Uni<Void> compensarTransaccion(String idTransaccion) {
        return buscarReserva(idTransaccion)
                .onItem()
                .transformToUni(reserva -> {
                    String cuentaOrigen = reserva.getCuentaOrigen();

                    return buscarCuenta(cuentaOrigen)
                            .onItem()
                            .transformToUni(origen -> {
                                origen.liberarFondos(reserva.getMonto());
                                reserva.compensar();

                                return repositorioCuenta.guardar(origen)
                                        .chain(() ->
                                                repositorioReserva.guardar(reserva)
                                        );
                            });
                });
    }

    private Uni<Cuenta> buscarCuenta(String idCuenta) {
        return repositorioCuenta.buscarPorId(idCuenta)
                .onItem()
                .transform(resultado ->
                        resultado.orElseThrow(
                                () -> new CuentaNoEncontradaException(idCuenta)
                        )
                );
    }

    private Uni<Reserva> buscarReserva(String idTransaccion) {
        return repositorioReserva.buscarPorIdTransaccion(idTransaccion)
                .onItem()
                .transform(resultado ->
                        resultado.orElseThrow(
                                () -> new ReservaNoEncontradaException(idTransaccion)
                        )
                );
    }
}
