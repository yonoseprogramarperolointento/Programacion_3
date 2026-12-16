package pit2027;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Persistencia sencilla y acotada de alquileres en SQLite mediante JDBC (actividad opcional RF-O1).
 * Utiliza una única tabla {@code alquileres} coherente con los datos del dominio,
 * compatible con Java 8 e inspeccionable directamente desde DBeaver.
 */
public class PersistenciaAlquileresSqlite {

    public static final String RUTA_DEFECTO = "alquileres.db";

    private static final String SQL_CREAR_TABLA =
            "CREATE TABLE IF NOT EXISTS alquileres ("
            + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
            + "dni_cliente TEXT NOT NULL, "
            + "nombre_cliente TEXT NOT NULL, "
            + "matricula_vehiculo TEXT NOT NULL, "
            + "tipo_vehiculo TEXT NOT NULL, "
            + "fecha_inicio TEXT NOT NULL, "
            + "fecha_fin TEXT NOT NULL, "
            + "devuelto INTEGER NOT NULL DEFAULT 0"
            + ")";

    private static final String SQL_INSERTAR =
            "INSERT INTO alquileres "
            + "(dni_cliente, nombre_cliente, matricula_vehiculo, tipo_vehiculo, fecha_inicio, fecha_fin, devuelto) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_CONSULTAR =
            "SELECT dni_cliente, matricula_vehiculo, fecha_inicio, fecha_fin "
            + "FROM alquileres ORDER BY id ASC";

    private static final String SQL_MATRICULAS_ACTIVAS =
            "SELECT DISTINCT matricula_vehiculo FROM alquileres WHERE devuelto = 0";

    private static final String SQL_MARCAR_DEVUELTO =
            "UPDATE alquileres SET devuelto = 1 WHERE matricula_vehiculo = ? AND devuelto = 0";

    private static final String SQL_CONTAR = "SELECT COUNT(*) FROM alquileres";

    private final String rutaBaseDatos;
    private final String urlJdbc;

    /**
     * Crea un manejador SQLite apuntando al fichero de base de datos indicado.
     *
     * @param rutaBaseDatos ruta del fichero SQLite (por ejemplo, {@code alquileres.db})
     * @throws IllegalArgumentException si la ruta es nula o vacía
     */
    public PersistenciaAlquileresSqlite(String rutaBaseDatos) {
        if (rutaBaseDatos == null || rutaBaseDatos.trim().isEmpty()) {
            throw new IllegalArgumentException("La ruta de la base de datos SQLite no puede estar vacía.");
        }
        this.rutaBaseDatos = rutaBaseDatos.trim();
        this.urlJdbc = "jdbc:sqlite:" + this.rutaBaseDatos;
    }

    public String getRutaBaseDatos() {
        return rutaBaseDatos;
    }

    private Connection abrirConexion() throws SQLException {
        return DriverManager.getConnection(urlJdbc);
    }

    /**
     * Crea la tabla {@code alquileres} si aún no existe y asegura la columna {@code devuelto}
     * en bases de datos creadas previamente.
     *
     * @throws SQLException si ocurre un error al conectar o ejecutar la sentencia DDL
     */
    public void inicializarTabla() throws SQLException {
        try (Connection conn = abrirConexion()) {
            asegurarEsquema(conn);
        }
    }

    private void asegurarEsquema(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute(SQL_CREAR_TABLA);
        }
        // Migración ligera: añade la columna 'devuelto' si el fichero .db venía de una versión anterior
        boolean tieneColumnaDevuelto = false;
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("PRAGMA table_info(alquileres)")) {
            while (rs.next()) {
                if ("devuelto".equalsIgnoreCase(rs.getString("name"))) {
                    tieneColumnaDevuelto = true;
                    break;
                }
            }
        }
        if (!tieneColumnaDevuelto) {
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("ALTER TABLE alquileres ADD COLUMN devuelto INTEGER NOT NULL DEFAULT 0");
            }
        }
    }

    /**
     * Guarda un nuevo alquiler en la tabla {@code alquileres} de SQLite.
     *
     * @param alquiler alquiler válido con cliente, vehículo y fechas no nulas
     * @throws SQLException si ocurre un error de acceso o escritura en SQLite
     * @throws IllegalArgumentException si el alquiler es nulo o incompleto
     */
    public void guardarAlquiler(Alquiler alquiler) throws SQLException {
        validarAlquiler(alquiler);
        // try-with-resources cierra Connection y PreparedStatement automáticamente; '?' evita inyección SQL
        try (Connection conn = abrirConexion()) {
            asegurarEsquema(conn);
            try (PreparedStatement ps = conn.prepareStatement(SQL_INSERTAR)) {
                rellenarInsert(ps, alquiler, false);
                ps.executeUpdate();
            }
        }
    }

    /**
     * Guarda una lista completa de alquileres en SQLite dentro de una única transacción.
     * Si falla cualquier registro, se deshace la transacción completa ({@code rollback}).
     *
     * @param alquileres lista de alquileres a insertar
     * @return número de registros insertados
     * @throws SQLException si ocurre un error al escribir en SQLite
     * @throws IllegalArgumentException si la lista es nula o contiene un alquiler inválido
     */
    public int guardarAlquileres(List<Alquiler> alquileres) throws SQLException {
        if (alquileres == null) {
            throw new IllegalArgumentException("La lista de alquileres no puede ser nula.");
        }
        // Validación previa en memoria antes de abrir transacción en disco
        for (Alquiler a : alquileres) {
            validarAlquiler(a);
        }

        try (Connection conn = abrirConexion()) {
            asegurarEsquema(conn);
            // Transacción atómica manual: o se insertan todos (commit) o ninguno (rollback)
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(SQL_INSERTAR)) {
                for (Alquiler a : alquileres) {
                    boolean devuelto = a.getVehiculo().isDisponible();
                    rellenarInsert(ps, a, devuelto);
                    ps.executeUpdate();
                }
                conn.commit();
                return alquileres.size();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    /**
     * Marca como devueltos en SQLite los alquileres activos del vehículo indicado.
     *
     * @param matricula matrícula del vehículo devuelto
     * @throws SQLException si ocurre un error al actualizar la tabla
     */
    public void marcarVehiculoDevuelto(String matricula) throws SQLException {
        if (matricula == null || matricula.trim().isEmpty()) {
            throw new IllegalArgumentException("La matrícula no puede ser nula ni vacía.");
        }
        try (Connection conn = abrirConexion()) {
            asegurarEsquema(conn);
            try (PreparedStatement ps = conn.prepareStatement(SQL_MARCAR_DEVUELTO)) {
                ps.setString(1, matricula.trim());
                ps.executeUpdate();
            }
        }
    }

    /**
     * Devuelve el conjunto de matrículas con alquileres aún no devueltos en SQLite.
     *
     * @return conjunto de matrículas actualmente alquiladas
     * @throws SQLException si ocurre un error al consultar SQLite
     */
    public Set<String> obtenerMatriculasActivas() throws SQLException {
        Set<String> activas = new HashSet<>();
        try (Connection conn = abrirConexion()) {
            asegurarEsquema(conn);
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(SQL_MATRICULAS_ACTIVAS)) {
                while (rs.next()) {
                    activas.add(rs.getString("matricula_vehiculo"));
                }
            }
        }
        return activas;
    }

    /**
     * Lee los alquileres almacenados en SQLite enlazándolos con los catálogos existentes
     * de clientes y vehículos (sin crear instancias duplicadas).
     *
     * @param clientes catálogo actual de clientes
     * @param vehiculos catálogo actual de vehículos
     * @return lista de alquileres guardados en la base de datos
     * @throws SQLException si ocurre un error al consultar SQLite
     * @throws IllegalArgumentException si algún registro tiene fechas inválidas o referencias desconocidas
     */
    public List<Alquiler> consultarAlquileres(List<Cliente> clientes, List<Vehiculo> vehiculos)
            throws SQLException {
        if (clientes == null || vehiculos == null) {
            throw new IllegalArgumentException("Los catálogos de clientes y vehículos son obligatorios.");
        }
        // Índices en memoria O(1) para reenlazar con las instancias exactas de los catálogos (sin duplicar objetos)
        Map<String, Cliente> porDni = new HashMap<>();
        for (Cliente c : clientes) {
            if (c != null && c.getDni() != null) {
                porDni.put(c.getDni(), c);
            }
        }
        Map<String, Vehiculo> porMatricula = new HashMap<>();
        for (Vehiculo v : vehiculos) {
            if (v != null && v.getMatricula() != null) {
                porMatricula.put(v.getMatricula(), v);
            }
        }

        List<Alquiler> resultado = new ArrayList<>();
        try (Connection conn = abrirConexion()) {
            asegurarEsquema(conn);
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(SQL_CONSULTAR)) {
                while (rs.next()) {
                    String dni = rs.getString("dni_cliente");
                    String matricula = rs.getString("matricula_vehiculo");
                    LocalDate inicio = parsearFecha(rs.getString("fecha_inicio"));
                    LocalDate fin = parsearFecha(rs.getString("fecha_fin"));

                    Cliente cliente = porDni.get(dni);
                    Vehiculo vehiculo = porMatricula.get(matricula);
                    if (cliente == null) {
                        throw new IllegalArgumentException("DNI desconocido en SQLite: " + dni);
                    }
                    if (vehiculo == null) {
                        throw new IllegalArgumentException("Matrícula desconocida en SQLite: " + matricula);
                    }
                    resultado.add(new Alquiler(vehiculo, cliente, inicio, fin));
                }
            }
        }
        return resultado;
    }

    /**
     * Devuelve el número total de registros guardados actualmente en la tabla {@code alquileres}.
     *
     * @return cantidad de filas en la tabla
     * @throws SQLException si ocurre un error de acceso a SQLite
     */
    public int contarRegistros() throws SQLException {
        try (Connection conn = abrirConexion()) {
            asegurarEsquema(conn);
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(SQL_CONTAR)) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private void rellenarInsert(PreparedStatement ps, Alquiler a, boolean devuelto) throws SQLException {
        ps.setString(1, a.getCliente().getDni());
        ps.setString(2, a.getCliente().getNombre());
        ps.setString(3, a.getVehiculo().getMatricula());
        ps.setString(4, a.getVehiculo().getTipo());
        ps.setString(5, a.getFechaInicio().toString());
        ps.setString(6, a.getFechaFin().toString());
        ps.setInt(7, devuelto ? 1 : 0);
    }

    private void validarAlquiler(Alquiler a) {
        if (a == null || a.getCliente() == null || a.getVehiculo() == null
                || a.getCliente().getDni() == null || a.getCliente().getNombre() == null
                || a.getVehiculo().getMatricula() == null || a.getVehiculo().getTipo() == null
                || a.getFechaInicio() == null || a.getFechaFin() == null
                || a.getFechaFin().isBefore(a.getFechaInicio())) {
            throw new IllegalArgumentException("El alquiler es nulo, incompleto o tiene fechas inválidas.");
        }
    }

    private LocalDate parsearFecha(String texto) {
        try {
            return LocalDate.parse(texto);
        } catch (DateTimeParseException | NullPointerException e) {
            throw new IllegalArgumentException("Fecha inválida almacenada en SQLite: " + texto, e);
        }
    }
}
