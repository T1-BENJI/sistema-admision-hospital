package com.hospital;

import com.hospital.modelo.Paciente;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Suite de Pruebas Unitarias TDD para la entidad {@link Paciente}.
 * Valida reglas de negocio, precondiciones de Google Guava y saneamiento de Apache Commons.
 */
public class PacienteTest {

    @Test
    @DisplayName("a) Debe lanzar IllegalArgumentException si el DNI tiene menos de 8 dígitos")
    public void testDniConMenosDeOchoDigitosDebeLanzarExcepcion() {
        Paciente paciente = new Paciente();

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            paciente.setDni("1234567"); // 7 dígitos
        });

        assertTrue(ex.getMessage().contains("El DNI debe contener exactamente 8 dígitos"),
                "El mensaje debe indicar la regla de 8 dígitos: " + ex.getMessage());
    }

    @Test
    @DisplayName("Debe rechazar DNIs inválidos, vacíos, alfanuméricos o con longitud errónea")
    public void testDniInvalidoDebeLanzarExcepcion() {
        Paciente paciente = new Paciente();

        String[] dnisInvalidos = {"", "   ", "123", "1234567", "123456789", "1234ABCD", "DNI12345"};
        for (String dniInvalido : dnisInvalidos) {
            assertThrows(IllegalArgumentException.class, () -> {
                paciente.setDni(dniInvalido);
            }, "El DNI '" + dniInvalido + "' debió ser rechazado.");
        }
    }

    @Test
    @DisplayName("Debe lanzar excepción si el DNI es nulo")
    public void testDniNuloDebeLanzarExcepcion() {
        Paciente paciente = new Paciente();

        assertThrows(IllegalArgumentException.class, () -> {
            paciente.setDni(null);
        });
    }

    @Test
    @DisplayName("Debe lanzar excepción si los nombres o apellidos están vacíos")
    public void testNombresOApellidosVaciosDebeLanzarExcepcion() {
        Paciente paciente = new Paciente();
        paciente.setDni("78451236");

        assertThrows(IllegalArgumentException.class, () -> paciente.setNombres("   "));
        assertThrows(IllegalArgumentException.class, () -> paciente.setNombres(null));
        assertThrows(IllegalArgumentException.class, () -> paciente.setApellidos("   "));
        assertThrows(IllegalArgumentException.class, () -> paciente.setApellidos(null));
    }

    @Test
    @DisplayName("Debe crear paciente válido y sanear etiquetas HTML peligrosas contra XSS")
    public void testCreacionPacienteValidoYSanitizacionSegura() {
        Paciente paciente = new Paciente();
        paciente.setDni("87654321");
        paciente.setNombres("Juan <script>alert('xss')</script>");
        paciente.setApellidos("Pérez <b>García</b>");
        paciente.setFechaNacimiento(LocalDate.of(1990, 5, 20));
        paciente.setTelefono("987-654-321");
        paciente.setCorreo("juan.perez@hospital.com");

        assertNotNull(paciente.getDni());
        assertEquals("87654321", paciente.getDni());
        assertEquals("987654321", paciente.getTelefono());

        // Verificación de sanitización Apache Commons (caracteres peligrosos escapados)
        assertFalse(paciente.getNombres().contains("<script>"), "El script malicioso debe haber sido escapado");
        assertTrue(paciente.getNombres().contains("&lt;script&gt;"));
        assertTrue(paciente.getApellidos().contains("&lt;b&gt;"));
    }
}
