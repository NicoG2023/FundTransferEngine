package com.transferencias.orquestador.api;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.transferencias.contratos.libromayor.v1.ConfirmTransactionResponse;
import com.transferencias.contratos.libromayor.v1.LibroMayorService;
import com.transferencias.contratos.libromayor.v1.ReserveFundsResponse;
import com.transferencias.contratos.libromayor.v1.Status;

import io.quarkus.grpc.GrpcClient;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.smallrye.mutiny.Uni;
import jakarta.ws.rs.core.MediaType;

@QuarkusTest
class RecursoTransaccionesIntegracionTest {

    @InjectMock
    @GrpcClient("contabilidad")
    LibroMayorService clienteGrpc;

    @BeforeEach
    void prepararGrpc() {
        ReserveFundsResponse reservaCorrecta =
                ReserveFundsResponse.newBuilder()
                        .setEstado(Status.STATUS_RESERVED)
                        .build();

        when(clienteGrpc.reserveFunds(any()))
                .thenReturn(Uni.createFrom().item(reservaCorrecta));

        ConfirmTransactionResponse confirmacionCorrecta =
                ConfirmTransactionResponse.newBuilder()
                        .setEstado(Status.STATUS_CONFIRMED)
                        .build();

        when(clienteGrpc.confirmTransaction(any()))
                .thenReturn(Uni.createFrom().item(confirmacionCorrecta));
    }

    @Test
    void deberiaCrearYConsultarTransaccion() {
        String solicitud = """
                {
                  "cuentaOrigen": "ACC-100",
                  "cuentaDestino": "ACC-200",
                  "monto": 100.00,
                  "moneda": "COP"
                }
                """;

        String idTransaccion = given()
                .contentType(ContentType.JSON)
                .body(solicitud)
                .when()
                .post("/api/v1/transactions")
                .then()
                .statusCode(201)
                .body("cuentaOrigen", equalTo("ACC-100"))
                .body("cuentaDestino", equalTo("ACC-200"))
                .body("moneda", equalTo("COP"))
                .body("estado", equalTo("COMPLETED"))
                .extract()
                .path("id");


        given()
                .when()
                .get("/api/v1/transactions/{id}", idTransaccion)
                .then()
                .statusCode(200)
                .body("id", equalTo(idTransaccion))
                .body("estado", equalTo("COMPLETED"));


        // También comprobamos que se hayan publicado los estados de la transaccion
        given()
                .accept(MediaType.SERVER_SENT_EVENTS)
                .when()
                .get("/api/v1/transactions/{id}/events", idTransaccion)
                .then()
                .statusCode(200)
                .body(containsString("PENDING"))
                .body(containsString("RESERVED"))
                .body(containsString("COMPLETED"));
    }

    @Test
    void deberiaRechazarTransaccionCuandoNoHayFondos() {
        ReserveFundsResponse reservaRechazada =
                ReserveFundsResponse.newBuilder()
                        .setEstado(Status.STATUS_INSUFFICIENT_FUNDS)
                        .build();

        // En este test la reserva responde distinto al comportamiento normal
        when(clienteGrpc.reserveFunds(any()))
                .thenReturn(Uni.createFrom().item(reservaRechazada));

        String solicitud = """
                {
                  "cuentaOrigen": "ACC-100",
                  "cuentaDestino": "ACC-200",
                  "monto": 5000.00,
                  "moneda": "COP"
                }
                """;

        given()
                .contentType(ContentType.JSON)
                .body(solicitud)
                .when()
                .post("/api/v1/transactions")
                .then()
                .statusCode(422)
                .body("codigo", equalTo("RESERVA_RECHAZADA"));
    }
}
