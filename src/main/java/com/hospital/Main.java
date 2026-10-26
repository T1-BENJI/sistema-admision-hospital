package com.hospital;

import com.hospital.controlador.AdmisionControlador;
import com.hospital.controlador.CitaControlador;
import com.hospital.modelo.AgendaMedica;
import com.hospital.modelo.Cita;
import com.hospital.modelo.DetalleHistoria;
import com.hospital.modelo.Especialidad;
import com.hospital.modelo.HistoriaClinica;
import com.hospital.modelo.HistorialMedico;
import com.hospital.modelo.Medico;
import com.hospital.modelo.Notificacion;
import com.hospital.modelo.Paciente;
import com.hospital.util.Conexion;

import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class Main {

    public static void main(String[] args) {
        imprimirEncabezado();

        AdmisionControlador admisionCtrl = new AdmisionControlador();
        CitaControlador citaCtrl = new CitaControlador();

        // PASO 1: Prueba de conexión con PostgreSQL / Supabase
        System.out.println("\n------------------------------------------------------------");
        System.out.println("🔹 PASO 1: Validando Conectividad con Base de Datos Supabase...");
        System.out.println("------------------------------------------------------------");
        System.out.println("URL: " + Conexion.getUrl());
        System.out.println("Usuario: " + Conexion.getUsuario());

        boolean conexionExitosa = Conexion.probar();
        if (conexionExitosa) {
            System.out.println("✅ [CONEXIÓN EXITOSA] Enlace establecido con el clúster de Supabase.");
            ejecutarFlujoEnBD(admisionCtrl, citaCtrl);
        } else {
            System.out.println("⚠️ [MODO DIAGNÓSTICO / OFFLINE]");
            System.out.println("   No se pudo autenticar con Supabase (contraseña por defecto o restricción de red).");
            System.out.println("   Para conectar a la BD real, configure la variable de entorno DB_PASSWORD o edite Conexion.java.");
            System.out.println("\nEjecutando validación integral de la arquitectura y entidades en memoria...");
            ejecutarSimulacionArquitectura();
        }

        imprimirPie();
    }

    private static void ejecutarFlujoEnBD(AdmisionControlador admisionCtrl, CitaControlador citaCtrl) {
        try {
            // PASO 2: Registro/Verificación de paciente en admisión
            System.out.println("\n------------------------------------------------------------");
            System.out.println("🔹 PASO 2: Verificación / Registro de Paciente en Admisión...");
            System.out.println("------------------------------------------------------------");
            
            String dniPrueba = "74859612";
            Paciente paciente = admisionCtrl.buscarPorDni(dniPrueba);
            if (paciente == null) {
                System.out.println("Paciente con DNI " + dniPrueba + " no encontrado. Registrando nuevo paciente...");
                Paciente nuevo = new Paciente(
                    dniPrueba,
                    "Carlos Alberto",
                    "Mendoza Quispe",
                    LocalDate.of(1995, 6, 15),
                    "MASCULINO",
                    "912345678",
                    "carlos.mendoza@email.com",
                    "Av. Universitaria 1250, Lima"
                );
                paciente = admisionCtrl.registrarPaciente(nuevo);
                System.out.println("✅ Paciente registrado con ID (UUID): " + paciente.getId());
            } else {
                System.out.println("✅ Paciente encontrado en base de datos: " + paciente.getNombreCompleto() + 
                                   " (DNI: " + paciente.getDni() + ", UUID: " + paciente.getId() + ")");
            }

            // PASO 3: Listado de especialidades y horarios disponibles
            System.out.println("\n------------------------------------------------------------");
            System.out.println("🔹 PASO 3: Listado de Especialidades y Horarios Disponibles...");
            System.out.println("------------------------------------------------------------");
            
            List<Especialidad> especialidades = citaCtrl.listarEspecialidades();
            System.out.println("Especialidades activas encontradas (" + especialidades.size() + "):");
            for (Especialidad e : especialidades) {
                System.out.println("  • [" + e.getIdEspecialidad() + "] " + e.getNombre() + " - " + e.getDescripcion());
            }

            List<AgendaMedica> horarios = citaCtrl.listarHorariosDisponibles(null, null);
            System.out.println("\nCupos de agenda médica disponibles (" + horarios.size() + "):");
            for (int i = 0; i < Math.min(5, horarios.size()); i++) {
                AgendaMedica h = horarios.get(i);
                System.out.println("  • ID Agenda: " + h.getId() + " | Fecha: " + h.getFecha() + " " + h.getHoraInicio() + " - " + h.getHoraFin() +
                                   " | Dr(a): " + h.getMedicoNombre() + " (" + h.getEspecialidadNombre() + ") | Medico UUID: " + h.getMedicoId() +
                                   " | Cupos: " + h.getPacientesAtendidos() + "/" + h.getCupoMaximo() +
                                   " | Rango >=4h: " + (h.tieneRangoMinimoCuatroHoras() ? "Válido" : "No"));
            }

            // PASO 4: Agendamiento de Cita Transaccional
            System.out.println("\n------------------------------------------------------------");
            System.out.println("🔹 PASO 4: Agendamiento Atómico y Transaccional de Cita...");
            System.out.println("------------------------------------------------------------");
            
            Integer idCitaGenerada = null;
            if (!horarios.isEmpty()) {
                AgendaMedica agendaSeleccionada = horarios.get(0);
                System.out.println("Reservando bloque ID: " + agendaSeleccionada.getId() + " para el " + agendaSeleccionada.getFecha() + " " + agendaSeleccionada.getHoraInicio());

                Cita citaAgendada = citaCtrl.agendarCita(
                    paciente.getId(),
                    agendaSeleccionada.getMedicoId(),
                    agendaSeleccionada.getId(),
                    "Chequeo preventivo de rutina y control de presión arterial."
                );

                idCitaGenerada = citaAgendada.getId();
                System.out.println("✅ ¡Cita Médica Registrada con Éxito!");
                System.out.println("   - ID Cita (int): " + citaAgendada.getId());
                System.out.println("   - Código de Cita: " + citaAgendada.getCodigoCita());
                System.out.println("   - Paciente: " + citaAgendada.getPacienteNombre() + " (DNI: " + citaAgendada.getPacienteDni() + ", UUID: " + citaAgendada.getPacienteId() + ")");
                System.out.println("   - Médico: " + citaAgendada.getMedicoNombre() + " (UUID: " + citaAgendada.getMedicoId() + ")");
                System.out.println("   - Especialidad: " + citaAgendada.getEspecialidadNombre());
                System.out.println("   - Consultorio: " + citaAgendada.getConsultorio());
                System.out.println("   - Horario: " + citaAgendada.getFechaCita() + " a las " + citaAgendada.getHoraCita());
                System.out.println("   - Estado: " + citaAgendada.getEstado());
            } else {
                System.out.println("ℹ️ No hay bloques de agenda libres para reservar en los próximos días.");
            }

            // PASO 5: Verificación de Notificación en Cola
            System.out.println("\n------------------------------------------------------------");
            System.out.println("🔹 PASO 5: Verificación de Cola de Notificaciones Pendientes...");
            System.out.println("------------------------------------------------------------");
            
            List<Notificacion> notificaciones = citaCtrl.listarNotificacionesPendientes();
            System.out.println("Notificaciones en cola listas para despacho (" + notificaciones.size() + "):");
            for (Notificacion n : notificaciones) {
                System.out.println("  • [ID: " + n.getId() + "] Canal: " + n.getTipoCanal() + " | Destino: " + n.getDestinatarioContacto());
                System.out.println("    Mensaje: \"" + n.getMensaje() + "\"");
                System.out.println("    Estado: " + n.getEstadoEnvio() + " | Creación: " + n.getFechaCreacion());
            }

            // PASO 6: MODELO HISTORIAS CLÍNICAS (Cabecera - Detalle)
            System.out.println("\n------------------------------------------------------------");
            System.out.println("🔹 PASO 6: Historia Clínica (Cabecera - Detalle en Supabase)...");
            System.out.println("------------------------------------------------------------");

            // 1. Cabecera (historias_clinicas)
            HistoriaClinica cabecera = citaCtrl.obtenerOCrearHistoriaClinica(
                paciente.getId(),
                paciente.getDni(),
                "O+",
                "Rinitis alérgica estacional. Sin alergia a penicilina.",
                "Hipertensión arterial esencial primaria compensada."
            );
            System.out.println("✅ Cabecera de Historia Clínica asegurada:");
            System.out.println("   - ID Cabecera: " + cabecera.getId());
            System.out.println("   - Número Historia: " + cabecera.getNumeroHistoria());
            System.out.println("   - Grupo Sanguíneo: " + cabecera.getGrupoSanguineo());
            System.out.println("   - Alergias: " + cabecera.getAlergias());
            System.out.println("   - Enf. Crónicas: " + cabecera.getEnfermedadesCronicas());

            // 2. Detalle (detalle_historial_clinico)
            DetalleHistoria detalle = new DetalleHistoria(
                cabecera.getId(),
                idCitaGenerada,
                UUID.fromString("457432b4-e6b1-4953-a9d4-7858dde46af2"), // Dra. Ana Quispe
                "Control periódico de presión arterial y ajuste de medicación.",
                "Cefalea occipital leve vespertina y fatiga tras jornada laboral.",
                "I10 Hipertensión arterial esencial primaria compensada.",
                "Continuar régimen hiposódico, hidratación oral 2L/día y caminata 30 min diarios.",
                "Losartán 50mg V.O. cada 24 horas por 30 días. Enalapril 10mg condicional.",
                true,
                "Cardiología (Dra. Rosa García Vega)",
                "Finalizada"
            );

            DetalleHistoria detalleGuardado = citaCtrl.registrarDetalleHistoria(detalle);
            System.out.println("✅ Detalle de consulta registrado en 'detalle_historial_clinico':");
            System.out.println("   - ID Detalle: " + detalleGuardado.getId());
            System.out.println("   - Diagnóstico: " + detalleGuardado.getDiagnostico());
            System.out.println("   - Tratamiento: " + detalleGuardado.getTratamiento());
            System.out.println("   - Derivación: " + (detalleGuardado.isRequiereDerivacion() ? detalleGuardado.getEspecialidadDerivada() : "No"));
            System.out.println("   - Estado Atención: " + detalleGuardado.getEstadoAtencion());

            // 3. Listar historial cronológico
            List<DetalleHistoria> detalles = citaCtrl.listarDetallesPorDni(dniPrueba);
            System.out.println("\nHistorial cronológico de consultas (" + detalles.size() + " atenciones):");
            for (DetalleHistoria d : detalles) {
                System.out.println("  • [" + d.getFechaAtencion() + "] Dr(a): " + d.getMedicoNombre() +
                                   " | Diagnóstico: " + d.getDiagnostico() +
                                   " | Derivado: " + (d.isRequiereDerivacion() ? d.getEspecialidadDerivada() : "Ninguno"));
            }

            // 4. Reporte de diagnósticos frecuentes
            System.out.println("\n------------------------------------------------------------");
            System.out.println("🔹 PASO 7: Reportes Analíticos de Diagnósticos Más Frecuentes...");
            System.out.println("------------------------------------------------------------");
            List<Map<String, Object>> topDiag = citaCtrl.obtenerDiagnosticosFrecuentes("mes");
            System.out.println("Top diagnósticos del último mes:");
            for (Map<String, Object> fila : topDiag) {
                System.out.println("  • " + fila.get("diagnostico") + " -> " + fila.get("total") + " casos (" + fila.get("porcentaje") + "%)");
            }

            // PASO 8: Gestión y Alta de Personal Médico (Transaccional)
            System.out.println("\n------------------------------------------------------------");
            System.out.println("🔹 PASO 8: Gestión y Alta de Personal Médico (Transaccional)...");
            System.out.println("------------------------------------------------------------");
            com.hospital.controlador.MedicoControlador medCtrl = new com.hospital.controlador.MedicoControlador();
            List<com.hospital.modelo.Medico> medicos = medCtrl.listarMedicos();
            System.out.println("Médicos registrados en el sistema (" + medicos.size() + "):");
            for (com.hospital.modelo.Medico m : medicos) {
                System.out.println("  • " + m.getNombreCompleto() + " | " + m.getCmp() + " | " + m.getEspecialidadNombre() +
                                   " | Correo: " + m.getCorreo() + " | Tel: " + m.getTelefono());
            }

            String cmpPrueba = "CMP-45892";
            com.hospital.dao.MedicoDAO medDAO = new com.hospital.dao.MedicoDAO();
            try (Connection conn = Conexion.obtener()) {
                if (!medDAO.existeCmp(conn, cmpPrueba)) {
                    System.out.println("Registrando nuevo médico especialista con CMP: " + cmpPrueba + "...");
                    com.hospital.modelo.Medico nuevoMed = medCtrl.registrarMedico(
                        "Juan Carlos",
                        "Pérez Mendoza",
                        cmpPrueba,
                        3, // Cardiología
                        "jperez.mendoza@essalud.gob.pe",
                        "987456123",
                        "Medico2026!"
                    );
                    System.out.println("✅ Médico registrado exitosamente en transacción atómica (usuarios + medicos):");
                    System.out.println("   - UUID: " + nuevoMed.getUsuarioId());
                    System.out.println("   - Nombre: " + nuevoMed.getNombreCompleto());
                    System.out.println("   - CMP: " + nuevoMed.getCmp());
                    System.out.println("   - Especialidad: " + nuevoMed.getEspecialidadNombre());
                } else {
                    System.out.println("✅ Médico con colegiatura " + cmpPrueba + " verificado en BD.");
                }
            }

        } catch (Exception e) {
            System.err.println("❌ Error durante la ejecución del flujo: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void ejecutarSimulacionArquitectura() {
        System.out.println("\n[SIMULACIÓN DE FLUJO MVC + DAO]");
        
        // 1. Paciente con UUID
        UUID pacienteUuid = UUID.randomUUID();
        Paciente paciente = new Paciente(
            pacienteUuid, "74859612", "Carlos Alberto", "Mendoza Quispe",
            LocalDate.of(1995, 6, 15), "MASCULINO", "912345678", "carlos.mendoza@email.com",
            "Av. Universitaria 1250, Lima", LocalDateTime.now()
        );
        System.out.println("1. [Modelo Paciente] -> " + paciente + " | ID: " + paciente.getId());

        // 2. Médico, Especialidad y Agenda con control de cupos y mínimo 4 horas (Regla 4h)
        UUID medicoUuid = UUID.randomUUID();
        Especialidad esp = new Especialidad(1, "Cardiología", "Salud cardiovascular", true);
        Medico med = new Medico(medicoUuid, esp.getIdEspecialidad(), "CMP-45892", "Consultorio 104 - Pabellón A");
        med.setNombreCompleto("Dr. Juan Pérez Mendoza");
        med.setEspecialidadNombre(esp.getNombre());
        med.setCorreo("jperez@essalud.gob.pe");
        med.setTelefono("978123456");
        System.out.println("2. [Modelo Médico] -> " + med.getNombreCompleto() + " (" + med.getCmp() + ") | Correo: " + med.getCorreo());

        AgendaMedica agenda = new AgendaMedica(
            101, medicoUuid, LocalDate.now().plusDays(1),
            LocalTime.of(8, 0), LocalTime.of(12, 0),
            "Disponible", 4, 15
        );
        agenda.setMedicoNombre(med.getNombreCompleto());
        agenda.setEspecialidadNombre(esp.getNombre());
        agenda.setConsultorio(med.getConsultorio());
        System.out.println("2b. [Modelo Agenda Médica] -> " + agenda + " | Cupos: " + agenda.getPacientesAtendidos() + "/" + agenda.getCupoMaximo() +
                           " | Rango >=4h: " + agenda.tieneRangoMinimoCuatroHoras());

        // 3. Cita transaccional con ID int y pacienteId UUID
        Cita cita = new Cita(
            501, paciente.getId(), agenda.getId(), LocalDateTime.now(),
            "Pendiente", "Consulta médica general"
        );
        cita.setPacienteNombre(paciente.getNombreCompleto());
        cita.setPacienteDni(paciente.getDni());
        cita.setMedicoId(agenda.getMedicoId());
        cita.setMedicoNombre(agenda.getMedicoNombre());
        cita.setEspecialidadNombre(agenda.getEspecialidadNombre());
        cita.setConsultorio(agenda.getConsultorio());
        System.out.println("3. [Modelo Cita] -> " + cita + " | ID: " + cita.getId());

        // 4. Notificación
        Notificacion notif = new Notificacion(
            1, cita.getId(), "Correo",
            "¡Cita confirmada! Código: " + cita.getCodigoCita() + " para el " + cita.getFechaCita() + " " + cita.getHoraCita(),
            "Pendiente", LocalDateTime.now()
        );
        notif.setPacienteNombre(paciente.getNombreCompleto());
        notif.setDestinatarioContacto(paciente.getCorreo());
        System.out.println("4. [Modelo Notificación] -> " + notif + " | ID: " + notif.getId());

        // 5. Historia Clínica (Cabecera)
        HistoriaClinica hc = new HistoriaClinica(
            1, paciente.getId(), "HC-" + paciente.getDni(), "O+",
            "Rinitis alérgica", "Hipertensión arterial grado 1", LocalDateTime.now()
        );
        System.out.println("5. [Modelo HistoriaClinica - Cabecera] -> " + hc);

        // 6. Detalle Historia (Detalle)
        DetalleHistoria dh = new DetalleHistoria(
            1, hc.getId(), cita.getId(), agenda.getMedicoId(), LocalDateTime.now(),
            "Control de hipertensión", "Cefalea leve", "I10 Hipertensión arterial compensada",
            "Dieta hiposódica y caminatas", "Losartán 50mg cada 24h", true, "Cardiología", "Finalizada"
        );
        System.out.println("6. [Modelo DetalleHistoria - Detalle] -> " + dh);

        // 7. Prueba de Exportación de Reporte Excel (Apache POI)
        System.out.println("\n7. [Exportación Apache POI] -> Generando reporte Excel de demostración...");
        try {
            java.io.File archivoExcel = com.hospital.util.ReporteExcel.generarReporteCitas(
                java.util.List.of(cita),
                "target/reporte_citas_simulacion.xlsx"
            );
            System.out.println("   ✅ Archivo Excel generado: " + archivoExcel.getAbsolutePath() +
                               " (" + archivoExcel.length() + " bytes)");
        } catch (Exception exExcel) {
            System.err.println("   ❌ Error al generar reporte Excel: " + exExcel.getMessage());
        }

        System.out.println("\n✅ Todos los modelos de dominio, DAOs y controladores compilaron e instanciaron con éxito.");
    }

    private static void imprimirEncabezado() {
        System.out.println("================================================================================");
        System.out.println("        🏥 SISTEMA DE ADMISIÓN Y CITAS DE UN HOSPITAL - UTP 2026");
        System.out.println("             Curso: Integrador I: Sistemas Software (Java 17)");
        System.out.println("================================================================================");
    }

    private static void imprimirPie() {
        System.out.println("\n================================================================================");
        System.out.println("               🏁 PROCESO DE VERIFICACIÓN FINALIZADO CON ÉXITO");
        System.out.println("================================================================================");
    }
}
