package com.transferencias.contabilidad.infraestructura.grpc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import com.transferencias.contabilidad.aplicacion.ServicioContabilidad;
import com.transferencias.contratos.libromayor.v1.CompensateTransactionRequest;
import com.transferencias.contratos.libromayor.v1.ConfirmTransactionRequest;
import com.transferencias.contratos.libromayor.v1.ReserveFundsRequest;
import com.transferencias.contratos.libromayor.v1.Status;
import io.smallrye.mutiny.Uni;

class ServicioContabilidadGrpcTest {

    @Mock
    ServicioContabilidad servicioContabilidad;

    ServicioContabilidadGrpc servicioGrpc;

    @BeforeEach
    void preparar() {
        MockitoAnnotations.openMocks(this);
        servicioGrpc = new ServicioContabilidadGrpc(servicioContabilidad);
    }

    @Test
    void deberiaReservarFondos() {
        ReserveFundsRequest request = ReserveFundsRequest.newBuilder()
                .setIdTransaccion("TX-001")
                .setCuentaOrigen("ACC-100")
                .setCuentaDestino("ACC-200")
                .setMonto("100.00")
                .setMoneda("COP")
                .build();

        when(servicioContabilidad.reservarFondos("TX-001", "ACC-100", "ACC-200", new BigDecimal("100.00")))
                .thenReturn(Uni.createFrom().voidItem());
        var respuesta = servicioGrpc.reserveFunds(request).await().indefinitely();
        assertEquals(Status.STATUS_RESERVED, respuesta.getEstado());
    }

    @Test
    void deberiaConfirmarTransaccion() {
        ConfirmTransactionRequest request =ConfirmTransactionRequest.newBuilder().setIdTransaccion("TX-001").build();

        when(servicioContabilidad.confirmarTransaccion("TX-001")).thenReturn(Uni.createFrom().voidItem());
        var respuesta = servicioGrpc.confirmTransaction(request).await().indefinitely();
        assertEquals(Status.STATUS_CONFIRMED, respuesta.getEstado());
    }

    @Test
    void deberiaCompensarTransaccion() {
        CompensateTransactionRequest request = CompensateTransactionRequest.newBuilder().setIdTransaccion("TX-001").build();

        when(servicioContabilidad.compensarTransaccion("TX-001")).thenReturn(Uni.createFrom().voidItem());
        var respuesta = servicioGrpc.compensateTransaction(request).await().indefinitely();
        assertEquals(Status.STATUS_COMPENSATED, respuesta.getEstado());
    }
}
