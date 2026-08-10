package com.transferencias.orquestador.aplicacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.transferencias.contratos.libromayor.v1.CompensateTransactionResponse;
import com.transferencias.contratos.libromayor.v1.ConfirmTransactionResponse;
import com.transferencias.contratos.libromayor.v1.LibroMayorService;
import com.transferencias.contratos.libromayor.v1.ReserveFundsResponse;
import com.transferencias.contratos.libromayor.v1.Status;
import com.transferencias.orquestador.dominio.modelo.Transaccion;
import com.transferencias.orquestador.dominio.modelo.enums.EstadoTransaccion;
import com.transferencias.orquestador.dominio.repositorios.RepositorioTransaccion;

import io.quarkus.grpc.GrpcClient;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.smallrye.faulttolerance.api.CircuitBreakerMaintenance;
import io.smallrye.mutiny.Uni;
import jakarta.inject.Inject;

@QuarkusTest
class ServicioSagaTransaccionIntegracionTest {

    @Inject
    ServicioSagaTransaccion servicioSaga;

    @Inject
    RepositorioTransaccion repositorio;

    @Inject
    CircuitBreakerMaintenance circuitBreakerMaintenance;

    @InjectMock
    @GrpcClient("contabilidad")
    LibroMayorService clienteGrpc;

    @BeforeEach
    void reiniciarCircuitBreaker() {
        circuitBreakerMaintenance.reset("confirmar-transaccion");
    }

    @Test
    void deberiaCompletarTransaccionCuandoLaSagaEsExitosa() {
        ReserveFundsResponse reservaAceptada =
                ReserveFundsResponse.newBuilder()
                        .setEstado(Status.STATUS_RESERVED)
                        .build();

        when(clienteGrpc.reserveFunds(any()))
                .thenReturn(Uni.createFrom().item(reservaAceptada));


        ConfirmTransactionResponse confirmacionAceptada =
                ConfirmTransactionResponse.newBuilder()
                        .setEstado(Status.STATUS_CONFIRMED)
                        .build();

        when(clienteGrpc.confirmTransaction(any()))
                .thenReturn(Uni.createFrom().item(confirmacionAceptada));

        BigDecimal monto = new BigDecimal("100.00");

        Transaccion transaccion = servicioSaga.ejecutar(
                "ACC-100",
                "ACC-200",
                monto,
                "COP"
        );

        assertEquals(
                EstadoTransaccion.COMPLETED,
                transaccion.getEstado()
        );


        Transaccion transaccionGuardada = repositorio
                .buscarPorId(transaccion.getId())
                .orElseThrow();

        assertEquals(
                EstadoTransaccion.COMPLETED,
                transaccionGuardada.getEstado()
        );

        verify(clienteGrpc, never())
                .compensateTransaction(any());
    }

    @Test
    void deberiaCompensarCuandoFallaLaConfirmacion() {
        ReserveFundsResponse reservaAceptada =
                ReserveFundsResponse.newBuilder()
                        .setEstado(Status.STATUS_RESERVED)
                        .build();

        when(clienteGrpc.reserveFunds(any()))
                .thenReturn(Uni.createFrom().item(reservaAceptada));


        var falloTemporal = io.grpc.Status.UNAVAILABLE
                .withDescription("Fallo temporal")
                .asRuntimeException();

        when(clienteGrpc.confirmTransaction(any()))
                .thenReturn(
                        Uni.createFrom().failure(falloTemporal)
                );

        CompensateTransactionResponse compensacionAceptada =
                CompensateTransactionResponse.newBuilder()
                        .setEstado(Status.STATUS_COMPENSATED)
                        .build();

        when(clienteGrpc.compensateTransaction(any()))
                .thenReturn(Uni.createFrom().item(compensacionAceptada));


        Transaccion transaccion = servicioSaga.ejecutar(
                "ACC-100",
                "ACC-200",
                new BigDecimal("100.00"),
                "COP"
        );

        assertEquals(
                EstadoTransaccion.CANCELLED_COMPENSATED,
                transaccion.getEstado()
        );

        Transaccion transaccionGuardada = repositorio
                .buscarPorId(transaccion.getId())
                .orElseThrow();

        assertEquals(
                EstadoTransaccion.CANCELLED_COMPENSATED,
                transaccionGuardada.getEstado()
        );


        verify(clienteGrpc)
                .compensateTransaction(any());

        // Se intenta una vez y luego se hacen los dos reintentos configurados
        verify(clienteGrpc, times(3))
                .confirmTransaction(any());
    }
}
