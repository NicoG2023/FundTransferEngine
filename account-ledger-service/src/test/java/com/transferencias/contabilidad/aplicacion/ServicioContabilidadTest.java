package com.transferencias.contabilidad.aplicacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import com.transferencias.contabilidad.dominio.excepciones.CuentaNoEncontradaException;
import com.transferencias.contabilidad.dominio.excepciones.FondosInsuficientesException;
import com.transferencias.contabilidad.dominio.excepciones.ReservaNoEncontradaException;
import com.transferencias.contabilidad.dominio.modelo.Cuenta;
import com.transferencias.contabilidad.dominio.modelo.Reserva;
import com.transferencias.contabilidad.dominio.modelo.enums.EstadoReserva;
import com.transferencias.contabilidad.dominio.repositorios.RepositorioCuenta;
import com.transferencias.contabilidad.dominio.repositorios.RepositorioReserva;

import io.smallrye.mutiny.Uni;

class ServicioContabilidadTest {

    @Mock
    RepositorioCuenta repositorioCuenta;

    @Mock
    RepositorioReserva repositorioReserva;

    ServicioContabilidad servicio;

    @BeforeEach
    void preparar() {
        MockitoAnnotations.openMocks(this);

        servicio = new ServicioContabilidad(
                repositorioCuenta,
                repositorioReserva
        );

        when(repositorioCuenta.guardar(any(Cuenta.class)))
                .thenReturn(Uni.createFrom().voidItem());

        when(repositorioReserva.guardar(any(Reserva.class)))
                .thenReturn(Uni.createFrom().voidItem());
    }

    @Test
    void deberiaReservarFondosYCrearReserva() {
        Cuenta cuentaOrigen = new Cuenta(
                "ACC-100",
                new BigDecimal("1000.00"),
                "COP"
        );

        when(repositorioCuenta.buscarPorId("ACC-100"))
                .thenReturn(
                        Uni.createFrom().item(Optional.of(cuentaOrigen))
                );

        servicio.reservarFondos(
                "TX-001",
                "ACC-100",
                "ACC-200",
                new BigDecimal("100.00")
        ).await().indefinitely();

        assertEquals(
                new BigDecimal("900.00"),
                cuentaOrigen.getSaldoDisponible()
        );
        assertEquals(
                new BigDecimal("100.00"),
                cuentaOrigen.getSaldoReservado()
        );

        verify(repositorioCuenta).guardar(cuentaOrigen);


        ArgumentCaptor<Reserva> capturador =
                ArgumentCaptor.forClass(Reserva.class);

        verify(repositorioReserva)
                .guardar(capturador.capture());

        Reserva reservaCreada = capturador.getValue();

        assertEquals("TX-001", reservaCreada.getIdTransaccion());
        assertEquals("ACC-100", reservaCreada.getCuentaOrigen());
        assertEquals("ACC-200", reservaCreada.getCuentaDestino());
        assertEquals(
                new BigDecimal("100.00"),
                reservaCreada.getMonto()
        );
        assertEquals(
                EstadoReserva.RESERVADA,
                reservaCreada.getEstado()
        );
    }

    @Test
    void deberiaConfirmarTransaccionYTransferirFondos() {
        Cuenta cuentaOrigen = new Cuenta(
                "ACC-100",
                new BigDecimal("1000.00"),
                "COP"
        );

        Cuenta cuentaDestino = new Cuenta(
                "ACC-200",
                new BigDecimal("500.00"),
                "COP"
        );

        cuentaOrigen.reservarFondos(new BigDecimal("100.00"));

        Reserva reserva = new Reserva(
                "RES-001",
                "TX-001",
                "ACC-100",
                "ACC-200",
                new BigDecimal("100.00")
        );

        when(repositorioReserva.buscarPorIdTransaccion("TX-001"))
                .thenReturn(Uni.createFrom().item(Optional.of(reserva)));

        when(repositorioCuenta.buscarPorId("ACC-100"))
                .thenReturn(Uni.createFrom().item(Optional.of(cuentaOrigen)));

        when(repositorioCuenta.buscarPorId("ACC-200"))
                .thenReturn(Uni.createFrom().item(Optional.of(cuentaDestino)));


        servicio.confirmarTransaccion("TX-001")
                .await()
                .indefinitely();

        assertEquals(
                new BigDecimal("900.00"),
                cuentaOrigen.getSaldoTotal()
        );
        assertEquals(
                new BigDecimal("0.00"),
                cuentaOrigen.getSaldoReservado()
        );

        assertEquals(
                new BigDecimal("600.00"),
                cuentaDestino.getSaldoTotal()
        );
        assertEquals(
                new BigDecimal("600.00"),
                cuentaDestino.getSaldoDisponible()
        );

        assertEquals(
                EstadoReserva.CONFIRMADA,
                reserva.getEstado()
        );

        verify(repositorioCuenta).guardar(cuentaOrigen);
        verify(repositorioCuenta).guardar(cuentaDestino);
        verify(repositorioReserva).guardar(reserva);
    }

    @Test
    void deberiaCompensarTransaccionYLiberarFondos() {
        Cuenta cuentaOrigen = new Cuenta(
                "ACC-100",
                new BigDecimal("1000.00"),
                "COP"
        );

        cuentaOrigen.reservarFondos(new BigDecimal("100.00"));

        Reserva reserva = new Reserva(
                "RES-001",
                "TX-001",
                "ACC-100",
                "ACC-200",
                new BigDecimal("100.00")
        );

        when(repositorioReserva.buscarPorIdTransaccion("TX-001"))
                .thenReturn(Uni.createFrom().item(Optional.of(reserva)));

        when(repositorioCuenta.buscarPorId("ACC-100"))
                .thenReturn(Uni.createFrom().item(Optional.of(cuentaOrigen)));

        servicio.compensarTransaccion("TX-001")
                .await()
                .indefinitely();

        assertEquals(
                new BigDecimal("1000.00"),
                cuentaOrigen.getSaldoDisponible()
        );
        assertEquals(
                new BigDecimal("0.00"),
                cuentaOrigen.getSaldoReservado()
        );
        assertEquals(
                EstadoReserva.COMPENSADA,
                reserva.getEstado()
        );

        verify(repositorioCuenta).guardar(cuentaOrigen);
        verify(repositorioReserva).guardar(reserva);
    }

    @Test
    void deberiaRechazarReservaCuandoCuentaOrigenNoExiste() {
        when(repositorioCuenta.buscarPorId("ACC-999"))
                .thenReturn(
                        Uni.createFrom().item(Optional.empty())
                );

        assertThrows(
                CuentaNoEncontradaException.class,
                () -> servicio.reservarFondos(
                        "TX-001",
                        "ACC-999",
                        "ACC-200",
                        new BigDecimal("100.00")
                ).await().indefinitely()
        );

        verify(repositorioCuenta, never()).guardar(any());
        verify(repositorioReserva, never()).guardar(any());
    }

    @Test
    void deberiaNoCrearReservaCuandoNoHayFondosSuficientes() {
        Cuenta cuentaOrigen = new Cuenta(
                "ACC-100",
                new BigDecimal("50.00"),
                "COP"
        );

        when(repositorioCuenta.buscarPorId("ACC-100"))
                .thenReturn(
                        Uni.createFrom().item(Optional.of(cuentaOrigen))
                );

        assertThrows(
                FondosInsuficientesException.class,
                () -> servicio.reservarFondos(
                        "TX-001",
                        "ACC-100",
                        "ACC-200",
                        new BigDecimal("100.00")
                ).await().indefinitely()
        );

        // La cuenta no debería cambiar si la reserva falla
        assertEquals(
                new BigDecimal("50.00"),
                cuentaOrigen.getSaldoDisponible()
        );
        assertEquals(
                new BigDecimal("0.00"),
                cuentaOrigen.getSaldoReservado()
        );

        verify(repositorioCuenta, never()).guardar(any());
        verify(repositorioReserva, never()).guardar(any());
    }

    @Test
    void deberiaRechazarConfirmacionCuandoTransaccionNoExiste() {
        when(repositorioReserva.buscarPorIdTransaccion("TX-999"))
                .thenReturn(
                        Uni.createFrom().item(Optional.empty())
                );

        assertThrows(
                ReservaNoEncontradaException.class,
                () -> servicio.confirmarTransaccion("TX-999")
                        .await()
                        .indefinitely()
        );

        verify(repositorioCuenta, never()).guardar(any());
        verify(repositorioReserva, never()).guardar(any());
    }

    @Test
    void deberiaRechazarCompensacionCuandoTransaccionNoExiste() {
        when(repositorioReserva.buscarPorIdTransaccion("TX-999"))
                .thenReturn(Uni.createFrom().item(Optional.empty()));

        assertThrows(
                ReservaNoEncontradaException.class,
                () -> servicio.compensarTransaccion("TX-999")
                        .await()
                        .indefinitely()
        );

        verify(repositorioCuenta, never()).guardar(any());
        verify(repositorioReserva, never()).guardar(any());
    }

    @Test
    void deberiaRechazarConfirmacionCuandoCuentaDestinoNoExiste() {
        Cuenta cuentaOrigen = new Cuenta(
                "ACC-100",
                new BigDecimal("1000.00"),
                "COP"
        );

        cuentaOrigen.reservarFondos(new BigDecimal("100.00"));

        Reserva reserva = new Reserva(
                "RES-001",
                "TX-001",
                "ACC-100",
                "ACC-200",
                new BigDecimal("100.00")
        );

        when(repositorioReserva.buscarPorIdTransaccion("TX-001"))
                .thenReturn(
                        Uni.createFrom().item(Optional.of(reserva))
                );

        when(repositorioCuenta.buscarPorId("ACC-100"))
                .thenReturn(
                        Uni.createFrom().item(Optional.of(cuentaOrigen))
                );

        when(repositorioCuenta.buscarPorId("ACC-200"))
                .thenReturn(
                        Uni.createFrom().item(Optional.empty())
                );

        assertThrows(
                CuentaNoEncontradaException.class,
                () -> servicio.confirmarTransaccion("TX-001")
                        .await()
                        .indefinitely()
        );

        verify(repositorioCuenta, never()).guardar(any());
        verify(repositorioReserva, never()).guardar(any());
    }
}
