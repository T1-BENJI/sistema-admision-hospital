# 🏥 Sistema de Admisión y Citas de un Hospital

Proyecto universitario desarrollado para el curso **Integrador I: Sistemas Software**.  
Implementado bajo la arquitectura **MVC + DAO** con **Java Estándar (Java 17)**, **JDBC Puro (`PreparedStatement`)**, persistencia en la nube con **PostgreSQL en Supabase**, gestión de construcción mediante **Apache Maven** y frontend web responsivo con **Bootstrap 4** y **AdminLTE 3**.

---

## Arquitectura del Sistema (MVC + DAO)

El sistema sigue una estricta separación de responsabilidades en capas desacopladas sin dependencias de frameworks pesados:

```
src/
├── main/
│   ├── java/com/hospital/
│   │   ├── controlador/          # Capa Controlador (Lógica de Negocio y Transacciones)
│   │   │   ├── AdmisionControlador.java
│   │   │   └── CitaControlador.java
│   │   ├── dao/                  # Capa DAO (Data Access Object - JDBC Puro)
│   │   │   ├── AgendaDAO.java
│   │   │   ├── CitaDAO.java
│   │   │   ├── EspecialidadDAO.java
│   │   │   ├── NotificacionDAO.java
│   │   │   ├── PacienteDAO.java
│   │   │   └── UsuarioDAO.java
│   │   ├── modelo/               # Capa Modelo (Entidades POJO del Dominio)
│   │   │   ├── AgendaMedica.java
│   │   │   ├── Cita.java
│   │   │   ├── Especialidad.java
│   │   │   ├── Medico.java
│   │   │   ├── Notificacion.java
│   │   │   ├── Paciente.java
│   │   │   ├── Rol.java
│   │   │   └── Usuario.java
│   │   ├── util/                 # Conectividad y Utilidades
│   │   │   └── Conexion.java
│   │   └── Main.java             # Consola de Pruebas y Validación del Backend
│   └── webapp/                   # Frontend Web y Panel Administrativo
│       ├── index.html            # Portal Principal de Inicio
│       ├── assets/
│       │   ├── css/
│       │   │   ├── custom-admin.css
│       │   │   └── style.css
│       │   └── js/
│       │       ├── main.js
│       │       └── supabase-client.js
│       └── views/
│           ├── admin/            # Panel Administrativo (AdminLTE 3)
│           │   ├── admision.html
│           │   ├── agendas.html
│           │   └── dashboard.html
│           └── web/              # Portal de Pacientes
│               └── agendar.html
database/                         # Scripts de Base de Datos PostgreSQL
├── 01_esquema.sql
├── 02_mejoras.sql
└── 03_datos_prueba.sql
pom.xml                           # Descriptor de Construcción Maven
```

---

## Base de Datos (PostgreSQL en Supabase)

Los scripts SQL ubicados en la carpeta `/database` deben ejecutarse en el siguiente orden secuencial en el SQL Editor de Supabase:

1. **`database/01_esquema.sql`**:  
   Crea las 8 tablas relacionales: `roles`, `usuarios`, `especialidades`, `medicos`, `pacientes`, `agendas_medicas`, `citas` y `notificaciones`.
2. **`database/02_mejoras.sql`**:  
   Aplica restricciones de integridad `CHECK`, estados válidos, el índice único parcial `uq_cita_agenda_activa` (que evita a nivel de motor de BD el doble agendamiento concurrente) e índices optimizados de búsqueda (`idx_agenda_busqueda`, `idx_citas_paciente`, `idx_notif_pendientes`).
3. **`database/03_datos_prueba.sql`**:  
   Puebla el catálogo de roles, especialidades (Cardiología, Pediatría, Medicina General), usuarios médicos y genera dinámicamente bloques horarios de atención para los próximos días.

---

## Configuración y Conexión

La configuración JDBC a Supabase se encuentra centralizada en `src/main/java/com/hospital/util/Conexion.java`:

- **Host:** `aws-0-us-west-2.pooler.supabase.com`
- **Puerto:** `5432`
- **Base de Datos:** `postgres`
- **Usuario:** `postgres.atavmmystvmtceybifur`
- **SSL Mode:** `require`

>  **Nota de Seguridad:**  
> Puedes establecer la contraseña mediante la variable de entorno `DB_PASSWORD` o editando la constante en `Conexion.java`.
> ```powershell
> $env:DB_PASSWORD = "TU_PASSWORD_DE_SUPABASE"
> ```

---

##  Compilación y Ejecución con Maven

### 1. Compilar el proyecto
```bash
mvn clean compile
```

### 2. Ejecutar la consola de prueba de arquitectura (`Main.java`)
```bash
mvn exec:java
```

El programa ejecutará en secuencia:
1. 🔹 Verificación de conectividad con Supabase.
2. 🔹 Admisión y verificación de paciente por DNI.
3. 🔹 Consulta de especialidades y cupos de agenda médica.
4. 🔹 Agendamiento atómico de cita médica (`conn.setAutoCommit(false)` con `commit`/`rollback`).
5. 🔹 Generación y verificación de la notificación en cola.

---

##  Visualización Frontend

Para ver las interfaces de usuario:
- **Portal de Pacientes e Inicio:** Abre [src/main/webapp/index.html](file:///c:/Users/benyi/OneDrive/Documentos/CLASES%20UTP/INTEGRADOR%201/sistema-admision-hospital/src/main/webapp/index.html) en tu navegador web.
- **Formulario de Agendamiento:** [src/main/webapp/views/web/agendar.html](file:///c:/Users/benyi/OneDrive/Documentos/CLASES%20UTP/INTEGRADOR%201/sistema-admision-hospital/src/main/webapp/views/web/agendar.html)
- **Panel Administrativo Dashboard:** [src/main/webapp/views/admin/dashboard.html](file:///c:/Users/benyi/OneDrive/Documentos/CLASES%20UTP/INTEGRADOR%201/sistema-admision-hospital/src/main/webapp/views/admin/dashboard.html)
- **Módulo de Admisión:** [src/main/webapp/views/admin/admision.html](file:///c:/Users/benyi/OneDrive/Documentos/CLASES%20UTP/INTEGRADOR%201/sistema-admision-hospital/src/main/webapp/views/admin/admision.html)
- **Gestión de Agendas Médicas:** [src/main/webapp/views/admin/agendas.html](file:///c:/Users/benyi/OneDrive/Documentos/CLASES%20UTP/INTEGRADOR%201/sistema-admision-hospital/src/main/webapp/views/admin/agendas.html)
