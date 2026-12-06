package pe.intervega.mantenimiento.controller;

import java.math.BigDecimal;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import pe.intervega.mantenimiento.dao.MantenimientoDAO;
import pe.intervega.mantenimiento.dao.MantenimientoDAO.Resumen;
import pe.intervega.mantenimiento.model.Usuario;
import pe.intervega.mantenimiento.service.AlertaService;

@Controller
public class InicioController {
    private final MantenimientoDAO mantenimientos;
    private final AlertaService alertas;

    public InicioController(MantenimientoDAO mantenimientos, AlertaService alertas) {
        this.mantenimientos = mantenimientos;
        this.alertas = alertas;
    }

    @GetMapping({"/", "/inicio"})
    public String inicio(@ModelAttribute(value = "usuario", binding = false) Usuario usuario, Model model) {
        var resumen = mantenimientos.resumen(usuario.getIdTaller());
        model.addAttribute("talleres", resumen);
        model.addAttribute("vehiculos", resumen.stream().mapToInt(Resumen::vehiculos).sum());
        model.addAttribute("pendientes", resumen.stream().mapToInt(Resumen::pendientes).sum());
        model.addAttribute("servicios", resumen.stream().mapToInt(Resumen::servicios).sum());
        model.addAttribute("gasto", resumen.stream().map(Resumen::costo).reduce(BigDecimal.ZERO, BigDecimal::add));
        model.addAttribute("alertas", alertas.listarPendientes(usuario.getIdTaller()));
        model.addAttribute("proximos", alertas.listarProximos(usuario.getIdTaller()));
        return "inicio";
    }
}
