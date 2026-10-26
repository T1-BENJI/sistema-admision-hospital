# ANEXO TÉCNICO: ARQUITECTURA Y PRINCIPIOS DE DISEÑO (APF3)

**Proyecto:** Sistema de Admisión y Citas de un Hospital  
**Curso:** Integrador I: Sistemas Software  
**Fecha:** Octubre 2026  
**Tecnologías Clave:** Java 17 LTS, Maven, PostgreSQL (Supabase), Apache POI, Logback / SLF4J, Google Guava, JUnit 5  

---

## 1. Arquitectura de Software: Patrón MVC y DAO con Supabase

El sistema está estructurado bajo una arquitectura por capas basada en el patrón de diseño arquitectónico **Model-View-Controller (MVC)** complementado con el patrón de persistencia **Data Access Object (DAO)**. Esta separación desacopla la interacción con el usuario, la lógica de negocio, las estructuras de datos y el acceso a la base de datos relacional alojada en **Supabase (PostgreSQL Cloud)**.

### 1.1 Diagrama de Capas y Flujo de Interacción

```mermaid
flowchart TD
    subgraph PRESENTATION ["1. Capa de Presentación (View / UI)"]
        UI["Main Console / Menú Interactivo"]
        REP["Reportes en Excel (Apache POI)"]
    end

    subgraph CONTROLLER ["2. Capa de Controladores (Controller)"]
        CC["CitaControlador"]
        AC["AdmisionControlador"]
        MC["MedicoControlador"]
    end

    subgraph MODEL ["3. Capa de Modelo / Dominio (Model)"]
        M_CITA["Cita"]
        M_PAC["Paciente"]
        M_MED["Medico"]
        M_AGE["AgendaMedica"]
        M_HC["HistoriaClinica"]
    end

    subgraph PERSISTENCE ["4. Capa de Acceso a Datos (DAO)"]
        DAO_CITA["CitaDAO"]
        DAO_PAC["PacienteDAO"]
        DAO_MED["MedicoDAO"]
        DAO_AGE["AgendaDAO"]
        DAO_HC["HistoriaClinicaDAO"]
        UTIL_CON["Conexion (JDBC Pool / Driver)"]
    end

    subgraph DATABASE ["5. Base de Datos en la Nube"]
        SUPABASE[("Supabase PostgreSQL Cloud")]
    end

    %% Relaciones Capa Presentación -> Controladores
    UI -->|Petición del Usuario| CC
    UI -->|Petición de Admisión| AC
    UI -->|Gestión Médicos| MC
    CC -->|Exportar Datos| REP

    %% Controladores -> Modelos y DAOs
    CC -->|Instancia / Valida| M_CITA
    CC -->|Invoca Persistencia| DAO_CITA
    CC -->|Verifica Cupos| DAO_AGE

    AC -->|Instancia / Valida| M_PAC
    AC -->|Registra Paciente| DAO_PAC
    AC -->|Crea Historia| DAO_HC

    MC -->|Consulta Médicos| DAO_MED

    %% DAOs -> Modelos
    DAO_CITA -.->|Mapea ResultSet a| M_CITA
    DAO_PAC -.->|Mapea ResultSet a| M_PAC
    DAO_MED -.->|Mapea ResultSet a| M_MED
    DAO_AGE -.->|Mapea ResultSet a| M_AGE
    DAO_HC -.->|Mapea ResultSet a| M_HC

    %% DAOs -> Utilidad de Conexión
    DAO_CITA -->|Obtiene Conexión| UTIL_CON
    DAO_PAC -->|Obtiene Conexión| UTIL_CON
    DAO_MED -->|Obtiene Conexión| UTIL_CON
    DAO_AGE -->|Obtiene Conexión| UTIL_CON
    DAO_HC -->|Obtiene Conexión| UTIL_CON

    %% Utilidad -> Supabase
    UTIL_CON ==>|JDBC SSL Connection| SUPABASE
```

### 1.2 Descripción del Flujo Operativo

1. **Petición del Usuario (Vista):** El usuario solicita una acción (e.g., agendar cita, registrar paciente, exportar citas del día) a través de la interfaz de consola o submenú.
2. **Coordinación y Reglas de Negocio (Controlador):** El controlador correspondiente (`CitaControlador`, `AdmisionControlador`) valida las entradas mediante defensas (Google Guava / validaciones de formato) y aplica las restricciones del dominio (e.g., horario dentro del turno, disponibilidad de cupos).
3. **Representación de Datos (Modelo):** Se instancian las entidades de negocio (`Cita`, `Paciente`, `AgendaMedica`) garantizando la integridad de su estado interno.
4. **Persistencia Transaccional (DAO):** El DAO ejecuta sentencias SQL parametrizadas (`PreparedStatement`) sobre la conexión obtenida de `Conexion.java`, previniendo inyecciones SQL y gestionando transacciones.
5. **Almacenamiento (Supabase):** Las tablas relacionales en PostgreSQL ejecutan las restricciones de integridad referencial (claves primarias, foráneas, índices de búsqueda y secuencias).
6. **Respuesta al Usuario:** El DAO mapea los `ResultSet` a objetos Java y el controlador entrega el resultado a la vista o genera el archivo físico Excel vía `ReporteExcel`.

---

## 2. Aplicación de Principios SOLID en el Diseño

El proyecto incorpora los principios de ingeniería de software **SOLID** para asegurar alta cohesión, bajo acoplamiento y facilidad de mantenimiento.

```mermaid
classDiagram
    class CitaControlador {
        -CitaDAO citaDAO
        -AgendaDAO agendaDAO
        -PacienteDAO pacienteDAO
        -Logger logger
        +agendarCita(Cita nuevaCita) boolean
        +cancelarCita(int idCita) boolean
        +listarCitasPorPaciente(int idPaciente) List~Cita~
        +exportarCitasAExcel(String rutaArchivo) boolean
    }

    class CitaDAO {
        +insertar(Cita cita) boolean
        +actualizar(Cita cita) boolean
        +eliminar(int id) boolean
        +buscarPorId(int id) Optional~Cita~
        +listarTodas() List~Cita~
        +listarPorFecha(LocalDate fecha) List~Cita~
    }

    class Cita {
        -int idCita
        -int idPaciente
        -int idMedico
        -int idEspecialidad
        -LocalDate fecha
        -LocalTime hora
        -String estado
        -String motivo
        +validarHorarioAtencion() boolean
        +cambiarEstado(String nuevoEstado) void
    }

    class ReporteExcel {
        +generarReporteCitas(List~Cita~ citas, String rutaDestino) void
        -crearEstiloEncabezado(Workbook wb) CellStyle
        -crearEstiloDatos(Workbook wb) CellStyle
    }

    class Conexion {
        -String URL
        -String USER
        -String PASSWORD
        +getConexion() Connection
        +cerrarRecursos(Connection, Statement, ResultSet) void
    }

    class AdmisionControlador {
        -PacienteDAO pacienteDAO
        -HistoriaClinicaDAO hcDAO
        +registrarNuevoPaciente(Paciente p) boolean
        +buscarPacientePorDni(String dni) Optional~Paciente~
    }

    class PacienteDAO {
        +insertar(Paciente paciente) boolean
        +buscarPorDni(String dni) Optional~Paciente~
        +actualizar(Paciente paciente) boolean
    }

    %% Relaciones de dependencia y colaboración
    CitaControlador ..> CitaDAO : USA (Persistencia)
    CitaControlador ..> Cita : GESTIONA (Dominio)
    CitaControlador ..> ReporteExcel : DELEGA EXPORTACION
    CitaDAO ..> Conexion : SOLICITA CONEXION
    CitaDAO ..> Cita : MAPEA / RETORNA
    AdmisionControlador ..> PacienteDAO : USA (Persistencia)
    PacienteDAO ..> Conexion : SOLICITA CONEXION
```

### 2.1 Justificación Detallada de Principios SOLID

| Principio | Aplicación en el Proyecto | Beneficio Obtenido |
| :--- | :--- | :--- |
| **S - Single Responsibility Principle (SRP)** | - `CitaControlador`: Su única responsabilidad es orquestar la lógica de negocio de citas hospitalarias.<br>- `CitaDAO`: Su única responsabilidad es ejecutar operaciones SQL CRUD sobre la tabla `citas`.<br>- `ReporteExcel`: Responsabilidad exclusiva de dar formato y escribir documentos `.xlsx` con Apache POI.<br>- `Conexion`: Responsabilidad exclusiva de inicializar el driver JDBC y proveer conexiones activas a Supabase. | Evita clases monolíticas "God Object". Si cambia la librería de reportes de Excel o el motor de base de datos, los controladores no se ven afectados. |
| **O - Open/Closed Principle (OCP)** | Las entidades del modelo (`Cita`, `Paciente`, `HistoriaClinica`) y los servicios de reporte están diseñados para ser extendidos sin modificar el código cliente (e.g., nuevos formatos de exportación como PDF o CSV reutilizan la misma capa controladora). | El sistema es extensible ante nuevos requerimientos de admisión sin arriesgar regresiones en la lógica existente. |
| **L - Liskov Substitution Principle (LSP)** | Las entidades de dominio respetan sus contratos de validación e invariantes. Cualquier especialización de modelo o DAOs puede ser utilizada donde se espere su abstracción sin alterar la correctitud del programa. | Predictibilidad en la ejecución de pruebas unitarias TDD y estabilidad del flujo. |
| **I - Interface Segregation Principle (ISP)** | En lugar de un único DAO global con decenas de métodos para todas las entidades, cada aggregate tiene su propio DAO especializado (`CitaDAO`, `PacienteDAO`, `AgendaDAO`, `MedicoDAO`, `HistoriaClinicaDAO`). | Los módulos solo dependen de los métodos que realmente necesitan, reduciendo acoplamiento innecesario. |
| **D - Dependency Inversion Principle (DIP)** | Los controladores interactúan con capas DAO delimitadas y no manejan detalles de bajo nivel como sockets TCP, URLs de red o cadenas de conexión directas, las cuales quedan encapsuladas en `Conexion.java` y configuraciones parametrizadas. | Facilita el desacoplamiento técnico y la creación de pruebas unitarias y de integración controladas. |

---

## 3. Matriz de Componentes del Sistema

| Capa | Paquete | Componentes Principales | Responsabilidad Primaria |
| :--- | :--- | :--- | :--- |
| **Vista** | `com.hospital` | `Main.java` | Menú interactivo por consola y captura de comandos del usuario. |
| **Controlador** | `com.hospital.controlador` | `CitaControlador`, `AdmisionControlador`, `MedicoControlador` | Validación, reglas de negocio, manejo de transacciones y respuesta a la vista. |
| **Modelo** | `com.hospital.modelo` | `Cita`, `Paciente`, `Medico`, `AgendaMedica`, `HistoriaClinica`, `DetalleHistoria` | Entidades POJO con encapsulamiento, atributos, constructores y getters/setters. |
| **DAO** | `com.hospital.dao` | `CitaDAO`, `PacienteDAO`, `MedicoDAO`, `AgendaDAO`, `HistoriaClinicaDAO`, etc. | Sentencias SQL parametrizadas, control de excepciones `SQLException` y mapeo a objetos. |
| **Utilidades** | `com.hospital.util` | `Conexion.java`, `ReporteExcel.java` | Gestión del ciclo de vida de conexiones JDBC a Supabase y generación de reportes POI. |

---

## 4. Evidencia de Pruebas Unitarias (TDD) y Documentación Técnica

- **Framework de Pruebas:** JUnit 5 Jupiter Engine ejecutado vía `mvn clean test`.
- **Cobertura de Pruebas Unitarias:**
  * `PacienteTest`: Validación de DNI (8 dígitos), nombres obligatorios, unicidad y atributos de contacto.
  * `CitaTest`: Validación de rangos de fechas válidas, estados permitidos (`PENDIENTE`, `CONFIRMADA`, `CANCELADA`), persistencia simulada y exportación exitosa a Excel mediante `ReporteExcel`.
- **Documentación Javadoc:** Generada automáticamente en `target/site/apidocs` cumpliendo el estándar de la especificación Java 17.
