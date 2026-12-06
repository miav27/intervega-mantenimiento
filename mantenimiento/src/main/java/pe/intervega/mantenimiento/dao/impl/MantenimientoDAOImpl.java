package pe.intervega.mantenimiento.dao.impl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import pe.intervega.mantenimiento.dao.MantenimientoDAO;
import pe.intervega.mantenimiento.model.DetalleMantenimiento;

@Repository
public class MantenimientoDAOImpl implements MantenimientoDAO {
    private final JdbcTemplate jdbc;

    public MantenimientoDAOImpl(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Tipo> tipos() {
        return jdbc.query("SELECT id_tipo, nombre FROM tipo_mantenimiento ORDER BY nombre",
                (rs, n) -> new Tipo(rs.getInt(1), rs.getString(2)));
    }

    @Override
    public List<Servicio> historial(Integer taller, String placa) {
        return jdbc.query("""
                SELECT m.id_mantenimiento, m.fecha, t.nombre AS taller, v.placa, tm.nombre AS tipo,
                       m.kilometraje_ingreso, m.descripcion, m.costo_total, u.nombres,
                       d.concepto, d.cantidad, d.costo_unitario
                FROM mantenimiento m
                JOIN taller t ON t.id_taller = m.id_taller
                JOIN vehiculo v ON v.id_vehiculo = m.id_vehiculo
                JOIN tipo_mantenimiento tm ON tm.id_tipo = m.id_tipo
                JOIN usuario u ON u.id_usuario = m.id_usuario
                LEFT JOIN detalle_mantenimiento d ON d.id_mantenimiento = m.id_mantenimiento
                WHERE (? IS NULL OR m.id_taller = ?) AND (? IS NULL OR v.placa = ?)
                ORDER BY m.fecha DESC, m.id_mantenimiento DESC, d.id_detalle
                """, rs -> {
            var servicios = new LinkedHashMap<Integer, Servicio>();
            while (rs.next()) {
                int id = rs.getInt("id_mantenimiento");
                var servicio = servicios.get(id);
                if (servicio == null) {
                    servicio = new Servicio(rs.getDate("fecha").toLocalDate(), rs.getString("taller"),
                            rs.getString("placa"), rs.getString("tipo"), rs.getInt("kilometraje_ingreso"),
                            rs.getString("descripcion"), rs.getBigDecimal("costo_total"), rs.getString("nombres"),
                            new ArrayList<>());
                    servicios.put(id, servicio);
                }
                if (rs.getString("concepto") != null) {
                    servicio.detalles().add(new DetalleMantenimiento(rs.getString("concepto"),
                            rs.getBigDecimal("cantidad"), rs.getBigDecimal("costo_unitario")));
                }
            }
            return List.copyOf(servicios.values());
        }, taller, taller, placa, placa);
    }

    @Override
    public List<Resumen> resumen(Integer taller) {
        return jdbc.query("""
                SELECT t.nombre, COALESCE(f.vehiculos, 0), COALESCE(f.activos, 0),
                       COALESCE(f.en_taller, 0), COALESCE(f.bajas, 0),
                      (SELECT COUNT(*) FROM alerta_mantenimiento a JOIN vehiculo v
                         ON v.id_vehiculo = a.id_vehiculo WHERE v.id_taller = t.id_taller
                         AND a.estado = 'PENDIENTE'),
                       COALESCE(s.servicios, 0), COALESCE(s.gasto, 0)
                FROM taller t
                LEFT JOIN (SELECT id_taller, COUNT(*) AS vehiculos, SUM(estado = 'ACTIVO') AS activos,
                                  SUM(estado = 'EN_TALLER') AS en_taller, SUM(estado = 'BAJA') AS bajas
                           FROM vehiculo GROUP BY id_taller) f ON f.id_taller = t.id_taller
                LEFT JOIN (SELECT id_taller, COUNT(*) AS servicios, SUM(costo_total) AS gasto
                           FROM mantenimiento GROUP BY id_taller) s ON s.id_taller = t.id_taller
                WHERE (? IS NULL OR t.id_taller = ?)
                ORDER BY t.nombre
                """, (rs, n) -> new Resumen(rs.getString(1), rs.getInt(2), rs.getInt(3),
                rs.getInt(4), rs.getInt(5), rs.getInt(6), rs.getInt(7), rs.getBigDecimal(8)), taller, taller);
    }

    @Override
    public void registrar(int vehiculo, int taller, int usuario, int tipo, LocalDate fecha,
                          int kilometraje, String descripcion, BigDecimal costo, List<DetalleMantenimiento> detalles) {
        var clave = new GeneratedKeyHolder();
        jdbc.update(conexion -> {
            var sql = conexion.prepareStatement("""
                    INSERT INTO mantenimiento (id_vehiculo, id_taller, id_usuario, id_tipo,
                        fecha, kilometraje_ingreso, descripcion, costo_total)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                    """, java.sql.Statement.RETURN_GENERATED_KEYS);
            sql.setInt(1, vehiculo);
            sql.setInt(2, taller);
            sql.setInt(3, usuario);
            sql.setInt(4, tipo);
            sql.setObject(5, fecha);
            sql.setInt(6, kilometraje);
            sql.setString(7, descripcion);
            sql.setBigDecimal(8, costo);
            return sql;
        }, clave);
        long idMantenimiento = clave.getKey().longValue();
        jdbc.batchUpdate("""
                INSERT INTO detalle_mantenimiento (id_mantenimiento, concepto, cantidad, costo_unitario)
                VALUES (?, ?, ?, ?)
                """, detalles, 100, (sql, detalle) -> {
            sql.setLong(1, idMantenimiento);
            sql.setString(2, detalle.concepto());
            sql.setBigDecimal(3, detalle.cantidad());
            sql.setBigDecimal(4, detalle.costoUnitario());
        });
        jdbc.update("""
                UPDATE alerta_mantenimiento SET estado = 'ATENDIDA', id_mantenimiento = ?
                WHERE id_vehiculo = ? AND id_tipo = ? AND estado = 'PENDIENTE' AND km_programado <= ?
                """, idMantenimiento, vehiculo, tipo, kilometraje);
    }
}
