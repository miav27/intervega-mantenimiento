package pe.intervega.mantenimiento.dao;

import java.util.List;
import pe.intervega.mantenimiento.model.ReporteGastos.Fila;

public interface ReporteDAO {
    List<Fila> porVehiculo();
    List<Fila> porTaller();
}
