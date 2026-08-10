package com.transferencias.contabilidad.infraestructura.grpc;

import java.util.UUID;

import io.grpc.Context;
import io.grpc.Contexts;
import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;
import io.quarkus.grpc.GlobalInterceptor;
import jakarta.enterprise.context.ApplicationScoped;

@GlobalInterceptor
@ApplicationScoped
public class InterceptorTraceIdGrpc implements ServerInterceptor {

    private static final Metadata.Key<String> TRACE_ID_HEADER =
            Metadata.Key.of(
                    "x-trace-id",
                    Metadata.ASCII_STRING_MARSHALLER
            );

    private static final Context.Key<String> TRACE_ID_CONTEXTO =
            Context.key("traceId");

    @Override
    public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(
            ServerCall<ReqT, RespT> llamada,
            Metadata metadata,
            ServerCallHandler<ReqT, RespT> siguiente
    ) {
        String traceIdRecibido = metadata.get(TRACE_ID_HEADER);
        String traceId = traceIdRecibido;

        if (traceIdRecibido == null) {
            traceId = UUID.randomUUID().toString();
        } else if (traceIdRecibido.isBlank()) {
            traceId = UUID.randomUUID().toString();
        }

        Context contextoLlamada = Context.current()
                .withValue(TRACE_ID_CONTEXTO, traceId);

        return Contexts.interceptCall(
                contextoLlamada,
                llamada,
                metadata,
                siguiente
        );
    }

    public static String obtenerTraceId() {
        String traceIdActual = TRACE_ID_CONTEXTO.get();

        if (traceIdActual == null) {
            return "sin-trace-id";
        }

        return traceIdActual;
    }
}
