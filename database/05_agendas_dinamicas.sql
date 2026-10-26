-- ============================================================================
-- PROYECTO: SISTEMA DE ADMISIÓN Y CITAS - ESSALUD CHICLAYO
-- RED PRESTACIONAL LAMBAYEQUE
-- ARCHIVO: 05_agendas_dinamicas.sql
-- DESCRIPCIÓN: Generador dinámico de cupos médicos para HOY (CURRENT_DATE),
--              MAÑANA (CURRENT_DATE + 1) y los próximos 5 días hábiles.
--              Garantiza turnos reglamentarios de 4 horas en estado 'Disponible'.
-- ============================================================================

-- Función para generar cupos dinámicos en PostgreSQL
CREATE OR REPLACE FUNCTION generar_cupos_dinamicos()
RETURNS void AS $$
DECLARE
    med RECORD;
    dia_offset INT;
    fecha_turno DATE;
    dia_semana INT;
BEGIN
    -- Recorrer médicos activos de las especialidades principales (Medicina General, Pediatría, Cardiología)
    FOR med IN
        SELECT m.usuario_id, m.especialidad_id, 1 AS centro_id
        FROM medicos m
        JOIN especialidades e ON m.especialidad_id = e.id
        WHERE e.nombre IN ('Medicina General', 'Pediatría', 'Cardiología')
    LOOP
        -- Generar para hoy (0), mañana (1) y los siguientes 6 días calendario (asegurando 5 hábiles)
        FOR dia_offset IN 0..7 LOOP
            fecha_turno := CURRENT_DATE + dia_offset;
            dia_semana := EXTRACT(DOW FROM fecha_turno); -- 0 = Domingo

            -- Omitir domingos
            IF dia_semana <> 0 THEN
                -- Turno Mañana: 08:00 a 12:00 (240 min = 4 horas)
                INSERT INTO agendas_medicas (
                    medico_id, centro_id, fecha, hora_inicio, hora_fin,
                    estado_disponibilidad, cupo_maximo, pacientes_atendidos
                )
                SELECT
                    med.usuario_id,
                    med.centro_id,
                    fecha_turno,
                    '08:00:00'::TIME,
                    '12:00:00'::TIME,
                    'Disponible',
                    16,
                    0
                WHERE NOT EXISTS (
                    SELECT 1 FROM agendas_medicas
                    WHERE medico_id = med.usuario_id
                      AND fecha = fecha_turno
                      AND hora_inicio = '08:00:00'::TIME
                );

                -- Turno Tarde: 14:00 a 18:00 (240 min = 4 horas)
                INSERT INTO agendas_medicas (
                    medico_id, centro_id, fecha, hora_inicio, hora_fin,
                    estado_disponibilidad, cupo_maximo, pacientes_atendidos
                )
                SELECT
                    med.usuario_id,
                    CASE WHEN dia_offset % 2 = 1 THEN 2 ELSE med.centro_id END, -- Alternar Policlínico Naylamp
                    fecha_turno,
                    '14:00:00'::TIME,
                    '18:00:00'::TIME,
                    'Disponible',
                    16,
                    0
                WHERE NOT EXISTS (
                    SELECT 1 FROM agendas_medicas
                    WHERE medico_id = med.usuario_id
                      AND fecha = fecha_turno
                      AND hora_inicio = '14:00:00'::TIME
                );
            END IF;
        END LOOP;
    END LOOP;
END;
$$ LANGUAGE plpgsql;

-- Ejecución inmediata de la función generadora
SELECT generar_cupos_dinamicos();
