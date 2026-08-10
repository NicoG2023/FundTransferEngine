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
import com.transferencias.orquestador.infraestructura.observabilidad.ContextoTraceIdGrpcCliente;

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

    private final LibroMayorService clienteContabilidad;

    @Inject
    public ClienteContabilidadGrpc(
            @GrpcClient("contabilidad") LibroMayorService clienteContabilidad
    ) {
        this.clienteContabilidad = clienteContabilidad;
    }

    public ReserveFundsResponse reservarFondos(
            String idTransaccion,
            String cuentaOrigen,
            String cuentaDestino,
            BigDecimal monto,
            String moneda,
            String traceId
    ) {
        ReserveFundsRequest solicitudReserva =
                ReserveFundsRequest.newBuilder()
                        .setIdTransaccion(idTransaccion)
                        .setCuentaOrigen(cuentaOrigen)
                        .setCuentaDestino(cuentaDestino)
                        .setMonto(monto.toPlainString())
                        .setMoneda(moneda)
                        .build();

        LOG.infof(
                "[traceId=%s] Enviando ReserveFunds para la transaccion %s",
                traceId,
                idTransaccion
        );

        return ContextoTraceIdGrpcCliente.ejecutar(
                traceId,
                () -> clienteContabilidad.reserveFunds(solicitudReserva)
                        .await()
                        .indefinitely()
        );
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
            String idTransaccion,
            String traceId
    ) {
        ConfirmTransactionRequest solicitudConfirmacion =
                ConfirmTransactionRequest.newBuilder()
                        .setIdTransaccion(idTransaccion)
                        .build();

        LOG.infof(
                "[traceId=%s] Enviando ConfirmTransaction para la transaccion %s",
                traceId,
                idTransaccion
        );

        try {
            ConfirmTransactionResponse respuesta =
                    ContextoTraceIdGrpcCliente.ejecutar(
                            traceId,
                            () -> clienteContabilidad
                                    .confirmTransaction(solicitudConfirmacion)
                                    .await()
                                    .indefinitely()
                    );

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
            String idTransaccion,
            String traceId
    ) {
        CompensateTransactionRequest solicitudCompensacion =
                CompensateTransactionRequest.newBuilder()
                        .setIdTransaccion(idTransaccion)
                        .build();

        LOG.infof(
                "[traceId=%s] Enviando CompensateTransaction para la transaccion %s",
                traceId,
                idTransaccion
        );

        return ContextoTraceIdGrpcCliente.ejecutar(
                traceId,
                () -> clienteContabilidad
                        .compensateTransaction(solicitudCompensacion)
                        .await()
                        .indefinitely()
        );
    }


    public ConfirmTransactionResponse fallbackConfirmarTransaccion(
            String idTransaccion,
            String traceId
    ) {
        LOG.errorf(
                "[traceId=%s] Se agotaron los mecanismos de resiliencia para la transaccion %s",
                traceId,
                idTransaccion
        );

        String mensaje =
                "No fue posible confirmar la transaccion " + idTransaccion;

        throw new ContabilidadNoDisponibleException(mensaje);
    }

    private boolean esFalloTransitorio(StatusRuntimeException error) {
        Status.Code codigo = error.getStatus().getCode();

        if (codigo == Status.Code.UNAVAILABLE) {
            return true;
        }

        if (codigo == Status.Code.DEADLINE_EXCEEDED) {
            return true;
        }

        return false;
    }
}
