package com.transferencias.orquestador.infraestructura.observabilidad;

import java.util.function.Supplier;

import io.grpc.Context;

public final class ContextoTraceIdGrpcCliente {

    private static final Context.Key<String> TRACE_ID =
            Context.key("trace-id-cliente");

    private ContextoTraceIdGrpcCliente() {
    }

    public static <T> T ejecutar(
            String traceId,
            Supplier<T> operacion
    ) {
        Context contextoConTrace = Context.current()
                .withValue(TRACE_ID, traceId);

        Context contextoAnterior = contextoConTrace.attach();

        try {
            return operacion.get();
        } finally {
            contextoConTrace.detach(contextoAnterior);
        }
    }

    static String obtener() {
        String traceIdActual = TRACE_ID.get();

        return traceIdActual;
    }
}
