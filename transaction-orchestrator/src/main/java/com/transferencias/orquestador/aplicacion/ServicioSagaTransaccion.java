package com.transferencias.orquestador.aplicacion;

import java.math.BigDecimal;
import java.util.UUID;

import com.transferencias.contratos.libromayor.v1.Status;
import com.transferencias.orquestador.dominio.excepciones.ReservaFondosRechazadaException;
import com.transferencias.orquestador.dominio.excepciones.ContabilidadNoDisponibleException;
import com.transferencias.orquestador.dominio.modelo.Transaccion;
import com.transferencias.orquestador.dominio.repositorios.RepositorioTransaccion;
import com.transferencias.orquestador.infraestructura.grpc.ClienteContabilidadGrpc;
import com.transferencias.orquestador.aplicacion.eventos.PublicadorEventosTransaccion;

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
            PublicadorEventosTransaccion publicadorEventos) {

        this.repositorio = repositorio;
        this.clienteContabilidad = clienteContabilidad;
        this.publicadorEventos = publicadorEventos;
    }

    public Transaccion ejecutar(
            String cuentaOrigen,
            String cuentaDestino,
            BigDecimal monto,
            String moneda) {

        String idTransaccion = UUID.randomUUID().toString();

        Transaccion transaccion = new Transaccion(
                idTransaccion,
                cuentaOrigen,
                cuentaDestino,
                monto,
                moneda
        );

        //primero queda registrada (la transaccion) como pendiente
        repositorio.guardar(transaccion);

        publicadorEventos.publicar(
                transaccion.getId(),
                transaccion.getEstado()
        );

        var reserva = clienteContabilidad.reservarFondos(
                idTransaccion,
                cuentaOrigen,
                cuentaDestino,
                monto,
                moneda
        );

        if (reserva.getEstado() != Status.STATUS_RESERVED) {
            String estadoReserva = reserva.getEstado().name();
            throw new ReservaFondosRechazadaException(estadoReserva);
        }

        transaccion.marcarReservada();
        repositorio.guardar(transaccion);

        publicadorEventos.publicar(
                transaccion.getId(),
                transaccion.getEstado()
        );


        try {
            var confirmacion =
                    clienteContabilidad.confirmarTransaccion(idTransaccion);

            if (confirmacion.getEstado() != Status.STATUS_CONFIRMED) {
                compensar(transaccion);
                return transaccion;
            }

            transaccion.completar();
            repositorio.guardar(transaccion);

            publicadorEventos.publicar(
                    transaccion.getId(),
                    transaccion.getEstado()
            );

        } catch (StatusRuntimeException | ContabilidadNoDisponibleException error) {
            //si falla la confirmacion por gRPC, se trata de deshacer
            compensar(transaccion);
        }

        return transaccion;
    }


    private void compensar(Transaccion transaccion) {

        String idTransaccion = transaccion.getId();

        var compensacion =
                clienteContabilidad.compensarTransaccion(idTransaccion);

        if (compensacion.getEstado() != Status.STATUS_COMPENSATED) {
            throw new IllegalStateException(
                    "No fue posible compensar la transaccion " + idTransaccion
            );
        }

        transaccion.cancelarCompensada();
        repositorio.guardar(transaccion);

        publicadorEventos.publicar(
                transaccion.getId(),
                transaccion.getEstado()
        );
    }
}
