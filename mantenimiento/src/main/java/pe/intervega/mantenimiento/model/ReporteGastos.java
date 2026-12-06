package pe.intervega.mantenimiento.model;

import java.math.BigDecimal;
import java.util.List;

public record ReporteGastos(List<Fila> porVehiculo, List<Fila> porTaller) {
    public record Fila(String nombre, long servicios, BigDecimal gasto) {}

    public BigDecimal total() {
        return porTaller.stream().map(Fila::gasto).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
