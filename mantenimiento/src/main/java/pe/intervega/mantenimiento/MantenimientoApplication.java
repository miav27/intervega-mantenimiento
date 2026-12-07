package pe.intervega.mantenimiento;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class MantenimientoApplication {

	public static void main(String[] args) {
    SpringApplication.run(MantenimientoApplication.class, args);

    System.out.println("\n==============================================");
    System.out.println("       INTERVEGA - SISTEMA INICIADO");
    System.out.println("==============================================");
    System.out.println("Login:         http://localhost:8080/login");
    System.out.println("Inicio:        http://localhost:8080/");
    System.out.println("Vehiculos:     http://localhost:8080/vehiculos");
    System.out.println("Kilometraje:   http://localhost:8080/kilometraje");
    System.out.println("Mantenimiento: http://localhost:8080/mantenimiento");
    System.out.println("Historial:     http://localhost:8080/historial");
    System.out.println("Reportes:      http://localhost:8080/reportes");
    System.out.println("==============================================\n");
}

}
