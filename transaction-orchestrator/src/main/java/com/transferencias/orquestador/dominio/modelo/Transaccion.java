package com.transferencias.orquestador.dominio.modelo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.transferencias.orquestador.dominio.modelo.enums.EstadoTransaccion;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "transaccion")
public class Transaccion {

    @Id
    private String id;

    @Column(name = "cuenta_origen", nullable = false)
    private String cuentaOrigen;

    @Column(name = "cuenta_destino", nullable = false)
    private String cuentaDestino;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal monto;

    @Column(nullable = false, length = 3)
    private String moneda;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoTransaccion estado;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_actualizacion", nullable = false)
    private LocalDateTime fechaActualizacion;

    // Hibernate necesita un constructor vacío
    public Transaccion() {
    }

    public Transaccion(
            String id,
            String cuentaOrigen,
            String cuentaDestino,
            BigDecimal monto,
            String moneda
    ) {
        this.id = id;
        this.cuentaOrigen = cuentaOrigen;
        this.cuentaDestino = cuentaDestino;
        this.monto = monto;
        this.moneda = moneda;
        this.estado = EstadoTransaccion.PENDING;
        this.fechaCreacion = LocalDateTime.now();
        this.fechaActualizacion = LocalDateTime.now();
    }

    public void marcarReservada() {
        if (estado != EstadoTransaccion.PENDING) {
            throw new IllegalStateException(
                    "Solo una transaccion pendiente puede ser reservada"
            );
        }

        estado = EstadoTransaccion.RESERVED;
        actualizarFecha();
    }

    public void rechazar() {
        if (estado != EstadoTransaccion.PENDING) {
            throw new IllegalStateException(
                    "Solo una transaccion pendiente puede ser rechazada"
            );
        }

        estado = EstadoTransaccion.REJECTED;
        actualizarFecha();
    }

    public void completar() {
        if (estado != EstadoTransaccion.RESERVED) {
            throw new IllegalStateException("Solo una transaccion reservada puede completarse");
        }

        estado = EstadoTransaccion.COMPLETED;
        actualizarFecha();
    }

    public void cancelarCompensada() {
        if (estado != EstadoTransaccion.RESERVED) {
            throw new IllegalStateException("Solo una transaccion reservada puede compensarse");
        }

        estado = EstadoTransaccion.CANCELLED_COMPENSATED;
        actualizarFecha();
    }

    private void actualizarFecha() {
        fechaActualizacion = LocalDateTime.now();
    }

    public String getId() {
        return id;
    }

    public String getCuentaOrigen() {
        return cuentaOrigen;
    }

    public String getCuentaDestino() {
        return cuentaDestino;
    }

    public BigDecimal getMonto() {
        return monto;
    }

    public String getMoneda() {
        return moneda;
    }

    public EstadoTransaccion getEstado() {
        return estado;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public LocalDateTime getFechaActualizacion() {
        return fechaActualizacion;
    }
}
