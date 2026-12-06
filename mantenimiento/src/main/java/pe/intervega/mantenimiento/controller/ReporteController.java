package pe.intervega.mantenimiento.controller;

import java.io.IOException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import pe.intervega.mantenimiento.model.Usuario;
import pe.intervega.mantenimiento.service.ReporteService;

@Controller
public class ReporteController {
    private final ReporteService reportes;

    public ReporteController(ReporteService reportes) {
        this.reportes = reportes;
    }

    @GetMapping("/reportes")
    public String mostrar(@ModelAttribute(value = "usuario", binding = false) Usuario usuario, Model model) {
        model.addAttribute("reporte", reportes.generar(usuario));
        return "reportes";
    }

    @GetMapping("/reportes/excel")
    public ResponseEntity<byte[]> descargar(@ModelAttribute(value = "usuario", binding = false) Usuario usuario) throws IOException {
        var archivo = reportes.exportar(reportes.generar(usuario));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=gastos-intervega.xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(archivo);
    }
}
