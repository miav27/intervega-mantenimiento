package pe.intervega.mantenimiento.service;

import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.InteractiveAuthenticationSuccessEvent;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import pe.intervega.mantenimiento.dao.AuditoriaDAO;
import pe.intervega.mantenimiento.dao.UsuarioDAO;

@Service
public class AuditoriaService {
    private final AuditoriaDAO auditoria;
    private final UsuarioDAO usuarios;

    public AuditoriaService(AuditoriaDAO auditoria, UsuarioDAO usuarios) {
        this.auditoria = auditoria;
        this.usuarios = usuarios;
    }

    public void registrar(int usuario, String accion, String tabla) {
        var atributos = RequestContextHolder.getRequestAttributes();
        String ip = atributos instanceof ServletRequestAttributes web ? web.getRequest().getRemoteAddr() : null;
        auditoria.registrar(usuario, accion, tabla, ip);
    }

    @EventListener
    public void alIniciarSesion(InteractiveAuthenticationSuccessEvent evento) {
        usuarios.buscarPorUsername(evento.getAuthentication().getName())
                .ifPresent(usuario -> registrar(usuario.getId(), "INICIO_SESION", "usuario"));
    }
}
