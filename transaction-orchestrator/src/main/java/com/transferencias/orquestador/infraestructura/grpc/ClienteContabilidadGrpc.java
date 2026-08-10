package com.transferencias.orquestador.infraestructura.grpc;

import java.math.BigDecimal;

import com.transferencias.contratos.libromayor.v1.CompensateTransactionRequest;
import com.transferencias.contratos.libromayor.v1.CompensateTransactionResponse;
import com.transferencias.contratos.libromayor.v1.ConfirmTransactionRequest;
import com.transferencias.contratos.libromayor.v1.ConfirmTransactionResponse;
import com.transferencias.contratos.libromayor.v1.LibroMayorService;
import com.transferencias.contratos.libromayor.v1.ReserveFundsRequest;
import com.transferencias.contratos.libromayor.v1.ReserveFundsResponse;

import io.quarkus.grpc.GrpcClient;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class ClienteContabilidadGrpc {

    private final LibroMayorService cliente;

    @Inject
    public ClienteContabilidadGrpc(
            @GrpcClient("contabilidad") LibroMayorService cliente
    ) {
        this.cliente = cliente;
    }

    public ReserveFundsResponse reservarFondos(
            String idTransaccion,
            String cuentaOrigen,
            String cuentaDestino,
            BigDecimal monto,
            String moneda
    ) {
        ReserveFundsRequest request = ReserveFundsRequest.newBuilder()
                .setIdTransaccion(idTransaccion)
                .setCuentaOrigen(cuentaOrigen)
                .setCuentaDestino(cuentaDestino)
                .setMonto(monto.toPlainString())
                .setMoneda(moneda)
                .build();

        return cliente.reserveFunds(request)
                .await().indefinitely();
    }

    public ConfirmTransactionResponse confirmarTransaccion(
            String idTransaccion
    ) {
        ConfirmTransactionRequest request =
                ConfirmTransactionRequest.newBuilder()
                        .setIdTransaccion(idTransaccion)
                        .build();

        return cliente.confirmTransaction(request)
                .await().indefinitely();
    }

    public CompensateTransactionResponse compensarTransaccion(
            String idTransaccion
    ) {
        CompensateTransactionRequest request =
                CompensateTransactionRequest.newBuilder()
                        .setIdTransaccion(idTransaccion)
                        .build();

        return cliente.compensateTransaction(request)
                .await().indefinitely();
    }
}
