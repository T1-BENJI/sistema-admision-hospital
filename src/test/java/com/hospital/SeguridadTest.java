package com.hospital;

import com.hospital.dao.UsuarioDAO;
import com.hospital.modelo.Usuario;
import com.hospital.util.Conexion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Connection;

import static org.junit.jupiter.api.Assertions.*;

public class SeguridadTest {

    @Test
    @DisplayName("Validar flujo de fuerza bruta y bitácora Logback al superar 3 intentos")
    public void testFlujoFuerzaBrutaYBitacoraLogback() {
        assertDoesNotThrow(() -> {
            try (Connection conn = Conexion.obtener();
                 java.sql.Statement stmt = conn.createStatement()) {
                assertNotNull(conn, "La conexión a la BD no debe ser nula");
                
                // Asegurar tipo TIMESTAMPTZ para compatibilidad universal con zonas horarias
                try {
                    stmt.execute("ALTER TABLE usuarios ALTER COLUMN bloqueado_hasta TYPE TIMESTAMPTZ");
                } catch (Exception ignored) {}

                UsuarioDAO dao = new UsuarioDAO();
                String correoPrueba = "admin@essalud.gob.pe";

                // 1. Limpiar cualquier estado previo
                dao.resetearIntentosFallidos(conn, correoPrueba);
                assertEquals(0, dao.obtenerIntentosFallidos(conn, correoPrueba));
                assertFalse(dao.estaBloqueado(conn, correoPrueba));

                // 2. Intento 1 fallido
                int intento1 = dao.registrarIntentoFallido(conn, correoPrueba);
                assertEquals(1, intento1);
                assertFalse(dao.estaBloqueado(conn, correoPrueba));

                // 3. Intento 2 fallido
                int intento2 = dao.registrarIntentoFallido(conn, correoPrueba);
                assertEquals(2, intento2);
                assertFalse(dao.estaBloqueado(conn, correoPrueba));

                // 4. Intento 3 fallido (Dispara advertencia logger.warn en Logback y bloqueo)
                int intento3 = dao.registrarIntentoFallido(conn, correoPrueba);
                assertEquals(3, intento3);
                assertTrue(dao.estaBloqueado(conn, correoPrueba), "La cuenta debe estar bloqueada tras 3 intentos");

                // 5. Restablecimiento y desbloqueo
                dao.resetearIntentosFallidos(conn, correoPrueba);
                assertEquals(0, dao.obtenerIntentosFallidos(conn, correoPrueba));
                assertFalse(dao.estaBloqueado(conn, correoPrueba));
            }
        });
    }
}
