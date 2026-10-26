-- ============================================================================
-- PROYECTO: SISTEMA DE ADMISIÓN Y CITAS - ESSALUD CHICLAYO
-- RED PRESTACIONAL LAMBAYEQUE
-- ARCHIVO: 04_historias_clinicas.sql
-- DESCRIPCIÓN: Modelo de Historias Clínicas en 2 Niveles (Cabecera - Detalle).
--              Elimina modelos planos de notas o campos sueltos.
-- ============================================================================

-- 1. TABLA: historias_clinicas (Cabecera Permanente del Asegurado)
CREATE TABLE IF NOT EXISTS historias_clinicas (
    id SERIAL PRIMARY KEY,
    paciente_id UUID NOT NULL UNIQUE,
    numero_historia VARCHAR(50) NOT NULL UNIQUE,
    grupo_sanguineo VARCHAR(10) DEFAULT 'O+',
    alergias TEXT DEFAULT 'Ninguna conocida',
    enfermedades_cronicas TEXT DEFAULT 'Sin patologías crónicas registradas',
    fecha_apertura TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_historia_paciente FOREIGN KEY (paciente_id)
        REFERENCES usuarios(id) ON DELETE CASCADE
);

-- 2. TABLA: detalle_historial_clinico (Detalle de Atenciones y Consultas Médicas)
CREATE TABLE IF NOT EXISTS detalle_historial_clinico (
    id SERIAL PRIMARY KEY,
    historia_id INT NOT NULL,
    cita_id INT,
    medico_id UUID,
    fecha_atencion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    motivo_consulta TEXT NOT NULL,
    sintomas TEXT,
    diagnostico TEXT NOT NULL,
    tratamiento TEXT NOT NULL,
    receta_indicaciones TEXT,
    requiere_derivacion BOOLEAN DEFAULT FALSE,
    especialidad_derivada VARCHAR(150),
    estado_atencion VARCHAR(30) DEFAULT 'Finalizada',
    CONSTRAINT fk_detalle_historia FOREIGN KEY (historia_id)
        REFERENCES historias_clinicas(id) ON DELETE CASCADE,
    CONSTRAINT fk_detalle_cita FOREIGN KEY (cita_id)
        REFERENCES citas(id) ON DELETE SET NULL,
    CONSTRAINT fk_detalle_medico FOREIGN KEY (medico_id)
        REFERENCES usuarios(id) ON DELETE SET NULL
);

-- 3. Índices de optimización para búsquedas clínicas
CREATE INDEX IF NOT EXISTS idx_historia_paciente_id ON historias_clinicas(paciente_id);
CREATE INDEX IF NOT EXISTS idx_historia_numero ON historias_clinicas(numero_historia);
CREATE INDEX IF NOT EXISTS idx_detalle_historia_id ON detalle_historial_clinico(historia_id);
CREATE INDEX IF NOT EXISTS idx_detalle_cita_id ON detalle_historial_clinico(cita_id);
CREATE INDEX IF NOT EXISTS idx_detalle_fecha_atencion ON detalle_historial_clinico(fecha_atencion DESC);
CREATE INDEX IF NOT EXISTS idx_detalle_diagnostico ON detalle_historial_clinico(diagnostico);

-- 4. Ampliación y reglas de cupos en agendas_medicas
ALTER TABLE agendas_medicas
    ADD COLUMN IF NOT EXISTS pacientes_atendidos INT DEFAULT 0,
    ADD COLUMN IF NOT EXISTS cupo_maximo INT DEFAULT 15;

-- 5. Asegurar columna genero / sexo en tabla pacientes
ALTER TABLE pacientes
    ADD COLUMN IF NOT EXISTS genero VARCHAR(20) DEFAULT 'NO ESPECIFICADO';

-- 6. Inserción de Cabeceras de Historias Clínicas para Asegurados Base
INSERT INTO historias_clinicas (paciente_id, numero_historia, grupo_sanguineo, alergias, enfermedades_cronicas, fecha_apertura)
VALUES
(
    'd965219e-48ef-4d52-a345-5fc03e631ffe',
    'HC-74859612',
    'O+',
    'Rinitis alérgica estacional. Sin alergia a penicilina.',
    'Hipertensión arterial esencial grado 1 compensada.',
    '2024-01-15 08:30:00'
),
(
    '5c03d20a-26aa-4a5f-8a24-6dc408869334',
    'HC-70000001',
    'A+',
    'Ninguna conocida',
    'Diabetes Mellitus tipo 2 - En tratamiento farmacológico oral.',
    '2024-03-10 09:15:00'
),
(
    'd5239fb0-a9b9-43dd-a6c2-86f608450a18',
    'HC-70000002',
    'B+',
    'Alergia a mariscos y sulfas',
    'Asma bronquial leve persistente e hipotiroidismo subclínico.',
    '2024-05-20 11:00:00'
),
(
    '914bd2f5-fc52-4a24-adc0-a8ce03508aae',
    'HC-70000003',
    'O-',
    'Alergia severa a penicilina y analgésicos AINEs (ibuprofeno, naproxeno)',
    'Gastritis crónica superficial y reflujo gastroesofágico.',
    '2024-06-12 16:45:00'
)
ON CONFLICT (paciente_id) DO UPDATE SET
    grupo_sanguineo = EXCLUDED.grupo_sanguineo,
    alergias = EXCLUDED.alergias,
    enfermedades_cronicas = EXCLUDED.enfermedades_cronicas;

-- 7. Inserción de Detalles de Consulta Médica Histórica (CIE-10 formal)
INSERT INTO detalle_historial_clinico (
    historia_id, cita_id, medico_id, fecha_atencion, motivo_consulta, sintomas,
    diagnostico, tratamiento, receta_indicaciones, requiere_derivacion, especialidad_derivada, estado_atencion
)
SELECT 
    h.id,
    NULL,
    '457432b4-e6b1-4953-a9d4-7858dde46af2'::UUID,
    CURRENT_TIMESTAMP - INTERVAL '15 days',
    'Control de rutina de hipertensión arterial y triaje ambulatorio',
    'Cefalea occipital leve vespertina y fatiga tras jornada laboral',
    'I10 Hipertensión arterial esencial primaria compensada',
    'Dieta hiposódica estricta, hidratación oral 2L/día y caminata 30 min diarios.',
    'Losartán 50mg V.O. cada 24 horas por 30 días.',
    false,
    NULL,
    'Finalizada'
FROM historias_clinicas h
WHERE h.numero_historia = 'HC-74859612'
AND NOT EXISTS (SELECT 1 FROM detalle_historial_clinico WHERE historia_id = h.id);

INSERT INTO detalle_historial_clinico (
    historia_id, cita_id, medico_id, fecha_atencion, motivo_consulta, sintomas,
    diagnostico, tratamiento, receta_indicaciones, requiere_derivacion, especialidad_derivada, estado_atencion
)
SELECT 
    h.id,
    NULL,
    '457432b4-e6b1-4953-a9d4-7858dde46af2'::UUID,
    CURRENT_TIMESTAMP - INTERVAL '5 days',
    'Evaluación médica por dolor torácico esporádico y palpitaciones',
    'Opresión precordial tras esfuerzo físico y disnea leve',
    'I20.9 Angina de pecho no especificada / Descarte cardiológico',
    'Reposo relativo, evitar esfuerzo físico vigoroso y régimen cardiosaludable.',
    'Aspirina 100mg cada 24h V.O. tras almuerzo.',
    true,
    'Cardiología (Dra. Rosa García Vega)',
    'Finalizada'
FROM historias_clinicas h
WHERE h.numero_historia = 'HC-74859612'
AND (SELECT COUNT(*) FROM detalle_historial_clinico WHERE historia_id = h.id) < 2;
