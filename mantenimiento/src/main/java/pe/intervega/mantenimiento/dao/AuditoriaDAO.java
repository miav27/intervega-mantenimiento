package pe.intervega.mantenimiento.dao;

public interface AuditoriaDAO {
    void registrar(int usuario, String accion, String tabla, String ip);
}
