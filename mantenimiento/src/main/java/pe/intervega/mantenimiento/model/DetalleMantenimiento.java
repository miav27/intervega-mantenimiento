package pe.intervega.mantenimiento.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record DetalleMantenimiento(String concepto, BigDecimal cantidad, BigDecimal costoUnitario) {
    public DetalleMantenimiento {
        if (concepto == null || concepto.isBlank() || concepto.strip().length() > 100) {
            throw new IllegalArgumentException("Ingrese un concepto de hasta 100 caracteres por ítem.");
        }
        concepto = concepto.strip();
        if (cantidad == null || cantidad.signum() <= 0 || cantidad.scale() > 2
                || cantidad.compareTo(new BigDecimal("999999.99")) > 0) {
            throw new IllegalArgumentException("La cantidad debe ser positiva y tener hasta dos decimales.");
        }
        if (costoUnitario == null || costoUnitario.signum() < 0 || costoUnitario.scale() > 2
                || costoUnitario.compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new IllegalArgumentException("Revise el costo unitario del ítem.");
        }
    }

    public BigDecimal subtotal() {
        return cantidad.multiply(costoUnitario).setScale(2, RoundingMode.HALF_UP);
    }
}
