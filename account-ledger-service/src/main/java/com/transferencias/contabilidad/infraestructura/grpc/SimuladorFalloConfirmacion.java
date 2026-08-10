package com.transferencias.contabilidad.infraestructura.grpc;

import java.util.Random;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class SimuladorFalloConfirmacion {

    private final Random random = new Random();

    @ConfigProperty(
            name = "contabilidad.fallo-confirmacion",
            defaultValue = "0.25"
    )
    double probabilidad;

    public boolean debeFallar() {
        double valorAleatorio = random.nextDouble();

        return valorAleatorio < probabilidad;
    }
}
