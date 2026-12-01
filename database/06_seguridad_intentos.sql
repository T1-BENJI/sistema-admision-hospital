-- ============================================================================
-- PROYECTO: SISTEMA DE ADMISIÓN Y CITAS DE UN HOSPITAL
-- CURSO: INTEGRADOR I: SISTEMAS SOFTWARE
-- ARCHIVO: 06_seguridad_intentos.sql
-- DESCRIPCIÓN: Columnas para control de fuerza bruta y bloqueo de cuentas.
-- ============================================================================

ALTER TABLE usuarios 
    ADD COLUMN IF NOT EXISTS intentos_fallidos INT DEFAULT 0,
    ADD COLUMN IF NOT EXISTS bloqueado_hasta TIMESTAMPTZ DEFAULT NULL;

-- Asegurar tipo TIMESTAMPTZ para compatibilidad con zonas horarias (UTC vs América/Lima)
ALTER TABLE usuarios ALTER COLUMN bloqueado_hasta TYPE TIMESTAMPTZ;
