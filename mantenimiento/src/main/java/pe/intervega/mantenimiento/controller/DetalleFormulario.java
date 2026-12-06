package pe.intervega.mantenimiento.controller;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.util.MultiValueMap;
import pe.intervega.mantenimiento.model.DetalleMantenimiento;

final class DetalleFormulario {
    private DetalleFormulario() {}

    static List<DetalleMantenimiento> leer(MultiValueMap<String, String> campos) {
        var conceptos = campos.getOrDefault("concepto", List.of());
        var cantidades = campos.getOrDefault("cantidad", List.of());
        var precios = campos.getOrDefault("costoUnitario", List.of());
        try {
            // Admite también formularios de la versión anterior que ya estaban abiertos.
            if (conceptos.isEmpty() && cantidades.isEmpty() && precios.isEmpty() && campos.containsKey("costo")) {
                return List.of(new DetalleMantenimiento("Servicio", BigDecimal.ONE,
                        new BigDecimal(campos.getFirst("costo"))));
            }
            if (conceptos.size() != cantidades.size() || conceptos.size() != precios.size()) {
                throw new IllegalArgumentException("Complete el concepto, la cantidad y el precio de cada ítem.");
            }
            var detalles = new ArrayList<DetalleMantenimiento>();
            for (int i = 0; i < conceptos.size(); i++) {
                detalles.add(new DetalleMantenimiento(conceptos.get(i),
                        new BigDecimal(cantidades.get(i)), new BigDecimal(precios.get(i))));
            }
            return detalles;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Revise las cantidades y los precios ingresados.");
        }
    }
}
