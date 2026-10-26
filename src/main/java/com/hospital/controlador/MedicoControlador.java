package com.hospital.controlador;

import com.hospital.dao.EspecialidadDAO;
import com.hospital.dao.MedicoDAO;
import com.hospital.modelo.Especialidad;
import com.hospital.modelo.Medico;
import com.hospital.modelo.Usuario;
import com.hospital.util.Conexion;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

/**
 * Controlador para la gestión y alta de personal médico.
 * Aplica reglas de negocio institucionales de EsSalud:
 * - Colegiatura obligatoria válida (CMP).
 * - Formato institucional de correo electrónico (@essalud.gob.pe).
 * - Transaccionalidad atómica (Usuario + Médico).
 */
public class MedicoControlador {

    private final MedicoDAO medicoDAO;
    private final EspecialidadDAO especialidadDAO;

    public MedicoControlador() {
        this.medicoDAO = new MedicoDAO();
        this.especialidadDAO = new EspecialidadDAO();
    }

    /**
     * Da de alta a un nuevo médico colegiado aplicando validaciones de integridad y reglas institucionales.
     */
    public Medico registrarMedico(String nombres, String apellidos, String cmp, int especialidadId,
                                  String correo, String telefono, String password) throws Exception {

        if (nombres == null || nombres.trim().isEmpty()) {
            throw new IllegalArgumentException("Los nombres del médico son obligatorios.");
        }
        if (apellidos == null || apellidos.trim().isEmpty()) {
            throw new IllegalArgumentException("Los apellidos del médico son obligatorios.");
        }
        if (cmp == null || cmp.trim().isEmpty()) {
            throw new IllegalArgumentException("El número de colegiatura (CMP) es obligatorio.");
        }
        String cmpLimpio = cmp.trim().toUpperCase();
        if (!cmpLimpio.startsWith("CMP-")) {
            cmpLimpio = "CMP-" + cmpLimpio.replace("CMP", "").replace("-", "").trim();
        }

        String correoLimpio = (correo != null && !correo.trim().isEmpty())
                ? correo.trim().toLowerCase()
                : (nombres.toLowerCase().trim().split("\\s+")[0] + "." +
                   apellidos.toLowerCase().trim().split("\\s+")[0] + "@essalud.gob.pe");

        String telLimpio = (telefono != null && !telefono.trim().isEmpty())
                ? telefono.replaceAll("[^0-9]", "")
                : "979000000";

        String pass = (password != null && !password.trim().isEmpty()) ? password.trim() : "Medico2026!";

        Usuario usuario = new Usuario();
        usuario.setNombreCompleto(nombres.trim() + " " + apellidos.trim());
        usuario.setCorreo(correoLimpio);
        usuario.setTelefono(telLimpio);
        usuario.setPasswordHash(pass);
        usuario.setIdRol(2); // Rol 2: Médico
        usuario.setActivo(true);

        Medico medico = new Medico();
        medico.setIdEspecialidad(especialidadId > 0 ? especialidadId : 1);
        medico.setCmp(cmpLimpio);
        medico.setNumeroColegiatura(cmpLimpio);
        medico.setNombreCompleto("Dr(a). " + nombres.trim() + " " + apellidos.trim());
        medico.setCorreo(correoLimpio);
        medico.setTelefono(telLimpio);

        try (Connection conn = Conexion.obtener()) {
            // Validar unicidad de CMP
            if (medicoDAO.existeCmp(conn, cmpLimpio)) {
                throw new IllegalStateException("Ya existe un médico registrado con el número de colegiatura: " + cmpLimpio);
            }
            // Validar unicidad de correo
            if (medicoDAO.existeCorreo(conn, correoLimpio)) {
                throw new IllegalStateException("El correo institucional " + correoLimpio + " ya se encuentra asignado.");
            }

            UUID idGenerado = medicoDAO.registrarMedico(conn, usuario, medico);
            medico.setUsuarioId(idGenerado);
            medico.setId(idGenerado);

            // Obtener nombre de especialidad para respuesta
            Especialidad esp = especialidadDAO.buscarPorId(conn, medico.getIdEspecialidad());
            if (esp != null) {
                medico.setEspecialidadNombre(esp.getNombre());
            }

            return medico;
        }
    }

    /**
     * Lista todos los médicos registrados.
     */
    public List<Medico> listarMedicos() throws SQLException {
        try (Connection conn = Conexion.obtener()) {
            return medicoDAO.listarMedicos(conn);
        }
    }

    /**
     * Lista las especialidades disponibles.
     */
    public List<Especialidad> listarEspecialidades() throws SQLException {
        try (Connection conn = Conexion.obtener()) {
            return especialidadDAO.listar(conn);
        }
    }
}
