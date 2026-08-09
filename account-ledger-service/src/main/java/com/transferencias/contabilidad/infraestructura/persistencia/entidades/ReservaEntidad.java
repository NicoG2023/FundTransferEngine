package com.transferencias.contabilidad.infraestructura.persistencia.entidades;

import java.math.BigDecimal;
import com.transferencias.contabilidad.dominio.modelo.enums.EstadoReserva;
import com.transferencias.contabilidad.dominio.modelo.Reserva;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name ="reserva")
public class ReservaEntidad {

    @Id
    private String id;

    @Column(name = "id_transaccion",nullable = false,unique = true)
    private String idTransaccion;

    @Column(name = "cuenta_origen",nullable = false)
    private String cuentaOrigen;

    @Column(name ="cuenta_destino",nullable = false)
    private String cuentaDestino;

    @Column(nullable = false)
    private BigDecimal monto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoReserva estado;

    public ReservaEntidad() {
    }

    public static ReservaEntidad desdeDominio(Reserva reserva) {
        ReservaEntidad entidad = new ReservaEntidad();

        entidad.id = reserva.getId();
        entidad.idTransaccion = reserva.getIdTransaccion();
        entidad.cuentaOrigen = reserva.getCuentaOrigen();
        entidad.cuentaDestino = reserva.getCuentaDestino();
        entidad.monto = reserva.getMonto();
        entidad.estado = reserva.getEstado();
        return entidad;
    }

    public Reserva aDominio() {
        return new Reserva(id,idTransaccion,cuentaOrigen,cuentaDestino,monto,estado);
    }

    public void actualizarDesdeDominio(Reserva reserva) {
        estado= reserva.getEstado();
    }
}
