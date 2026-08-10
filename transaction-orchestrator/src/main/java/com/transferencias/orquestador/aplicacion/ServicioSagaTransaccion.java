package com.transferencias.orquestador.aplicacion;

import java.math.BigDecimal;
import java.util.UUID;

import com.transferencias.contratos.libromayor.v1.Status;
import com.transferencias.orquestador.aplicacion.eventos.PublicadorEventosTransaccion;
import com.transferencias.orquestador.dominio.excepciones.ContabilidadNoDisponibleException;
import com.transferencias.orquestador.dominio.excepciones.ReservaFondosRechazadaException;
import com.transferencias.orquestador.dominio.modelo.Transaccion;
import com.transferencias.orquestador.dominio.repositorios.RepositorioTransaccion;
import com.transferencias.orquestador.infraestructura.grpc.ClienteContabilidadGrpc;

import io.grpc.StatusRuntimeException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class ServicioSagaTransaccion {

    private final RepositorioTransaccion repositorio;
    private final ClienteContabilidadGrpc clienteContabilidad;
    private final PublicadorEventosTransaccion publicadorEventos;

    @Inject
    public ServicioSagaTransaccion(
            RepositorioTransaccion repositorio,
            ClienteContabilidadGrpc clienteContabilidad,
            PublicadorEventosTransaccion publicadorEventos
    ) {
        this.repositorio = repositorio;
        this.clienteContabilidad = clienteContabilidad;
        this.publicadorEventos = publicadorEventos;
    }

    public Transaccion ejecutar(
            String cuentaOrigen,
            String cuentaDestino,
            BigDecimal monto,
            String moneda
    ) {
        String traceId = UUID.randomUUID().toString();

        return ejecutar(
                cuentaOrigen,
                cuentaDestino,
                monto,
                moneda,
                traceId
        );
    }

    public Transaccion ejecutar(
            String cuentaOrigen,
            String cuentaDestino,
            BigDecimal monto,
            String moneda,
            String traceId
    ) {
        String idTransaccion = UUID.randomUUID().toString();

        Transaccion transaccion = new Transaccion(
                idTransaccion,
                cuentaOrigen,
                cuentaDestino,
                monto,
                moneda
        );

        // Primero se registra como pendiente
        repositorio.guardar(transaccion);

        publicadorEventos.publicar(
                idTransaccion,
                transaccion.getEstado()
        );


        var respuestaReserva = clienteContabilidad.reservarFondos(
                idTransaccion,
                cuentaOrigen,
                cuentaDestino,
                monto,
                moneda,
                traceId
        );

        if (respuestaReserva.getEstado() != Status.STATUS_RESERVED) {
            String estadoReserva = respuestaReserva.getEstado().name();

            transaccion.rechazar();
            repositorio.guardar(transaccion);

            publicadorEventos.publicar(
                    idTransaccion,
                    transaccion.getEstado()
            );

            throw new ReservaFondosRechazadaException(
                    idTransaccion,
                    estadoReserva
            );
        }


        transaccion.marcarReservada();
        repositorio.guardar(transaccion);

        publicadorEventos.publicar(
                idTransaccion,
                transaccion.getEstado()
        );

        try {
            var respuestaConfirmacion =
                    clienteContabilidad.confirmarTransaccion(idTransaccion, traceId);

            if (respuestaConfirmacion.getEstado() != Status.STATUS_CONFIRMED) {
                compensar(transaccion, traceId);
                return transaccion;
            }

            transaccion.completar();
            repositorio.guardar(transaccion);

            publicadorEventos.publicar(
                    idTransaccion,
                    transaccion.getEstado()
            );

        } catch (StatusRuntimeException | ContabilidadNoDisponibleException error) {
            // Si la confirmacion falla, intentamos dejar la operacion compensada
            compensar(transaccion, traceId);
        }

        return transaccion;
    }


    private void compensar(Transaccion transaccion, String traceId) {
        String idTransaccion = transaccion.getId();

        var respuestaCompensacion =
                clienteContabilidad.compensarTransaccion(idTransaccion, traceId);

        if (respuestaCompensacion.getEstado() != Status.STATUS_COMPENSATED) {
            String mensaje = "No fue posible compensar la transaccion "
                    + idTransaccion;

            throw new IllegalStateException(mensaje);
        }

        transaccion.cancelarCompensada();
        repositorio.guardar(transaccion);

        publicadorEventos.publicar(
                idTransaccion,
                transaccion.getEstado()
        );
    }
}
