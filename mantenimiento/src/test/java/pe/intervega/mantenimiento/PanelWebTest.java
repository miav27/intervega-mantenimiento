package pe.intervega.mantenimiento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pe.intervega.mantenimiento.dao.MantenimientoDAO;
import pe.intervega.mantenimiento.model.*;
import pe.intervega.mantenimiento.service.*;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class PanelWebTest {
    @Autowired MockMvc mvc;
    @MockitoBean UsuarioService usuarios;
    @MockitoBean VehiculoService vehiculos;
    @MockitoBean AlertaService alertas;
    @MockitoBean KilometrajeService kilometrajes;
    @MockitoBean MantenimientoDAO mantenimientos;

    private final Usuario jefe = new Usuario();

    @BeforeEach
    void prepararTaller() {
        jefe.setNombres("Jorge");
        jefe.setIdTaller(2);
        jefe.setRol("JEFE_TALLER");
        when(usuarios.obtenerPorUsername("jefe")).thenReturn(jefe);
        var taller = new Taller();
        taller.setNombre("Lima Norte");
        var camion = new Vehiculo();
        camion.setPlaca("ABC-123");
        camion.setTaller(taller);
        when(vehiculos.listarPorTaller(2)).thenReturn(List.of(camion));
        when(mantenimientos.resumen(2)).thenReturn(List.of(
                new MantenimientoDAO.Resumen("Lima Norte", 1, 1, 0, 0, 0, 1, BigDecimal.TEN)));
        when(mantenimientos.historial(2, "ABC-123")).thenReturn(List.of(
                new MantenimientoDAO.Servicio(LocalDate.now(), "Lima Norte", "ABC-123",
                        "Preventivo", 4000, "Cambio de aceite", BigDecimal.TEN, "Jorge", List.of())));
        when(mantenimientos.tipos()).thenReturn(List.of(new MantenimientoDAO.Tipo(1, "Preventivo")));
    }

    @Test
    void jefeNavegaLasPantallasDeSuTaller() throws Exception {
        for (String ruta : List.of("/inicio", "/vehiculos", "/kilometraje", "/mantenimientos", "/historial?placa=ABC-123")) {
            mvc.perform(get(ruta).with(user("jefe")))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Jorge")))
                    .andExpect(content().string(containsString("Registrar mantenimiento")));
        }
        verify(mantenimientos).historial(2, "ABC-123");
    }

    @Test
    void administradorVeElResumenGlobal() throws Exception {
        Usuario admin = new Usuario();
        admin.setNombres("Brenda");
        admin.setRol("ADMIN_GENERAL");
        when(usuarios.obtenerPorUsername("admin")).thenReturn(admin);
        mvc.perform(get("/inicio").with(user("admin")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Todos los talleres")))
                .andExpect(content().string(not(containsString("Registrar mantenimiento"))));
        mvc.perform(get("/mantenimientos").with(user("admin"))).andExpect(status().isForbidden());
        verify(mantenimientos).resumen(null);
    }
}
