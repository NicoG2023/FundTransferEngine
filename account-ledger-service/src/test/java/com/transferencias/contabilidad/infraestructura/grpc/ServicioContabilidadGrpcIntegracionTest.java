package com.transferencias.contabilidad.infraestructura.grpc;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.transferencias.contabilidad.dominio.modelo.Cuenta;
import com.transferencias.contabilidad.dominio.repositorios.RepositorioCuenta;
import com.transferencias.contratos.libromayor.v1.CompensateTransactionRequest;
import com.transferencias.contratos.libromayor.v1.ConfirmTransactionRequest;
import com.transferencias.contratos.libromayor.v1.LibroMayorService;
import com.transferencias.contratos.libromayor.v1.ReserveFundsRequest;
import com.transferencias.contratos.libromayor.v1.Status;

import io.quarkus.grpc.GrpcClient;
import io.quarkus.hibernate.reactive.panache.Panache;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.vertx.RunOnVertxContext;
import io.quarkus.test.vertx.UniAsserter;
import jakarta.inject.Inject;

@QuarkusTest
class ServicioContabilidadGrpcIntegracionTest {

    @GrpcClient
    LibroMayorService cliente;

    @Inject
    RepositorioCuenta repositorioCuenta;

    @Test
    @RunOnVertxContext
    void deberiaEjecutarFlujoCompletoPorGrpc(UniAsserter asserter) {
        String idTransaccion = "TX-GRPC-001";
        String cuentaOrigen = "ACC-GRPC-100";
        String cuentaDestino = "ACC-GRPC-200";

        Cuenta origen = new Cuenta(
                cuentaOrigen,
                new BigDecimal("1000.00"),
                "COP"
        );

        Cuenta destino = new Cuenta(
                cuentaDestino,
                new BigDecimal("500.00"),
                "COP"
        );

        asserter.execute(() ->
                Panache.withTransaction(() ->
                        repositorioCuenta.guardar(origen)
                                .chain(() -> repositorioCuenta.guardar(destino))
                )
        );

        ReserveFundsRequest solicitudReserva =
                ReserveFundsRequest.newBuilder()
                        .setIdTransaccion(idTransaccion)
                        .setCuentaOrigen(cuentaOrigen)
                        .setCuentaDestino(cuentaDestino)
                        .setMonto("100.00")
                        .setMoneda("COP")
                        .build();

        asserter.assertThat(
                () -> cliente.reserveFunds(solicitudReserva),
                respuesta -> assertEquals(
                        Status.STATUS_RESERVED,
                        respuesta.getEstado()
                )
        );


        ConfirmTransactionRequest solicitudConfirmacion =
                ConfirmTransactionRequest.newBuilder()
                        .setIdTransaccion(idTransaccion)
                        .build();

        asserter.assertThat(
                () -> cliente.confirmTransaction(solicitudConfirmacion),
                respuesta -> assertEquals(
                        Status.STATUS_CONFIRMED,
                        respuesta.getEstado()
                )
        );
    }

    @Test
    @RunOnVertxContext
    void deberiaCompensarTransferenciaPorGrpc(UniAsserter asserter) {
        String idTransaccion = "TX-GRPC-002";

        String cuentaOrigen = "ACC-GRPC-300";
        String cuentaDestino = "ACC-GRPC-400";

        Cuenta origen = new Cuenta(
                cuentaOrigen,
                new BigDecimal("1000.00"),
                "COP"
        );

        Cuenta destino = new Cuenta(
                cuentaDestino,
                new BigDecimal("500.00"),
                "COP"
        );

        asserter.execute(() ->
                Panache.withTransaction(() ->
                        repositorioCuenta.guardar(origen)
                                .chain(() -> repositorioCuenta.guardar(destino))
                )
        );

        ReserveFundsRequest solicitudReserva =
                ReserveFundsRequest.newBuilder()
                        .setIdTransaccion(idTransaccion)
                        .setCuentaOrigen(cuentaOrigen)
                        .setCuentaDestino(cuentaDestino)
                        .setMonto("100.00")
                        .setMoneda("COP")
                        .build();

        asserter.assertThat(
                () -> cliente.reserveFunds(solicitudReserva),
                respuesta -> assertEquals(
                        Status.STATUS_RESERVED,
                        respuesta.getEstado()
                )
        );


        CompensateTransactionRequest solicitudCompensacion =
                CompensateTransactionRequest.newBuilder()
                        .setIdTransaccion(idTransaccion)
                        .build();

        asserter.assertThat(
                () -> cliente.compensateTransaction(solicitudCompensacion),
                respuesta -> assertEquals(
                        Status.STATUS_COMPENSATED,
                        respuesta.getEstado()
                )
        );
    }
}
