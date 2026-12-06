package pe.intervega.mantenimiento.controller;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import pe.intervega.mantenimiento.model.Usuario;
import pe.intervega.mantenimiento.service.UsuarioService;

@ControllerAdvice(assignableTypes = {InicioController.class, VehiculoController.class,
        KilometrajeController.class, MantenimientoController.class, ReporteController.class})
public class PanelUsuario {
    private final UsuarioService usuarios;

    public PanelUsuario(UsuarioService usuarios) {
        this.usuarios = usuarios;
    }

    @ModelAttribute(value = "usuario", binding = false)
    public Usuario usuario(Authentication auth) {
        Usuario usuario = usuarios.obtenerPorUsername(auth.getName());
        boolean administrador = "ADMIN_GENERAL".equals(usuario.getRol()) && usuario.getIdTaller() == null;
        boolean jefe = "JEFE_TALLER".equals(usuario.getRol()) && usuario.getIdTaller() != null;
        if (!usuario.isEstado() || !(administrador || jefe)) {
            throw new AccessDeniedException("La cuenta necesita un rol y un ámbito de taller válidos.");
        }
        return usuario;
    }
}
