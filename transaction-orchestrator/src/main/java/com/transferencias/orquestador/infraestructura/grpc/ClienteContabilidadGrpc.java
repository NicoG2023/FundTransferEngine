package com.transferencias.orquestador.infraestructura.grpc;

import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;

import org.eclipse.microprofile.faulttolerance.Bulkhead;
import org.eclipse.microprofile.faulttolerance.CircuitBreaker;
import org.eclipse.microprofile.faulttolerance.Fallback;
import org.eclipse.microprofile.faulttolerance.Retry;
import org.eclipse.microprofile.faulttolerance.Timeout;
import org.eclipse.microprofile.faulttolerance.exceptions.BulkheadException;
import org.eclipse.microprofile.faulttolerance.exceptions.CircuitBreakerOpenException;
import org.eclipse.microprofile.faulttolerance.exceptions.TimeoutException;
import org.jboss.logging.Logger;

import com.transferencias.contratos.libromayor.v1.CompensateTransactionRequest;
import com.transferencias.contratos.libromayor.v1.CompensateTransactionResponse;
import com.transferencias.contratos.libromayor.v1.ConfirmTransactionRequest;
import com.transferencias.contratos.libromayor.v1.ConfirmTransactionResponse;
import com.transferencias.contratos.libromayor.v1.LibroMayorService;
import com.transferencias.contratos.libromayor.v1.ReserveFundsRequest;
import com.transferencias.contratos.libromayor.v1.ReserveFundsResponse;
import com.transferencias.orquestador.dominio.excepciones.ContabilidadNoDisponibleException;
import com.transferencias.orquestador.dominio.excepciones.FalloTransitorioContabilidadException;

import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.quarkus.grpc.GrpcClient;
import io.smallrye.faulttolerance.api.CircuitBreakerName;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class ClienteContabilidadGrpc {

    private static final Logger LOG =
            Logger.getLogger(ClienteContabilidadGrpc.class);

    private final LibroMayorService servicioContabilidad;

    @Inject
    public ClienteContabilidadGrpc(
            @GrpcClient("contabilidad") LibroMayorService servicioContabilidad
    ) {
        this.servicioContabilidad = servicioContabilidad;
    }

    public ReserveFundsResponse reservarFondos(
            String idTransaccion,
            String cuentaOrigen,
            String cuentaDestino,
            BigDecimal monto,
            String moneda
    ) {
        ReserveFundsRequest peticionReserva =
                ReserveFundsRequest.newBuilder()
                        .setIdTransaccion(idTransaccion)
                        .setCuentaOrigen(cuentaOrigen)
                        .setCuentaDestino(cuentaDestino)
                        .setMonto(monto.toPlainString())
                        .setMoneda(moneda)
                        .build();

        return servicioContabilidad.reserveFunds(peticionReserva)
                .await()
                .indefinitely();
    }


    @CircuitBreakerName("confirmar-transaccion")
    @Retry(
            maxRetries = 2,
            delay = 200,
            delayUnit = ChronoUnit.MILLIS,
            retryOn = {
                    FalloTransitorioContabilidadException.class,
                    TimeoutException.class
            }
    )
    @Timeout(
            value = 1500,
            unit = ChronoUnit.MILLIS
    )
    @CircuitBreaker(
            requestVolumeThreshold = 4,
            failureRatio = 0.5,
            delay = 5,
            delayUnit = ChronoUnit.SECONDS,
            successThreshold = 2,
            failOn = {
                    FalloTransitorioContabilidadException.class,
                    TimeoutException.class
            }
    )
    @Bulkhead(10)
    @Fallback(
            fallbackMethod = "fallbackConfirmarTransaccion",
            applyOn = {
                    FalloTransitorioContabilidadException.class,
                    TimeoutException.class,
                    CircuitBreakerOpenException.class,
                    BulkheadException.class
            }
    )
    public ConfirmTransactionResponse confirmarTransaccion(
            String idTransaccion
    ) {
        ConfirmTransactionRequest peticionConfirmacion =
                ConfirmTransactionRequest.newBuilder()
                        .setIdTransaccion(idTransaccion)
                        .build();

        try {
            ConfirmTransactionResponse respuesta =
                    servicioContabilidad.confirmTransaction(peticionConfirmacion)
                            .await()
                            .indefinitely();

            return respuesta;

        } catch (StatusRuntimeException error) {
            if (esFalloTransitorio(error)) {
                throw new FalloTransitorioContabilidadException(
                        "Fallo temporal al confirmar la transaccion",
                        error
                );
            }

            throw error;
        }
    }

    public CompensateTransactionResponse compensarTransaccion(
            String idTransaccion
    ) {
        CompensateTransactionRequest peticion =
                CompensateTransactionRequest.newBuilder()
                        .setIdTransaccion(idTransaccion)
                        .build();

        CompensateTransactionResponse respuesta =
                servicioContabilidad.compensateTransaction(peticion)
                        .await()
                        .indefinitely();

        return respuesta;
    }


    public ConfirmTransactionResponse fallbackConfirmarTransaccion(
            String idTransaccion
    ) {
        LOG.errorf(
                "Se agotaron los mecanismos de resiliencia para la transaccion %s",
                idTransaccion
        );

        String mensajeError =
                "No fue posible confirmar la transaccion " + idTransaccion;

        throw new ContabilidadNoDisponibleException(mensajeError);
    }

    private boolean esFalloTransitorio(StatusRuntimeException error) {
        Status.Code codigoGrpc = error.getStatus().getCode();

        if (codigoGrpc == Status.Code.UNAVAILABLE) {
            return true;
        }

        if (codigoGrpc == Status.Code.DEADLINE_EXCEEDED) {
            return true;
        }

        return false;
    }
}
