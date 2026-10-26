package com.hospital.util;

import com.google.common.base.Preconditions;
import com.hospital.modelo.Cita;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.text.StringEscapeUtils;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Componente utilitario para la generación y exportación de reportes corporativos
 * en formato Microsoft Excel (.xlsx) utilizando Apache POI.
 * <p>
 * Responsabilidad Única (SRP): Construcción visual y serialización en flujo binario
 * de hojas de cálculo de citas médicas para el módulo administrativo y de reportería.
 * Incluye consideraciones de seguridad contra inyección de fórmulas en hojas de cálculo (CSV/Excel Injection).
 *
 * @author Sistema de Admisión Hospitalaria - UTP
 * @version 3.0
 */
public final class ReporteExcel {

    private static final Logger log = LoggerFactory.getLogger(ReporteExcel.class);

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private static final String[] CABECERAS = {
            "ID Cita",
            "Paciente",
            "Médico",
            "Fecha",
            "Hora",
            "Estado"
    };

    private ReporteExcel() {
        // Constructor privado para clase utilitaria estática
    }

    /**
     * Genera un archivo de hoja de cálculo en formato Excel (.xlsx) conteniendo
     * el listado de citas hospitalarias con las 6 columnas normativas.
     *
     * @param citas Lista de objetos {@link Cita} a exportar.
     * @param rutaDestino Ruta absoluta o relativa del archivo .xlsx a crear.
     * @return Archivo {@link File} resultante creado en el sistema de archivos.
     * @throws IOException Si ocurre un error de entrada/salida o creación de directorios.
     * @throws IllegalArgumentException Si la ruta de destino es nula o vacía.
     */
    public static File generarReporteCitas(List<Cita> citas, String rutaDestino) throws IOException {
        Preconditions.checkArgument(StringUtils.isNotBlank(rutaDestino), "La ruta de destino no puede estar vacía.");
        log.info("Iniciando generación de reporte Excel de citas. Destino: {}", rutaDestino);

        File archivoDestino = new File(rutaDestino);
        File directorioPadre = archivoDestino.getParentFile();
        if (directorioPadre != null && !directorioPadre.exists()) {
            boolean creado = directorioPadre.mkdirs();
            log.debug("Directorio de reporte creado: {} -> {}", directorioPadre.getAbsolutePath(), creado);
        }

        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Citas Médicas");
            sheet.setDisplayGridlines(true);

            // 1. Estilos corporativos de encabezado
            CellStyle estiloHeader = workbook.createCellStyle();
            Font fuenteHeader = workbook.createFont();
            fuenteHeader.setBold(true);
            fuenteHeader.setColor(IndexedColors.WHITE.getIndex());
            fuenteHeader.setFontHeightInPoints((short) 11);
            estiloHeader.setFont(fuenteHeader);
            estiloHeader.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            estiloHeader.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            estiloHeader.setAlignment(HorizontalAlignment.CENTER);
            estiloHeader.setVerticalAlignment(VerticalAlignment.CENTER);
            aplicarBordes(estiloHeader);

            // 2. Estilos para celdas de datos
            CellStyle estiloCentrado = workbook.createCellStyle();
            estiloCentrado.setAlignment(HorizontalAlignment.CENTER);
            aplicarBordes(estiloCentrado);

            CellStyle estiloIzquierda = workbook.createCellStyle();
            estiloIzquierda.setAlignment(HorizontalAlignment.LEFT);
            aplicarBordes(estiloIzquierda);

            // 3. Fila de Encabezados
            Row headerRow = sheet.createRow(0);
            headerRow.setHeightInPoints(26);
            for (int i = 0; i < CABECERAS.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(CABECERAS[i]);
                cell.setCellStyle(estiloHeader);
            }

            // 4. Llenado iterativo de filas
            int numFila = 1;
            if (citas != null && !citas.isEmpty()) {
                for (Cita c : citas) {
                    Row row = sheet.createRow(numFila++);
                    row.setHeightInPoints(20);

                    // Col 0: ID Cita
                    Cell cId = row.createCell(0);
                    cId.setCellValue(sanearParaExcel(c.getCodigoCita() != null ? c.getCodigoCita() : ("CIT-" + c.getId())));
                    cId.setCellStyle(estiloCentrado);

                    // Col 1: Paciente
                    Cell cPac = row.createCell(1);
                    String pacienteNom = c.getPacienteNombre() != null
                            ? StringEscapeUtils.unescapeHtml4(c.getPacienteNombre())
                            : "Paciente No Identificado";
                    cPac.setCellValue(sanearParaExcel(pacienteNom));
                    cPac.setCellStyle(estiloIzquierda);

                    // Col 2: Médico
                    Cell cMed = row.createCell(2);
                    String medicoNom = c.getMedicoNombre() != null
                            ? StringEscapeUtils.unescapeHtml4(c.getMedicoNombre())
                            : "Médico de Guardia";
                    cMed.setCellValue(sanearParaExcel(medicoNom));
                    cMed.setCellStyle(estiloIzquierda);

                    // Col 3: Fecha
                    Cell cFec = row.createCell(3);
                    String fechaStr = c.getFechaCita() != null
                            ? c.getFechaCita().format(DATE_FMT)
                            : (c.getFechaHoraReserva() != null ? c.getFechaHoraReserva().format(DATE_FMT) : "Por definir");
                    cFec.setCellValue(fechaStr);
                    cFec.setCellStyle(estiloCentrado);

                    // Col 4: Hora
                    Cell cHor = row.createCell(4);
                    String horaStr = c.getHoraCita() != null
                            ? c.getHoraCita().format(TIME_FMT)
                            : (c.getFechaHoraReserva() != null ? c.getFechaHoraReserva().format(TIME_FMT) : "--:--");
                    cHor.setCellValue(horaStr);
                    cHor.setCellStyle(estiloCentrado);

                    // Col 5: Estado
                    Cell cEst = row.createCell(5);
                    cEst.setCellValue(sanearParaExcel(c.getEstado() != null ? c.getEstado() : "Pendiente"));
                    cEst.setCellStyle(estiloCentrado);
                }
            }

            // 5. Ajuste automático del ancho de columnas
            for (int col = 0; col < CABECERAS.length; col++) {
                sheet.autoSizeColumn(col);
                int anchoActual = sheet.getColumnWidth(col);
                sheet.setColumnWidth(col, Math.max(anchoActual + 1200, 3500));
            }

            // 6. Escritura atómica a disco
            try (FileOutputStream fileOut = new FileOutputStream(archivoDestino)) {
                workbook.write(fileOut);
            }

            log.info("Reporte Excel generado exitosamente: {} ({} registros procesados)",
                    archivoDestino.getAbsolutePath(), (numFila - 1));
            return archivoDestino;
        }
    }

    /**
     * Sanea el contenido de la celda previniendo ataques de inyección de fórmulas de Excel (=, +, -, @).
     */
    private static String sanearParaExcel(String texto) {
        if (StringUtils.isBlank(texto)) {
            return "";
        }
        String limpio = texto.trim();
        if (limpio.startsWith("=") || limpio.startsWith("+") || limpio.startsWith("-") || limpio.startsWith("@")) {
            return "'" + limpio;
        }
        return limpio;
    }

    private static void aplicarBordes(CellStyle estilo) {
        estilo.setBorderTop(BorderStyle.THIN);
        estilo.setBorderBottom(BorderStyle.THIN);
        estilo.setBorderLeft(BorderStyle.THIN);
        estilo.setBorderRight(BorderStyle.THIN);
    }
}
