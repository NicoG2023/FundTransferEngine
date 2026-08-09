package com.transferencias.contabilidad.aplicacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import com.transferencias.contabilidad.dominio.modelo.Cuenta;
import com.transferencias.contabilidad.dominio.modelo.enums.EstadoReserva;
import com.transferencias.contabilidad.dominio.modelo.Reserva;
import com.transferencias.contabilidad.dominio.repositorios.RepositorioCuenta;
import com.transferencias.contabilidad.dominio.repositorios.RepositorioReserva;

class ServicioContabilidadTest {
    @Mock
    RepositorioCuenta repositorioCuenta;

    @Mock
    RepositorioReserva repositorioReserva;

    ServicioContabilidad servicio;

    @BeforeEach
    void preparar() {
        MockitoAnnotations.openMocks(this);

        servicio = new ServicioContabilidad(repositorioCuenta, repositorioReserva);
    }

    @Test
    void deberiaReservarFondosYCrearReserva() {
        Cuenta cuentaOrigen = new Cuenta("ACC-100", new BigDecimal("1000.00"), "COP");

        when(repositorioCuenta.buscarPorId("ACC-100")).thenReturn(Optional.of(cuentaOrigen));

        servicio.reservarFondos("TX-001","ACC-100","ACC-200",new BigDecimal("100.00"));

        assertEquals(new BigDecimal("900.00"), cuentaOrigen.getSaldoDisponible());
        assertEquals(new BigDecimal("100.00"), cuentaOrigen.getSaldoReservado());
        verify(repositorioCuenta).guardar(cuentaOrigen);

        ArgumentCaptor<Reserva> captor =ArgumentCaptor.forClass(Reserva.class);
        verify(repositorioReserva).guardar(captor.capture());
        Reserva reserva = captor.getValue();

        assertEquals("TX-001", reserva.getIdTransaccion());
        assertEquals("ACC-100", reserva.getCuentaOrigen());
        assertEquals("ACC-200", reserva.getCuentaDestino());
        assertEquals(new BigDecimal("100.00"), reserva.getMonto());
        assertEquals(EstadoReserva.RESERVADA, reserva.getEstado());
    }

    @Test
    void deberiaConfirmarTransaccionYTransferirFondos() {
        Cuenta origen = new Cuenta("ACC-100",new BigDecimal("1000.00"),"COP");
        Cuenta destino = new Cuenta("ACC-200",new BigDecimal("500.00"),"COP");

        origen.reservarFondos(new BigDecimal("100.00"));

        Reserva reserva = new Reserva("RES-001", "TX-001", "ACC-100", "ACC-200", new BigDecimal("100.00"));

        when(repositorioReserva.buscarPorIdTransaccion("TX-001")).thenReturn(Optional.of(reserva));

        when(repositorioCuenta.buscarPorId("ACC-100")).thenReturn(Optional.of(origen));
        when(repositorioCuenta.buscarPorId("ACC-200")).thenReturn(Optional.of(destino));

        servicio.confirmarTransaccion("TX-001");

        assertEquals(new BigDecimal("900.00"), origen.getSaldoTotal());
        assertEquals(new BigDecimal("0.00"), origen.getSaldoReservado());

        assertEquals(new BigDecimal("600.00"), destino.getSaldoTotal());
        assertEquals(new BigDecimal("600.00"), destino.getSaldoDisponible());

        assertEquals(EstadoReserva.CONFIRMADA, reserva.getEstado());

        verify(repositorioCuenta).guardar(origen);
        verify(repositorioCuenta).guardar(destino);
        verify(repositorioReserva).guardar(reserva);
    }

    @Test
    void deberiaCompensarTransaccionYLiberarFondos() {
        Cuenta origen = new Cuenta("ACC-100",new BigDecimal("1000.00"),"COP");
        origen.reservarFondos(new BigDecimal("100.00"));

        Reserva reserva = new Reserva("RES-001","TX-001","ACC-100","ACC-200",new BigDecimal("100.00"));

        when(repositorioReserva.buscarPorIdTransaccion("TX-001")).thenReturn(Optional.of(reserva));
        when(repositorioCuenta.buscarPorId("ACC-100")).thenReturn(Optional.of(origen));

        servicio.compensarTransaccion("TX-001");

        assertEquals(new BigDecimal("1000.00"),origen.getSaldoDisponible());
        assertEquals(new BigDecimal("0.00"),origen.getSaldoReservado());
        assertEquals(EstadoReserva.COMPENSADA,reserva.getEstado());

        verify(repositorioCuenta).guardar(origen);
        verify(repositorioReserva).guardar(reserva);
    }
}
