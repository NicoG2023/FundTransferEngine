package com.transferencias.contabilidad.infraestructura.grpc;

import java.math.BigDecimal;

import org.jboss.logging.Logger;

import com.transferencias.contabilidad.aplicacion.ServicioContabilidad;
import com.transferencias.contabilidad.dominio.excepciones.CuentaNoEncontradaException;
import com.transferencias.contabilidad.dominio.excepciones.FondosInsuficientesException;
import com.transferencias.contabilidad.dominio.excepciones.ReservaNoEncontradaException;
import com.transferencias.contratos.libromayor.v1.CompensateTransactionRequest;
import com.transferencias.contratos.libromayor.v1.CompensateTransactionResponse;
import com.transferencias.contratos.libromayor.v1.ConfirmTransactionRequest;
import com.transferencias.contratos.libromayor.v1.ConfirmTransactionResponse;
import com.transferencias.contratos.libromayor.v1.LibroMayorService;
import com.transferencias.contratos.libromayor.v1.ReserveFundsRequest;
import com.transferencias.contratos.libromayor.v1.ReserveFundsResponse;
import com.transferencias.contratos.libromayor.v1.Status;

import io.quarkus.grpc.GrpcService;
import io.smallrye.mutiny.Uni;
import jakarta.inject.Inject;

@GrpcService
public class ServicioContabilidadGrpc implements LibroMayorService {

    private static final Logger LOG =
            Logger.getLogger(ServicioContabilidadGrpc.class);

    private final ServicioContabilidad servicioContabilidad;
    private final SimuladorFalloConfirmacion simuladorFallo;

    @Inject
    public ServicioContabilidadGrpc(
            ServicioContabilidad servicioContabilidad,
            SimuladorFalloConfirmacion simuladorFallo
    ) {
        this.servicioContabilidad = servicioContabilidad;
        this.simuladorFallo = simuladorFallo;
    }

    @Override
    public Uni<ReserveFundsResponse> reserveFunds(
            ReserveFundsRequest request
    ) {

        String traceId = InterceptorTraceIdGrpc.obtenerTraceId();

        LOG.infof(
                "[traceId=%s] ReserveFunds recibido para la transaccion %s",
                traceId,
                request.getIdTransaccion()
        );

        BigDecimal monto = new BigDecimal(request.getMonto());

        ReserveFundsResponse respuestaReservada =
                ReserveFundsResponse.newBuilder()
                        .setEstado(Status.STATUS_RESERVED)
                        .setMensaje("Fondos reservados")
                        .build();

        ReserveFundsResponse respuestaSinFondos =
                ReserveFundsResponse.newBuilder()
                        .setEstado(Status.STATUS_INSUFFICIENT_FUNDS)
                        .setMensaje("Fondos insuficientes")
                        .build();

        ReserveFundsResponse respuestaCuentaNoEncontrada =
                ReserveFundsResponse.newBuilder()
                        .setEstado(Status.STATUS_ACCOUNT_NOT_FOUND)
                        .setMensaje("Cuenta no encontrada")
                        .build();

        return servicioContabilidad.reservarFondos(
                        request.getIdTransaccion(),
                        request.getCuentaOrigen(),
                        request.getCuentaDestino(),
                        monto
                )
                .replaceWith(respuestaReservada)
                .onFailure(FondosInsuficientesException.class)
                .recoverWithItem(respuestaSinFondos)
                .onFailure(CuentaNoEncontradaException.class)
                .recoverWithItem(respuestaCuentaNoEncontrada);
    }

    @Override
    public Uni<ConfirmTransactionResponse> confirmTransaction(
            ConfirmTransactionRequest request
    ) {
        String idTransaccion = request.getIdTransaccion();

        String traceId = InterceptorTraceIdGrpc.obtenerTraceId();

        LOG.infof(
                "[traceId=%s] ConfirmTransaction recibido para la transaccion %s",
                traceId,
                idTransaccion
        );

        // Este fallo se usa para probar los reintentos desde el orquestador
        if (simuladorFallo.debeFallar()) {
            var errorTemporal = io.grpc.Status.UNAVAILABLE
                    .withDescription("Fallo temporal simulado")
                    .asRuntimeException();

            return Uni.createFrom().failure(errorTemporal);
        }

        ConfirmTransactionResponse respuestaConfirmada =
                ConfirmTransactionResponse.newBuilder()
                        .setEstado(Status.STATUS_CONFIRMED)
                        .setMensaje("Transaccion confirmada")
                        .build();

        ConfirmTransactionResponse respuestaSinTransaccion =
                ConfirmTransactionResponse.newBuilder()
                        .setEstado(Status.STATUS_TRANSACTION_NOT_FOUND)
                        .setMensaje("Fondos insuficientes")
                        .build();

        ConfirmTransactionResponse respuestaCuentaNoEncontrada =
                ConfirmTransactionResponse.newBuilder()
                        .setEstado(Status.STATUS_ACCOUNT_NOT_FOUND)
                        .setMensaje("Cuenta no encontrada")
                        .build();

        return servicioContabilidad.confirmarTransaccion(idTransaccion)
                .replaceWith(respuestaConfirmada)
                .onFailure(ReservaNoEncontradaException.class)
                .recoverWithItem(respuestaSinTransaccion)
                .onFailure(CuentaNoEncontradaException.class)
                .recoverWithItem(respuestaCuentaNoEncontrada);
    }

    @Override
    public Uni<CompensateTransactionResponse> compensateTransaction(
            CompensateTransactionRequest request
    ) {
        String idTransaccion = request.getIdTransaccion();

        String traceId = InterceptorTraceIdGrpc.obtenerTraceId();

        LOG.infof(
                "[traceId=%s] CompensateTransaction recibido para la transaccion %s",
                traceId,
                idTransaccion
        );

        CompensateTransactionResponse respuestaCompensada =
                CompensateTransactionResponse.newBuilder()
                        .setEstado(Status.STATUS_COMPENSATED)
                        .setMensaje("Transaccion compensada")
                        .build();

        CompensateTransactionResponse respuestaSinTransaccion =
                CompensateTransactionResponse.newBuilder()
                        .setEstado(Status.STATUS_TRANSACTION_NOT_FOUND)
                        .setMensaje("Fondos insuficientes")
                        .build();

        CompensateTransactionResponse respuestaCuentaNoEncontrada =
                CompensateTransactionResponse.newBuilder()
                        .setEstado(Status.STATUS_ACCOUNT_NOT_FOUND)
                        .setMensaje("Cuenta no encontrada")
                        .build();

        return servicioContabilidad.compensarTransaccion(idTransaccion)
                .replaceWith(respuestaCompensada)
                .onFailure(ReservaNoEncontradaException.class)
                .recoverWithItem(respuestaSinTransaccion)
                .onFailure(CuentaNoEncontradaException.class)
                .recoverWithItem(respuestaCuentaNoEncontrada);
    }
}
