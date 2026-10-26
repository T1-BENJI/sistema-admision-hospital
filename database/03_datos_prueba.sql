-- ============================================================================
-- PROYECTO: SISTEMA DE ADMISIÓN Y CITAS - ESSALUD CHICLAYO
-- RED PRESTACIONAL LAMBAYEQUE
-- ARCHIVO: 03_datos_prueba.sql
-- DESCRIPCIÓN: Datos iniciales de prueba con identidad institucional de EsSalud,
--              Hospital Almanzor Aguinaga Asenjo y Policlínico Naylamp.
-- ============================================================================

-- 1. Inserción de Roles
INSERT INTO roles (nombre, descripcion) VALUES
('ADMIN', 'Administrador del sistema - Red Asistencial Lambayeque'),
('MEDICO', 'Médico especialista de EsSalud Chiclayo'),
('RECEPCIONISTA', 'Personal de admisión y ventanilla de citas EsSalud'),
('PACIENTE', 'Asegurado titular o derechohabiente de EsSalud')
ON CONFLICT (nombre) DO NOTHING;

-- 2. Inserción de Especialidades Médicas
INSERT INTO especialidades (nombre, descripcion, activo) VALUES
('Cardiología', 'Diagnóstico y tratamiento de patologías cardíacas en asegurados', true),
('Pediatría', 'Atención integral infantil y control de desarrollo', true),
('Medicina General', 'Consulta externa de triaje y atención primaria', true)
ON CONFLICT (nombre) DO NOTHING;

-- 3. Inserción de Cuentas Institucionales de EsSalud (@essalud.gob.pe)
INSERT INTO usuarios (id_rol, nombre_completo, correo, password_hash, telefono, activo) VALUES
((SELECT id_rol FROM roles WHERE nombre = 'ADMIN'), 'Ing. Administrador Red Lambayeque', 'admin@essalud.gob.pe', 'admin123', '074-237777', true),
((SELECT id_rol FROM roles WHERE nombre = 'MEDICO'), 'Dr. Juan Pérez Mendoza', 'juan.perez@essalud.gob.pe', 'medico123', '979854123', true),
((SELECT id_rol FROM roles WHERE nombre = 'MEDICO'), 'Dra. María Rodríguez Silva', 'maria.rodriguez@essalud.gob.pe', 'medico123', '974563214', true),
((SELECT id_rol FROM roles WHERE nombre = 'RECEPCIONISTA'), 'Lic. Ana Morales - Admisión', 'admision@essalud.gob.pe', 'admision123', '074-481070', true)
ON CONFLICT (correo) DO NOTHING;

-- 4. Inserción de Médicos y Centros Asistenciales de Chiclayo
INSERT INTO medicos (id_usuario, id_especialidad, cmp, consultorio) VALUES
((SELECT id_usuario FROM usuarios WHERE correo = 'juan.perez@essalud.gob.pe'),
 (SELECT id_especialidad FROM especialidades WHERE nombre = 'Cardiología'),
 'CMP-45892', 'H.N. Almanzor Aguinaga - Consultorio 104'),
((SELECT id_usuario FROM usuarios WHERE correo = 'maria.rodriguez@essalud.gob.pe'),
 (SELECT id_especialidad FROM especialidades WHERE nombre = 'Pediatría'),
 'CMP-58214', 'Policlínico Naylamp - Consultorio 202')
ON CONFLICT (cmp) DO NOTHING;

-- 5. Inserción de Asegurado Base de EsSalud
INSERT INTO pacientes (dni, nombres, apellidos, fecha_nacimiento, genero, telefono, correo, direccion) VALUES
('74859612', 'Carlos Alberto', 'Mendoza Quispe', '1995-06-15', 'MASCULINO', '912345678', 'carlos.mendoza@email.com', 'Urb. Santa Victoria, Chiclayo - Lambayeque')
ON CONFLICT (dni) DO NOTHING;

-- 6. Generación Dinámica de Bloques de Horarios en Centros de Chiclayo
-- Dr. Juan Pérez (Hospital Almanzor Aguinaga - Turno Mañana)
INSERT INTO agendas_medicas (id_medico, fecha, hora_inicio, hora_fin, estado)
SELECT 
    m.id_medico,
    CURRENT_DATE + d.day_offset,
    h.hora_inicio,
    h.hora_fin,
    'DISPONIBLE'
FROM medicos m
CROSS JOIN (VALUES (1), (2), (3), (4), (5)) AS d(day_offset)
CROSS JOIN (
    VALUES 
        ('08:00:00'::TIME, '08:30:00'::TIME),
        ('08:30:00'::TIME, '09:00:00'::TIME),
        ('09:00:00'::TIME, '09:30:00'::TIME),
        ('09:30:00'::TIME, '10:00:00'::TIME),
        ('10:00:00'::TIME, '10:30:00'::TIME)
) AS h(hora_inicio, hora_fin)
WHERE m.cmp = 'CMP-45892';

-- Dra. María Rodríguez (Policlínico Naylamp - Turno Tarde)
INSERT INTO agendas_medicas (id_medico, fecha, hora_inicio, hora_fin, estado)
SELECT 
    m.id_medico,
    CURRENT_DATE + d.day_offset,
    h.hora_inicio,
    h.hora_fin,
    'DISPONIBLE'
FROM medicos m
CROSS JOIN (VALUES (1), (2), (3), (4), (5)) AS d(day_offset)
CROSS JOIN (
    VALUES 
        ('14:00:00'::TIME, '14:30:00'::TIME),
        ('14:30:00'::TIME, '15:00:00'::TIME),
        ('15:00:00'::TIME, '15:30:00'::TIME),
        ('15:30:00'::TIME, '16:00:00'::TIME),
        ('16:00:00'::TIME, '16:30:00'::TIME)
) AS h(hora_inicio, hora_fin)
WHERE m.cmp = 'CMP-58214';
