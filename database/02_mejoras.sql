-- ============================================================================
-- PROYECTO: SISTEMA DE ADMISIÓN Y CITAS DE UN HOSPITAL
-- CURSO: INTEGRADOR I: SISTEMAS SOFTWARE
-- ARCHIVO: 02_mejoras.sql
-- DESCRIPCIÓN: Restricciones de integridad CHECK, NOT NULL, índice único parcial
--              anti-solapamiento de citas e índices de optimización de búsqueda.
-- ============================================================================

-- 1. Restricciones CHECK para control de dominios y estados
ALTER TABLE agendas_medicas
    ADD CONSTRAINT chk_agenda_estado
    CHECK (estado IN ('DISPONIBLE', 'RESERVADO', 'CANCELADO', 'BLOQUEADO')),
    ADD CONSTRAINT chk_agenda_horario
    CHECK (hora_fin > hora_inicio);

ALTER TABLE citas
    ADD CONSTRAINT chk_cita_estado
    CHECK (estado IN ('PENDIENTE', 'CONFIRMADA', 'ATENDIDA', 'CANCELADA', 'REPROGRAMADA'));

ALTER TABLE notificaciones
    ADD CONSTRAINT chk_notif_tipo
    CHECK (tipo IN ('CONFIRMACION_CITA', 'RECORDATORIO_CITA', 'CANCELACION_CITA', 'REPROGRAMACION_CITA')),
    ADD CONSTRAINT chk_notif_estado_envio
    CHECK (estado_envio IN ('PENDIENTE', 'ENVIADO', 'FALLIDO'));

ALTER TABLE pacientes
    ADD CONSTRAINT chk_paciente_dni_formato
    CHECK (length(trim(dni)) >= 8);

-- 2. Índice único parcial para evitar dobles reservas de un mismo bloque de agenda activa
-- (Garantiza a nivel de motor de BD que un id_agenda sólo puede estar en una cita no cancelada)
CREATE UNIQUE INDEX uq_cita_agenda_activa
    ON citas (id_agenda)
    WHERE estado NOT IN ('CANCELADA', 'REPROGRAMADA');

-- 3. Índices de optimización para consultas frecuentes
-- Búsqueda de disponibilidad médica por médico, fecha y estado
CREATE INDEX idx_agenda_busqueda
    ON agendas_medicas (id_medico, fecha, estado);

-- Búsqueda de historial de citas por paciente y estado
CREATE INDEX idx_citas_paciente
    ON citas (id_paciente, estado);

-- Consulta de cola de notificaciones pendientes de despacho
CREATE INDEX idx_notif_pendientes
    ON notificaciones (estado_envio, fecha_creacion);

-- Búsqueda de pacientes por DNI o nombres
CREATE INDEX idx_pacientes_dni
    ON pacientes (dni);

-- Búsqueda de médicos por especialidad
CREATE INDEX idx_medicos_especialidad
    ON medicos (id_especialidad);
