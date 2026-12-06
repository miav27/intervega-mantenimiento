package pe.intervega.mantenimiento.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.security.access.AccessDeniedException;
import pe.intervega.mantenimiento.model.Usuario;
import org.springframework.transaction.annotation.Transactional;
import pe.intervega.mantenimiento.dao.ReporteDAO;
import pe.intervega.mantenimiento.model.ReporteGastos;
import pe.intervega.mantenimiento.model.ReporteGastos.Fila;

@Service
public class ReporteService {
    private final ReporteDAO reportes;
    private final AuditoriaService auditoria;

    public ReporteService(ReporteDAO reportes, AuditoriaService auditoria) {
        this.reportes = reportes;
        this.auditoria = auditoria;
    }

    @Transactional
    public ReporteGastos generar(Usuario usuario) {
        if (!"ADMIN_GENERAL".equals(usuario.getRol()) || usuario.getIdTaller() != null) {
            throw new AccessDeniedException("Los reportes corresponden a la Administración General.");
        }
        auditoria.registrar(usuario.getId(), "GENERAR_REPORTE", "mantenimiento");
        return new ReporteGastos(reportes.porVehiculo(), reportes.porTaller());
    }

    public byte[] exportar(ReporteGastos reporte) throws IOException {
        try (var libro = new XSSFWorkbook(); var salida = new ByteArrayOutputStream()) {
            agregarHoja(libro, "Vehículos", "Placa", reporte.porVehiculo());
            agregarHoja(libro, "Talleres", "Taller", reporte.porTaller());
            libro.write(salida);
            return salida.toByteArray();
        }
    }

    private void agregarHoja(Workbook libro, String nombre, String agrupacion, List<Fila> datos) {
        var hoja = libro.createSheet(nombre);
        var encabezado = hoja.createRow(0);
        encabezado.createCell(0).setCellValue(agrupacion);
        encabezado.createCell(1).setCellValue("Servicios");
        encabezado.createCell(2).setCellValue("Gasto acumulado (S/)");
        var moneda = libro.createCellStyle();
        moneda.setDataFormat(libro.createDataFormat().getFormat("#,##0.00"));
        for (var dato : datos) {
            var fila = hoja.createRow(hoja.getLastRowNum() + 1);
            fila.createCell(0).setCellValue(dato.nombre());
            fila.createCell(1).setCellValue(dato.servicios());
            var gasto = fila.createCell(2);
            gasto.setCellValue(dato.gasto().doubleValue());
            gasto.setCellStyle(moneda);
        }
        hoja.setColumnWidth(0, 30 * 256);
        hoja.setColumnWidth(1, 14 * 256);
        hoja.setColumnWidth(2, 24 * 256);
    }
}
