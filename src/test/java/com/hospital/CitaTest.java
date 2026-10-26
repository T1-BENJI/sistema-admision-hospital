package com.hospital;

import com.hospital.modelo.AgendaMedica;
import com.hospital.modelo.Cita;
import com.hospital.util.ReporteExcel;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.FileInputStream;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Suite de Pruebas Unitarias TDD para {@link Cita}, {@link AgendaMedica} y {@link ReporteExcel}.
 */
public class CitaTest {

    @Test
    @DisplayName("b) Debe lanzar IllegalArgumentException si la hora de fin de la agenda es menor o igual a la de inicio")
    public void testHoraFinDebeSerMayorAHoraInicioEnAgendaMedica() {
        AgendaMedica agenda = new AgendaMedica();
        LocalTime inicio = LocalTime.of(10, 0);
        LocalTime finMenor = LocalTime.of(8, 0);
        LocalTime finIgual = LocalTime.of(10, 0);

        // Caso 1: horaFin anterior a horaInicio
        IllegalArgumentException exMenor = assertThrows(IllegalArgumentException.class, () -> {
            agenda.setHorario(inicio, finMenor);
        });
        assertTrue(exMenor.getMessage().contains("debe ser estrictamente posterior"),
                "Debe validar que horaFin sea posterior a horaInicio: " + exMenor.getMessage());

        // Caso 2: horaFin igual a horaInicio
        IllegalArgumentException exIgual = assertThrows(IllegalArgumentException.class, () -> {
            agenda.setHorario(inicio, finIgual);
        });
        assertTrue(exIgual.getMessage().contains("debe ser estrictamente posterior"));

        // Caso 3: Constructor con horaFin menor
        assertThrows(IllegalArgumentException.class, () -> {
            new AgendaMedica(UUID.randomUUID(), LocalDate.now(), inicio, finMenor);
        });
    }

    @Test
    @DisplayName("Debe calcular correctamente la duración en minutos cuando el horario es válido")
    public void testCalculoDuracionHorarioValido() {
        AgendaMedica agenda = new AgendaMedica();
        agenda.setHorario(LocalTime.of(8, 0), LocalTime.of(12, 0));

        assertEquals(240, agenda.getDuracionEnMinutos(), "Un turno de 8:00 a 12:00 debe durar 240 minutos.");
        assertTrue(agenda.tieneRangoMinimoCuatroHoras(), "Debe certificar la regla de mínimo 4 horas reglamentarias.");
    }

    @Test
    @DisplayName("Debe lanzar excepción si el motivo de consulta es nulo o vacío en Cita")
    public void testMotivoConsultaVacioEnCitaDebeLanzarExcepcion() {
        Cita cita = new Cita();

        assertThrows(IllegalArgumentException.class, () -> cita.setMotivoConsulta(""));
        assertThrows(IllegalArgumentException.class, () -> cita.setMotivoConsulta("    "));
        assertThrows(IllegalArgumentException.class, () -> cita.setMotivoConsulta(null));
    }

    @Test
    @DisplayName("Debe lanzar excepción si se intenta asignar un estado no permitido en Cita")
    public void testEstadoInvalidoEnCitaDebeLanzarExcepcion() {
        Cita cita = new Cita();

        assertThrows(IllegalArgumentException.class, () -> cita.setEstado("ESTADO_INEXISTENTE"));
        assertThrows(IllegalArgumentException.class, () -> cita.setEstado(""));
        assertThrows(IllegalArgumentException.class, () -> cita.setEstado(null));

        assertDoesNotThrow(() -> cita.setEstado("Confirmada"));
        assertDoesNotThrow(() -> cita.setEstado("Pendiente"));
        assertDoesNotThrow(() -> cita.setEstado("Finalizada"));
        assertDoesNotThrow(() -> cita.setEstado("Cancelada"));
    }

    @Test
    @DisplayName("Debe generar exitosamente el reporte Excel con Apache POI conteniendo las 6 columnas normativas")
    public void testGeneracionReporteExcelConApachePoi(@TempDir Path tempDir) throws Exception {
        // Preparar datos de prueba
        List<Cita> listaCitas = new ArrayList<>();

        Cita c1 = new Cita();
        c1.setId(101);
        c1.setCodigoCita("CIT-000101");
        c1.setPacienteNombre("María Fernanda Flores");
        c1.setMedicoNombre("Dr. Ricardo Palma");
        c1.setFechaCita(LocalDate.of(2026, 11, 10));
        c1.setHoraCita(LocalTime.of(9, 30));
        c1.setEstado("Confirmada");
        listaCitas.add(c1);

        Cita c2 = new Cita();
        c2.setId(102);
        c2.setCodigoCita("CIT-000102");
        c2.setPacienteNombre("Jorge Luis Borges");
        c2.setMedicoNombre("Dra. Ana Quispe");
        c2.setFechaCita(LocalDate.of(2026, 11, 10));
        c2.setHoraCita(LocalTime.of(10, 0));
        c2.setEstado("Pendiente");
        listaCitas.add(c2);

        String rutaReporte = tempDir.resolve("reporte_citas_test.xlsx").toString();

        // Ejecutar generación
        File archivoGenerado = ReporteExcel.generarReporteCitas(listaCitas, rutaReporte);

        // Verificaciones
        assertNotNull(archivoGenerado);
        assertTrue(archivoGenerado.exists(), "El archivo Excel físico debe existir en el disco.");
        assertTrue(archivoGenerado.length() > 0, "El archivo Excel no debe estar vacío.");

        // Inspeccionar estructura interna del libro Excel con Apache POI
        try (FileInputStream fis = new FileInputStream(archivoGenerado);
             Workbook workbook = new XSSFWorkbook(fis)) {
            Sheet sheet = workbook.getSheet("Citas Médicas");
            assertNotNull(sheet, "La hoja 'Citas Médicas' debe existir en el libro.");

            // Validar cabecera (Fila 0)
            Row cabecera = sheet.getRow(0);
            assertNotNull(cabecera);
            assertEquals("ID Cita", cabecera.getCell(0).getStringCellValue());
            assertEquals("Paciente", cabecera.getCell(1).getStringCellValue());
            assertEquals("Médico", cabecera.getCell(2).getStringCellValue());
            assertEquals("Fecha", cabecera.getCell(3).getStringCellValue());
            assertEquals("Hora", cabecera.getCell(4).getStringCellValue());
            assertEquals("Estado", cabecera.getCell(5).getStringCellValue());

            // Validar datos (Fila 1)
            Row fila1 = sheet.getRow(1);
            assertEquals("CIT-000101", fila1.getCell(0).getStringCellValue());
            assertEquals("María Fernanda Flores", fila1.getCell(1).getStringCellValue());
            assertEquals("Dr. Ricardo Palma", fila1.getCell(2).getStringCellValue());
            assertEquals("10/11/2026", fila1.getCell(3).getStringCellValue());
            assertEquals("09:30", fila1.getCell(4).getStringCellValue());
            assertEquals("Confirmada", fila1.getCell(5).getStringCellValue());

            // Validar datos (Fila 2)
            Row fila2 = sheet.getRow(2);
            assertEquals("CIT-000102", fila2.getCell(0).getStringCellValue());
            assertEquals("Jorge Luis Borges", fila2.getCell(1).getStringCellValue());
            assertEquals("Pendiente", fila2.getCell(5).getStringCellValue());
        }
    }
}
