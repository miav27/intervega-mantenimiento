package pe.intervega.mantenimiento.controller;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.intervega.mantenimiento.model.Usuario;
import pe.intervega.mantenimiento.service.KilometrajeService;
import pe.intervega.mantenimiento.service.VehiculoService;
import pe.intervega.mantenimiento.service.AlertaService;

// Controlador del RF02: muestra y registra el kilometraje (solo recibe y delega al servicio)
@Controller
public class KilometrajeController {

    private final KilometrajeService kilometrajeService;
    private final VehiculoService vehiculoService;
    private final AlertaService alertaService;

    public KilometrajeController(KilometrajeService kilometrajeService, VehiculoService vehiculoService,
                                 AlertaService alertaService) {
        this.kilometrajeService = kilometrajeService;
        this.vehiculoService = vehiculoService;
        this.alertaService = alertaService;
    }

    // Muestra la pantalla con los registros recientes del taller del usuario
    @GetMapping("/kilometraje")
    public String mostrar(@ModelAttribute(value = "usuario", binding = false) Usuario usuario, Model model) {
        // idTaller null (Administrador General) = ve todos los talleres
        model.addAttribute("vehiculos", vehiculoService.listarPorTaller(usuario.getIdTaller()));
        model.addAttribute("registros", kilometrajeService.listarRecientes(usuario.getIdTaller()));
        // Alertas pendientes del taller del usuario (null = todos los talleres)
        model.addAttribute("alertas", alertaService.listarPendientes(usuario.getIdTaller()));
        model.addAttribute("proximos", alertaService.listarProximos(usuario.getIdTaller()));
        return "kilometraje";
    }

    // Recibe el formulario y registra el kilometraje
    @PostMapping("/kilometraje")
    public String registrar(@RequestParam String placa, 
                            @RequestParam int kilometraje,
                            @RequestParam(required = false) String observacion,
                            @ModelAttribute(value = "usuario", binding = false) Usuario usuario,
                            RedirectAttributes mensajes) {
        try {
            kilometrajeService.registrar(placa, kilometraje, observacion,
                                         usuario.getId(), usuario.getIdTaller());
            mensajes.addFlashAttribute("exito", "Kilometraje registrado correctamente: " + placa.trim() + " · " + kilometraje + " km.");
        } catch (IllegalArgumentException | AccessDeniedException e) {
            // Mensajes claros del servicio: placa inexistente, km menor al actual, otro taller...
            mensajes.addFlashAttribute("error", e.getMessage());
        }
        // Redirige para que recargar la página no repita el registro
        return "redirect:/kilometraje";
    }
}