package com.transferencias.orquestador.api.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record SolicitudTransaccion(

        @NotBlank
        String cuentaOrigen,

        @NotBlank
        String cuentaDestino,

        @NotNull
        @DecimalMin(value = "0.01")
        BigDecimal monto,

        @NotBlank
        @Pattern(regexp = "[A-Z]{3}")
        String moneda
) {
}
