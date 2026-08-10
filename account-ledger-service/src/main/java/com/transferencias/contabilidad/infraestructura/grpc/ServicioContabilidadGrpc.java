package com.transferencias.contabilidad.infraestructura.grpc;

import java.math.BigDecimal;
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

    private final ServicioContabilidad servicioContabilidad;
    private final SimuladorFalloConfirmacion simuladorFallo;

    @Inject
    public ServicioContabilidadGrpc(ServicioContabilidad servicioContabilidad,SimuladorFalloConfirmacion simuladorFallo) {
        this.servicioContabilidad = servicioContabilidad;
        this.simuladorFallo = simuladorFallo;
    }

    @Override
    public Uni<ReserveFundsResponse> reserveFunds(ReserveFundsRequest request) {
        BigDecimal monto = new BigDecimal(request.getMonto());

        return servicioContabilidad.reservarFondos(
                request.getIdTransaccion(),
                request.getCuentaOrigen(),
                request.getCuentaDestino(),
                monto
        ).replaceWith(ReserveFundsResponse.newBuilder().setEstado(Status.STATUS_RESERVED).setMensaje("Fondos reservados").build())
        .onFailure(FondosInsuficientesException.class).recoverWithItem(
            ReserveFundsResponse.newBuilder().setEstado(Status.STATUS_INSUFFICIENT_FUNDS).setMensaje("Fondos insuficientes").build())
        .onFailure(CuentaNoEncontradaException.class)
        .recoverWithItem(
                ReserveFundsResponse.newBuilder().setEstado(Status.STATUS_ACCOUNT_NOT_FOUND).setMensaje("Cuenta no encontrada").build()
        );
    }

    @Override
    public Uni<ConfirmTransactionResponse> confirmTransaction(ConfirmTransactionRequest request) {
        //en este if se simula un fallo temporal para probar reintentos y compensaciones
        //desde el orquestador.
        if (simuladorFallo.debeFallar()) {
            return Uni.createFrom().failure(io.grpc.Status.UNAVAILABLE.withDescription("Fallo temporal simulado").asRuntimeException());
        }

        return servicioContabilidad.confirmarTransaccion(request.getIdTransaccion())
                .replaceWith(ConfirmTransactionResponse.newBuilder().setEstado(Status.STATUS_CONFIRMED).setMensaje("Transaccion confirmada").build())
                .onFailure(ReservaNoEncontradaException.class).recoverWithItem(
                    ConfirmTransactionResponse.newBuilder().setEstado(Status.STATUS_TRANSACTION_NOT_FOUND).setMensaje("Fondos insuficientes").build())
                .onFailure(CuentaNoEncontradaException.class)
                .recoverWithItem(
                        ConfirmTransactionResponse.newBuilder().setEstado(Status.STATUS_ACCOUNT_NOT_FOUND).setMensaje("Cuenta no encontrada").build()
                );
    }

    @Override
    public Uni<CompensateTransactionResponse> compensateTransaction(CompensateTransactionRequest request) {
        return servicioContabilidad.compensarTransaccion(request.getIdTransaccion())
                .replaceWith(CompensateTransactionResponse.newBuilder().setEstado(Status.STATUS_COMPENSATED).setMensaje("Transaccion compensada").build())
                .onFailure(ReservaNoEncontradaException.class).recoverWithItem(
                    CompensateTransactionResponse.newBuilder().setEstado(Status.STATUS_TRANSACTION_NOT_FOUND).setMensaje("Fondos insuficientes").build())
                .onFailure(CuentaNoEncontradaException.class)
                .recoverWithItem(
                        CompensateTransactionResponse.newBuilder().setEstado(Status.STATUS_ACCOUNT_NOT_FOUND).setMensaje("Cuenta no encontrada").build()
                );
    }
}
