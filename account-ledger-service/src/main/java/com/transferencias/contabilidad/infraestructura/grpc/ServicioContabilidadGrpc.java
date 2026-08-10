package com.transferencias.contabilidad.infraestructura.grpc;

import java.math.BigDecimal;
import com.transferencias.contabilidad.aplicacion.ServicioContabilidad;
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

    @Inject
    public ServicioContabilidadGrpc(ServicioContabilidad servicioContabilidad){
        this.servicioContabilidad = servicioContabilidad;
    }

    @Override
    public Uni<ReserveFundsResponse> reserveFunds(ReserveFundsRequest request) {
        BigDecimal monto = new BigDecimal(request.getMonto());

        return servicioContabilidad.reservarFondos(
                request.getIdTransaccion(),
                request.getCuentaOrigen(),
                request.getCuentaDestino(),
                monto
        ).replaceWith(ReserveFundsResponse.newBuilder().setEstado(Status.STATUS_RESERVED).setMensaje("Fondos reservados").build());
    }

    @Override
    public Uni<ConfirmTransactionResponse> confirmTransaction(ConfirmTransactionRequest request) {
        return servicioContabilidad.confirmarTransaccion(request.getIdTransaccion())
                .replaceWith(ConfirmTransactionResponse.newBuilder().setEstado(Status.STATUS_CONFIRMED).setMensaje("Transaccion confirmada").build());
    }

    @Override
    public Uni<CompensateTransactionResponse> compensateTransaction(CompensateTransactionRequest request) {
        return servicioContabilidad.compensarTransaccion(request.getIdTransaccion())
                .replaceWith(CompensateTransactionResponse.newBuilder().setEstado(Status.STATUS_COMPENSATED).setMensaje("Transaccion compensada").build());
    }
}
