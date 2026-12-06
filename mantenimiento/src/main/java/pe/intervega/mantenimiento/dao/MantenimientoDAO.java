package pe.intervega.mantenimiento.dao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import pe.intervega.mantenimiento.model.DetalleMantenimiento;

public interface MantenimientoDAO {
    record Tipo(int id, String nombre) {}

    record Servicio(LocalDate fecha, String taller, String placa, String tipo, int kilometraje,
                    String descripcion, BigDecimal costo, String responsable, List<DetalleMantenimiento> detalles) {}
    record Resumen(String taller, int vehiculos, int activos, int enTaller, int bajas,
                   int pendientes, int servicios, BigDecimal costo) {}

    List<Tipo> tipos();

    List<Servicio> historial(Integer taller, String placa);
    List<Resumen> resumen(Integer taller);
    void registrar(int vehiculo, int taller, int usuario, int tipo, LocalDate fecha,
                   int kilometraje, String descripcion, BigDecimal costo, List<DetalleMantenimiento> detalles);
}
