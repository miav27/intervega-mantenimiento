package pe.intervega.mantenimiento.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.util.MultiValueMap;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.intervega.mantenimiento.dao.MantenimientoDAO;
import pe.intervega.mantenimiento.model.Usuario;
import pe.intervega.mantenimiento.service.MantenimientoService;
import pe.intervega.mantenimiento.service.VehiculoService;

@Controller
public class MantenimientoController {
    private final MantenimientoDAO consultas;
    private final MantenimientoService servicio;
    private final VehiculoService vehiculos;

    public MantenimientoController(MantenimientoDAO consultas, MantenimientoService servicio,
                                  VehiculoService vehiculos) {
        this.consultas = consultas;
        this.servicio = servicio;
        this.vehiculos = vehiculos;
    }

    @GetMapping("/mantenimientos")
    public String formulario(@ModelAttribute(value = "usuario", binding = false) Usuario usuario, Model model) {
        if (usuario.getIdTaller() == null) {
            throw new AccessDeniedException("El registro corresponde al jefe de taller.");
        }
        model.addAttribute("vehiculos", vehiculos.listarPorTaller(usuario.getIdTaller()));
        model.addAttribute("tipos", consultas.tipos());
        return "mantenimiento";
    }

    @PostMapping("/mantenimientos")
    public String registrar(@ModelAttribute(value = "usuario", binding = false) Usuario usuario, @RequestParam String placa,
                            @RequestParam int tipo, @RequestParam LocalDate fecha, @RequestParam int kilometraje,
                            @RequestParam String descripcion, @RequestParam MultiValueMap<String, String> campos,
                            RedirectAttributes mensajes) {
        if (usuario.getIdTaller() == null) {
            throw new AccessDeniedException("El registro corresponde al jefe de taller.");
        }
        try {
            servicio.registrar(usuario, placa, tipo, fecha, kilometraje, descripcion, DetalleFormulario.leer(campos));
        } catch (IllegalArgumentException e) {
            mensajes.addFlashAttribute("error", e.getMessage());
            return "redirect:/mantenimientos";
        }
        mensajes.addFlashAttribute("exito", "Mantenimiento registrado correctamente.");
        mensajes.addAttribute("placa", placa);
        return "redirect:/historial";
    }

    @GetMapping("/historial")
    public String historial(@ModelAttribute(value = "usuario", binding = false) Usuario usuario,
                            @RequestParam(required = false) String placa, Model model) {
        String filtro = placa == null || placa.isBlank() ? null : placa.trim();
        var registros = consultas.historial(usuario.getIdTaller(), filtro);
        model.addAttribute("registros", registros);
        model.addAttribute("placa", filtro);
        model.addAttribute("costoTotal", registros.stream().map(MantenimientoDAO.Servicio::costo)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        return "historial";
    }
}
