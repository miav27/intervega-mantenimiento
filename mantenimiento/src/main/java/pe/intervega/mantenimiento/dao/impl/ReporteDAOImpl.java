package pe.intervega.mantenimiento.dao.impl;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import pe.intervega.mantenimiento.dao.ReporteDAO;
import pe.intervega.mantenimiento.model.ReporteGastos.Fila;

@Repository
public class ReporteDAOImpl implements ReporteDAO {
    private static final RowMapper<Fila> FILA = (rs, n) ->
            new Fila(rs.getString("nombre"), rs.getLong("servicios"), rs.getBigDecimal("gasto"));

    private final JdbcTemplate jdbc;

    public ReporteDAOImpl(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Fila> porVehiculo() {
        return jdbc.query("""
                SELECT v.placa AS nombre, COUNT(m.id_mantenimiento) AS servicios,
                       COALESCE(SUM(m.costo_total), 0) AS gasto
                FROM vehiculo v LEFT JOIN mantenimiento m ON m.id_vehiculo = v.id_vehiculo
                GROUP BY v.id_vehiculo, v.placa ORDER BY gasto DESC, v.placa
                """, FILA);
    }

    @Override
    public List<Fila> porTaller() {
        return jdbc.query("""
                SELECT t.nombre, COUNT(m.id_mantenimiento) AS servicios,
                       COALESCE(SUM(m.costo_total), 0) AS gasto
                FROM taller t LEFT JOIN mantenimiento m ON m.id_taller = t.id_taller
                GROUP BY t.id_taller, t.nombre ORDER BY gasto DESC, t.nombre
                """, FILA);
    }
}
