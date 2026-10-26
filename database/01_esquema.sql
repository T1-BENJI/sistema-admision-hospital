-- ============================================================================
-- PROYECTO: SISTEMA DE ADMISIÓN Y CITAS DE UN HOSPITAL
-- CURSO: INTEGRADOR I: SISTEMAS SOFTWARE
-- ARCHIVO: 01_esquema.sql
-- DESCRIPCIÓN: Creación de estructura de tablas y relaciones referenciales.
-- ============================================================================

-- Limpieza de tablas previas (en orden inverso de dependencia)
DROP TABLE IF EXISTS notificaciones CASCADE;
DROP TABLE IF EXISTS citas CASCADE;
DROP TABLE IF EXISTS agendas_medicas CASCADE;
DROP TABLE IF EXISTS pacientes CASCADE;
DROP TABLE IF EXISTS medicos CASCADE;
DROP TABLE IF EXISTS especialidades CASCADE;
DROP TABLE IF EXISTS usuarios CASCADE;
DROP TABLE IF EXISTS roles CASCADE;

-- 1. TABLA: roles
CREATE TABLE roles (
    id_rol SERIAL PRIMARY KEY,
    nombre VARCHAR(50) NOT NULL UNIQUE,
    descripcion TEXT,
    fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 2. TABLA: usuarios
CREATE TABLE usuarios (
    id_usuario SERIAL PRIMARY KEY,
    id_rol INT NOT NULL REFERENCES roles(id_rol) ON DELETE RESTRICT,
    nombre_completo VARCHAR(150) NOT NULL,
    correo VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    telefono VARCHAR(20),
    activo BOOLEAN DEFAULT TRUE,
    fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 3. TABLA: especialidades
CREATE TABLE especialidades (
    id_especialidad SERIAL PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL UNIQUE,
    descripcion TEXT,
    activo BOOLEAN DEFAULT TRUE,
    fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 4. TABLA: medicos
CREATE TABLE medicos (
    id_medico SERIAL PRIMARY KEY,
    id_usuario INT NOT NULL UNIQUE REFERENCES usuarios(id_usuario) ON DELETE CASCADE,
    id_especialidad INT NOT NULL REFERENCES especialidades(id_especialidad) ON DELETE RESTRICT,
    cmp VARCHAR(20) NOT NULL UNIQUE, -- Código del Colegio Médico del Perú
    consultorio VARCHAR(50) NOT NULL,
    fecha_registro TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 5. TABLA: pacientes
CREATE TABLE pacientes (
    id_paciente SERIAL PRIMARY KEY,
    dni VARCHAR(15) NOT NULL UNIQUE,
    nombres VARCHAR(100) NOT NULL,
    apellidos VARCHAR(100) NOT NULL,
    fecha_nacimiento DATE,
    genero VARCHAR(20),
    telefono VARCHAR(20),
    correo VARCHAR(100),
    direccion TEXT,
    fecha_registro TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 6. TABLA: agendas_medicas (Bloques de disponibilidad para citas)
CREATE TABLE agendas_medicas (
    id_agenda SERIAL PRIMARY KEY,
    id_medico INT NOT NULL REFERENCES medicos(id_medico) ON DELETE CASCADE,
    fecha DATE NOT NULL,
    hora_inicio TIME NOT NULL,
    hora_fin TIME NOT NULL,
    estado VARCHAR(20) DEFAULT 'DISPONIBLE', -- DISPONIBLE, RESERVADO, CANCELADO, BLOQUEADO
    fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 7. TABLA: citas
CREATE TABLE citas (
    id_cita SERIAL PRIMARY KEY,
    codigo_cita VARCHAR(30) NOT NULL UNIQUE,
    id_paciente INT NOT NULL REFERENCES pacientes(id_paciente) ON DELETE RESTRICT,
    id_medico INT NOT NULL REFERENCES medicos(id_medico) ON DELETE RESTRICT,
    id_agenda INT NOT NULL REFERENCES agendas_medicas(id_agenda) ON DELETE RESTRICT,
    fecha_cita DATE NOT NULL,
    hora_cita TIME NOT NULL,
    motivo_consulta TEXT,
    estado VARCHAR(20) DEFAULT 'PENDIENTE', -- PENDIENTE, CONFIRMADA, ATENDIDA, CANCELADA, REPROGRAMADA
    fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 8. TABLA: notificaciones (Cola de envíos para confirmaciones y recordatorios)
CREATE TABLE notificaciones (
    id_notificacion SERIAL PRIMARY KEY,
    id_paciente INT NOT NULL REFERENCES pacientes(id_paciente) ON DELETE CASCADE,
    id_cita INT REFERENCES citas(id_cita) ON DELETE SET NULL,
    tipo VARCHAR(50) NOT NULL, -- CONFIRMACION_CITA, RECORDATORIO_CITA, CANCELACION_CITA
    mensaje TEXT NOT NULL,
    destinatario_contacto VARCHAR(100) NOT NULL, -- Email o teléfono destino
    estado_envio VARCHAR(20) DEFAULT 'PENDIENTE', -- PENDIENTE, ENVIADO, FALLIDO
    fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    fecha_envio TIMESTAMP
);
