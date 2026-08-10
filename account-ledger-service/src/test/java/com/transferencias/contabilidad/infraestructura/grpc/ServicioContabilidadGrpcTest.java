package com.transferencias.contabilidad.infraestructura.grpc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import com.transferencias.contabilidad.aplicacion.ServicioContabilidad;
import com.transferencias.contabilidad.dominio.excepciones.CuentaNoEncontradaException;
import com.transferencias.contabilidad.dominio.excepciones.FondosInsuficientesException;
import com.transferencias.contabilidad.dominio.excepciones.ReservaNoEncontradaException;
import com.transferencias.contratos.libromayor.v1.CompensateTransactionRequest;
import com.transferencias.contratos.libromayor.v1.ConfirmTransactionRequest;
import com.transferencias.contratos.libromayor.v1.ReserveFundsRequest;
import com.transferencias.contratos.libromayor.v1.Status;

import io.grpc.StatusRuntimeException;
import io.smallrye.mutiny.Uni;

class ServicioContabilidadGrpcTest {

    @Mock
    ServicioContabilidad servicioContabilidad;

    @Mock
    SimuladorFalloConfirmacion simuladorFallo;

    ServicioContabilidadGrpc servicioGrpc;

    @BeforeEach
    void preparar() {
        MockitoAnnotations.openMocks(this);

        servicioGrpc = new ServicioContabilidadGrpc(
                servicioContabilidad,
                simuladorFallo
        );

        when(simuladorFallo.debeFallar())
                .thenReturn(false);
    }

    @Test
    void deberiaReservarFondos() {
        ReserveFundsRequest solicitud = ReserveFundsRequest.newBuilder()
                .setIdTransaccion("TX-001")
                .setCuentaOrigen("ACC-100")
                .setCuentaDestino("ACC-200")
                .setMonto("100.00")
                .setMoneda("COP")
                .build();

        when(
                servicioContabilidad.reservarFondos(
                        "TX-001",
                        "ACC-100",
                        "ACC-200",
                        new BigDecimal("100.00")
                )
        ).thenReturn(Uni.createFrom().voidItem());

        var respuesta = servicioGrpc.reserveFunds(solicitud)
                .await()
                .indefinitely();

        assertEquals(
                Status.STATUS_RESERVED,
                respuesta.getEstado()
        );
    }

    @Test
    void deberiaConfirmarTransaccion() {
        ConfirmTransactionRequest solicitud =
                ConfirmTransactionRequest.newBuilder()
                        .setIdTransaccion("TX-001")
                        .build();

        when(servicioContabilidad.confirmarTransaccion("TX-001"))
                .thenReturn(Uni.createFrom().voidItem());

        var respuesta = servicioGrpc.confirmTransaction(solicitud)
                .await()
                .indefinitely();

        assertEquals(
                Status.STATUS_CONFIRMED,
                respuesta.getEstado()
        );
    }

    @Test
    void deberiaCompensarTransaccion() {
        CompensateTransactionRequest solicitud =
                CompensateTransactionRequest.newBuilder()
                        .setIdTransaccion("TX-001")
                        .build();

        when(servicioContabilidad.compensarTransaccion("TX-001"))
                .thenReturn(Uni.createFrom().voidItem());

        var respuesta = servicioGrpc.compensateTransaction(solicitud)
                .await()
                .indefinitely();

        assertEquals(
                Status.STATUS_COMPENSATED,
                respuesta.getEstado()
        );
    }

    @Test
    void deberiaResponderFondosInsuficientes() {
        ReserveFundsRequest solicitud = ReserveFundsRequest.newBuilder()
                .setIdTransaccion("TX-001")
                .setCuentaOrigen("ACC-100")
                .setCuentaDestino("ACC-200")
                .setMonto("2000.00")
                .setMoneda("COP")
                .build();

        when(
                servicioContabilidad.reservarFondos(
                        "TX-001",
                        "ACC-100",
                        "ACC-200",
                        new BigDecimal("2000.00")
                )
        ).thenReturn(
                Uni.createFrom().failure(
                        new FondosInsuficientesException()
                )
        );

        var respuesta = servicioGrpc.reserveFunds(solicitud)
                .await()
                .indefinitely();

        assertEquals(
                Status.STATUS_INSUFFICIENT_FUNDS,
                respuesta.getEstado()
        );
    }

    @Test
    void deberiaResponderCuentaNoEncontrada() {
        ReserveFundsRequest solicitud = ReserveFundsRequest.newBuilder()
                .setIdTransaccion("TX-001")
                .setCuentaOrigen("ACC-999")
                .setCuentaDestino("ACC-200")
                .setMonto("100.00")
                .setMoneda("COP")
                .build();

        when(
                servicioContabilidad.reservarFondos(
                        "TX-001",
                        "ACC-999",
                        "ACC-200",
                        new BigDecimal("100.00")
                )
        ).thenReturn(
                Uni.createFrom().failure(
                        new CuentaNoEncontradaException("ACC-999")
                )
        );

        var respuesta = servicioGrpc.reserveFunds(solicitud)
                .await()
                .indefinitely();

        assertEquals(
                Status.STATUS_ACCOUNT_NOT_FOUND,
                respuesta.getEstado()
        );
    }

    @Test
    void deberiaResponderTransaccionNoEncontradaAlConfirmar() {
        ConfirmTransactionRequest solicitud =
                ConfirmTransactionRequest.newBuilder()
                        .setIdTransaccion("TX-999")
                        .build();

        when(servicioContabilidad.confirmarTransaccion("TX-999"))
                .thenReturn(
                        Uni.createFrom().failure(
                                new ReservaNoEncontradaException("TX-999")
                        )
                );

        var respuesta = servicioGrpc.confirmTransaction(solicitud)
                .await()
                .indefinitely();

        assertEquals(
                Status.STATUS_TRANSACTION_NOT_FOUND,
                respuesta.getEstado()
        );
    }

    @Test
    void deberiaFallarConfirmacionCuandoSeSimulaErrorTecnico() {
        ConfirmTransactionRequest solicitud =
                ConfirmTransactionRequest.newBuilder()
                        .setIdTransaccion("TX-001")
                        .build();

        // En este caso forzamos el fallo antes de llegar al servicio
        when(simuladorFallo.debeFallar())
                .thenReturn(true);

        StatusRuntimeException error = assertThrows(
                StatusRuntimeException.class,
                () -> servicioGrpc.confirmTransaction(solicitud)
                        .await()
                        .indefinitely()
        );

        assertEquals(
                io.grpc.Status.Code.UNAVAILABLE,
                error.getStatus().getCode()
        );

        verify(servicioContabilidad, never())
                .confirmarTransaccion("TX-001");
    }
}
