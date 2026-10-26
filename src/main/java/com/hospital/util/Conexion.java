package com.hospital.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Gestor centralizado de conexiones JDBC a PostgreSQL en Supabase.
 * Implementa el patrón Singleton / Factory Method para la obtención de conexiones.
 */
public class Conexion {

    private static final String HOST = "aws-0-us-west-2.pooler.supabase.com";
    private static final String PUERTO = "5432";
    private static final String BD = "postgres";
    private static final String USUARIO = "postgres.atavmmystvmtceybifur";
    
    // Contraseña por defecto o recuperada de variables de entorno para seguridad
    private static final String PASSWORD_DEFAULT = "BenjiU23244120!";
    
    private static final String URL = "jdbc:postgresql://" + HOST + ":" + PUERTO + "/" + BD + "?sslmode=require";

    static {
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("❌ Error: No se encontró el driver PostgreSQL JDBC en el classpath.");
            e.printStackTrace();
        }
    }

    private Conexion() {
        // Constructor privado para evitar instanciación
    }

    /**
     * Obtiene una nueva conexión a la base de datos PostgreSQL en Supabase.
     * @return Connection objeto de conexión JDBC activo.
     * @throws SQLException Si ocurre un error en la autenticación o enlace de red.
     */
    public static Connection obtener() throws SQLException {
        String envPassword = System.getenv("DB_PASSWORD");
        String password = (envPassword != null && !envPassword.trim().isEmpty()) ? envPassword : PASSWORD_DEFAULT;
        return DriverManager.getConnection(URL, USUARIO, password);
    }

    /**
     * Prueba el estado y conectividad con la base de datos remota.
     * @return true si la conexión fue exitosa, false en caso contrario.
     */
    public static boolean probar() {
        try (Connection conn = obtener()) {
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            System.err.println("⚠️ Nota de Conexión: " + e.getMessage());
            return false;
        }
    }

    public static String getUrl() {
        return URL;
    }

    public static String getUsuario() {
        return USUARIO;
    }
}
