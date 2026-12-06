package pe.intervega.mantenimiento;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.util.UUID;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Requiere MySQL con el esquema del proyecto. Spring revierte toda la transacción de prueba. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@EnabledIfEnvironmentVariable(named = "INTERVEGA_PRUEBAS_MYSQL", matches = "true")
class FlujoFuncionalMySqlTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder encoder;

    private final String sufijo = UUID.randomUUID().toString().substring(0, 8);
    private final String clave = UUID.randomUUID().toString();

    @Test
    void delIngresoAlReporteConCostosReales() throws Exception {
        int taller = crearTaller("Norte");
        int otro = crearTaller("Sur");
        crearTaller("Centro");
        String placa = "TST-" + sufijo.substring(0, 3).toUpperCase();
        String otraPlaca = "OTR-" + sufijo.substring(0, 3).toUpperCase();
        crearVehiculo(taller, placa);
        crearVehiculo(otro, otraPlaca);
        int tipo = crearPreventivo();
        String jefe = crearCuenta("JEFE_TALLER", taller);
        String admin = crearCuenta("ADMIN_GENERAL", null);

        mvc.perform(formLogin().user(jefe).password("incorrecta")).andExpect(redirectedUrl("/login?error"));
        var sesionJefe = entrar(jefe);
        var sesionAdmin = entrar(admin);
        mvc.perform(get("/vehiculos").session(sesionJefe)).andExpect(status().isOk())
                .andExpect(content().string(containsString(placa)))
                .andExpect(content().string(not(containsString(otraPlaca))));
        mvc.perform(get("/reportes").session(sesionJefe)).andExpect(status().isForbidden());
        mvc.perform(get("/reportes/excel").session(sesionJefe)).andExpect(status().isForbidden());

        for (int km : new int[]{999, 1000, 1001}) {
            registrarKm(sesionJefe, placa, km);
            assertEquals(km < 1000 ? 0 : 1, pendientes(placa, tipo));
        }

        mvc.perform(post("/mantenimientos").session(sesionJefe).with(csrf())
                        .param("placa", placa).param("tipo", Integer.toString(tipo))
                        .param("fecha", LocalDate.now().toString()).param("kilometraje", "1001")
                        .param("descripcion", "Servicio de integración")
                        .param("concepto", "Filtro", "Mano de obra")
                        .param("cantidad", "2", "1.50").param("costoUnitario", "12.50", "10.00"))
                .andExpect(redirectedUrl("/historial?placa=" + placa));
        assertEquals(0, pendientes(placa, tipo));
        assertEquals(1, jdbc.queryForObject("""
                SELECT COUNT(*) FROM alerta_mantenimiento a JOIN mantenimiento m
                ON m.id_mantenimiento = a.id_mantenimiento
                WHERE a.id_tipo = ? AND a.estado = 'ATENDIDA' AND m.costo_total = 40
                """, Integer.class, tipo));
        mvc.perform(get("/historial").session(sesionJefe).param("placa", placa))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Filtro")))
                .andExpect(content().string(containsString("Mano de obra")))
                .andExpect(content().string(containsString("40.00")));
        registrarKm(sesionJefe, placa, 2000);
        assertEquals(0, pendientes(placa, tipo));
        registrarKm(sesionJefe, placa, 2001);
        assertEquals(1, pendientes(placa, tipo));

        mvc.perform(get("/inicio").session(sesionAdmin)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Norte" + sufijo)))
                .andExpect(content().string(containsString("Sur" + sufijo)))
                .andExpect(content().string(containsString("Centro" + sufijo)));
        mvc.perform(get("/reportes").session(sesionAdmin)).andExpect(status().isOk())
                .andExpect(content().string(containsString(placa)))
                .andExpect(content().string(containsString("Norte" + sufijo)));
        var archivo = mvc.perform(get("/reportes/excel").session(sesionAdmin)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        try (var libro = new XSSFWorkbook(new ByteArrayInputStream(archivo))) {
            assertGasto(libro, "Vehículos", placa, 40);
            assertGasto(libro, "Talleres", "Norte" + sufijo, 40);
            assertGasto(libro, "Talleres", "Centro" + sufijo, 0);
        }
        assertEquals(2, jdbc.queryForObject("""
                SELECT COUNT(*) FROM auditoria a JOIN usuario u ON u.id_usuario = a.id_usuario
                WHERE u.username = ? AND a.accion = 'GENERAR_REPORTE'
                """, Integer.class, admin));
    }

    @Test
    void servicioAnticipadoRegistradoTardeReprogramaElIntervalo() throws Exception {
        int taller = crearTaller("Taller");
        String placa = "HIS-" + sufijo.substring(0, 3).toUpperCase();
        crearVehiculo(taller, placa);
        int tipo = crearPreventivo();
        var sesion = entrar(crearCuenta("JEFE_TALLER", taller));
        registrarKm(sesion, placa, 1100);
        assertEquals(1, pendientes(placa, tipo));
        registrarServicioAnterior(sesion, placa, tipo, 800);
        assertEquals(0, pendientes(placa, tipo));
        registrarKm(sesion, placa, 1799);
        assertEquals(0, pendientes(placa, tipo));
        registrarKm(sesion, placa, 3400);
        assertEquals(1, pendientes(placa, tipo));
        registrarServicioAnterior(sesion, placa, tipo, 1800);
        assertEquals(2800, jdbc.queryForObject("""
                SELECT km_programado FROM alerta_mantenimiento WHERE id_tipo = ? AND estado = 'PENDIENTE'
                """, Integer.class, tipo));
    }

    private void registrarServicioAnterior(MockHttpSession sesion, String placa, int tipo, int km) throws Exception {
        mvc.perform(post("/mantenimientos").session(sesion).with(csrf())
                        .param("placa", placa).param("tipo", Integer.toString(tipo))
                        .param("fecha", LocalDate.now().minusDays(1).toString()).param("kilometraje", Integer.toString(km))
                        .param("descripcion", "Servicio anticipado").param("concepto", "Inspección")
                        .param("cantidad", "1").param("costoUnitario", "5.00"))
                .andExpect(redirectedUrl("/historial?placa=" + placa));
    }

    private void crearVehiculo(int taller, String placa) {
        jdbc.update("INSERT INTO vehiculo (id_taller, placa) VALUES (?, ?)", taller, placa);
    }

    private int crearTaller(String prefijo) {
        String nombre = prefijo + sufijo;
        jdbc.update("INSERT INTO taller (nombre) VALUES (?)", nombre);
        return jdbc.queryForObject("SELECT id_taller FROM taller WHERE nombre = ?", Integer.class, nombre);
    }

    private int crearPreventivo() {
        String nombre = "Preventivo " + sufijo;
        jdbc.update("INSERT INTO tipo_mantenimiento (nombre, intervalo_km, es_preventivo) VALUES (?, 1000, 1)", nombre);
        return jdbc.queryForObject("SELECT id_tipo FROM tipo_mantenimiento WHERE nombre = ?", Integer.class, nombre);
    }

    private String crearCuenta(String rol, Integer taller) {
        String nombre = rol + sufijo;
        jdbc.update("""
                INSERT INTO usuario (id_rol, id_taller, username, password_hash, nombres)
                SELECT id_rol, ?, ?, ?, ? FROM rol WHERE nombre = ?
                """, taller, nombre, encoder.encode(clave), nombre, rol);
        return nombre;
    }

    private MockHttpSession entrar(String usuario) throws Exception {
        return (MockHttpSession) mvc.perform(formLogin().user(usuario).password(clave))
                .andExpect(redirectedUrl("/inicio")).andReturn().getRequest().getSession(false);
    }

    private void registrarKm(MockHttpSession sesion, String placa, int km) throws Exception {
        mvc.perform(post("/kilometraje").session(sesion).with(csrf())
                        .param("placa", placa).param("kilometraje", Integer.toString(km)))
                .andExpect(redirectedUrl("/kilometraje")).andExpect(flash().attributeExists("exito"));
    }

    private int pendientes(String placa, int tipo) {
        return jdbc.queryForObject("""
                SELECT COUNT(*) FROM alerta_mantenimiento a JOIN vehiculo v ON v.id_vehiculo = a.id_vehiculo
                WHERE v.placa = ? AND a.id_tipo = ? AND a.estado = 'PENDIENTE'
                """, Integer.class, placa, tipo);
    }

    private void assertGasto(XSSFWorkbook libro, String hoja, String nombre, double esperado) {
        for (var fila : libro.getSheet(hoja)) {
            if (nombre.equals(fila.getCell(0).getStringCellValue())) {
                assertEquals(esperado, fila.getCell(2).getNumericCellValue(), 0.00001);
                return;
            }
        }
        fail("No se encontró " + nombre + " en " + hoja);
    }
}
