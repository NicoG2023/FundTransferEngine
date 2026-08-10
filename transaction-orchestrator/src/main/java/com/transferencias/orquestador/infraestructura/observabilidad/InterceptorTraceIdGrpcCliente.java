package com.transferencias.orquestador.infraestructura.observabilidad;

import io.grpc.CallOptions;
import io.grpc.Channel;
import io.grpc.ClientCall;
import io.grpc.ClientInterceptor;
import io.grpc.ForwardingClientCall;
import io.grpc.Metadata;
import io.grpc.MethodDescriptor;
import io.quarkus.grpc.GlobalInterceptor;
import jakarta.enterprise.context.ApplicationScoped;

@GlobalInterceptor
@ApplicationScoped
public class InterceptorTraceIdGrpcCliente implements ClientInterceptor {

    private static final Metadata.Key<String> TRACE_ID_KEY =
            Metadata.Key.of(
                    "x-trace-id",
                    Metadata.ASCII_STRING_MARSHALLER
            );

    @Override
    public <ReqT, RespT> ClientCall<ReqT, RespT> interceptCall(
            MethodDescriptor<ReqT, RespT> metodo,
            CallOptions opciones,
            Channel canal
    ) {
        String traceIdActual = ContextoTraceIdGrpcCliente.obtener();

        ClientCall<ReqT, RespT> llamadaGrpc =
                canal.newCall(metodo, opciones);

        return new ForwardingClientCall.SimpleForwardingClientCall<>(
                llamadaGrpc
        ) {
            @Override
            public void start(
                    Listener<RespT> listener,
                    Metadata headers
            ) {
                if (traceIdActual != null) {
                    if (!traceIdActual.isBlank()) {
                        headers.put(TRACE_ID_KEY, traceIdActual);
                    }
                }

                super.start(listener, headers);
            }
        };
    }
}
