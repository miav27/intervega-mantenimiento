package pe.intervega.mantenimiento.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.intervega.mantenimiento.dao.MantenimientoDAO;
import pe.intervega.mantenimiento.dao.VehiculoDAO;
import pe.intervega.mantenimiento.model.Usuario;
import pe.intervega.mantenimiento.model.DetalleMantenimiento;

@Service
public class MantenimientoService {
    private final MantenimientoDAO mantenimientos;
    private final VehiculoDAO vehiculos;
    private final AuditoriaService auditoria;
    private final AlertaService alertas;

    public MantenimientoService(MantenimientoDAO mantenimientos, VehiculoDAO vehiculos,
                                AuditoriaService auditoria, AlertaService alertas) {
        this.mantenimientos = mantenimientos;
        this.vehiculos = vehiculos;
        this.auditoria = auditoria;
        this.alertas = alertas;
    }

    @Transactional
    public void registrar(Usuario usuario, String placa, int tipo, LocalDate fecha,
                          int kilometraje, String descripcion, List<DetalleMantenimiento> detalles) {
        var vehiculo = vehiculos.buscarParaRegistro(placa).orElseThrow(
                () -> new IllegalArgumentException("Seleccione un vehículo disponible."));
        if (usuario.getIdTaller() == null || !usuario.getIdTaller().equals(vehiculo.getTaller().getId())) {
            throw new IllegalArgumentException("Seleccione un vehículo de su taller.");
        }
        if (kilometraje < 0 || kilometraje > vehiculo.getKilometrajeActual()) {
            throw new IllegalArgumentException("Revise la lectura de ingreso. Si supera la actual, registre primero el kilometraje.");
        }
        if (fecha.isAfter(LocalDate.now()) || descripcion.isBlank() || descripcion.length() > 255) {
            throw new IllegalArgumentException("Revise la fecha y la descripción del servicio.");
        }
        if (detalles.isEmpty()) {
            throw new IllegalArgumentException("Incluya al menos un servicio o repuesto.");
        }
        BigDecimal costo = detalles.stream().map(DetalleMantenimiento::subtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (costo.compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new IllegalArgumentException("El costo total supera el máximo permitido.");
        }
        if (mantenimientos.tipos().stream().noneMatch(t -> t.id() == tipo)) {
            throw new IllegalArgumentException("Seleccione un tipo de mantenimiento válido.");
        }
        mantenimientos.registrar(vehiculo.getId(), usuario.getIdTaller(), usuario.getId(), tipo,
                fecha, kilometraje, descripcion.trim(), costo, detalles);
        auditoria.registrar(usuario.getId(), "REGISTRAR_MANTENIMIENTO", "mantenimiento");
        alertas.actualizarTrasServicio(vehiculo.getId(), tipo, vehiculo.getKilometrajeActual());
    }
}
