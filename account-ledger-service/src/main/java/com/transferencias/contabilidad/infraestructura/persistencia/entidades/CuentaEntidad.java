package com.transferencias.contabilidad.infraestructura.persistencia.entidades;

import java.math.BigDecimal;
import com.transferencias.contabilidad.dominio.modelo.Cuenta;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name ="cuenta")
public class CuentaEntidad {

    @Id
    private String id;

    @Column(name= "saldo_disponible", nullable = false)
    private BigDecimal saldoDisponible;

    @Column(name ="saldo_reservado",nullable = false)
    private BigDecimal saldoReservado;

    @Column(name ="saldo_total", nullable = false)
    private BigDecimal saldoTotal;

    @Column(nullable =false)
    private String moneda;

    public CuentaEntidad(){
    }

    public static CuentaEntidad desdeDominio(Cuenta cuenta) {
        CuentaEntidad entidad = new CuentaEntidad();
        entidad.id = cuenta.getId();
        entidad.saldoDisponible = cuenta.getSaldoDisponible();
        entidad.saldoReservado = cuenta.getSaldoReservado();
        entidad.saldoTotal = cuenta.getSaldoTotal();
        entidad.moneda = cuenta.getMoneda();

        return entidad;
    }

    public Cuenta aDominio() {
        return new Cuenta(id,saldoDisponible,saldoReservado,saldoTotal, moneda);
    }

    public void actualizarDesdeDominio(Cuenta cuenta) {
        saldoDisponible = cuenta.getSaldoDisponible();
        saldoReservado = cuenta.getSaldoReservado();
        saldoTotal= cuenta.getSaldoTotal();
        moneda = cuenta.getMoneda();
    }
}
