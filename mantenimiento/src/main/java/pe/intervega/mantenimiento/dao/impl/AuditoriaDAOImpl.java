package pe.intervega.mantenimiento.dao.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import pe.intervega.mantenimiento.dao.AuditoriaDAO;

@Repository
public class AuditoriaDAOImpl implements AuditoriaDAO {
    private final JdbcTemplate jdbc;

    public AuditoriaDAOImpl(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void registrar(int usuario, String accion, String tabla, String ip) {
        jdbc.update("INSERT INTO auditoria (id_usuario, accion, tabla_afectada, ip_origen) VALUES (?, ?, ?, ?)",
                usuario, accion, tabla, ip);
    }
}
