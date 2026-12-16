package pit2027;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

public class GestorAlquileresApp {

    public static final int PRECIO_BASE = 50;

    // RF-01 y RF-02: ArrayList sustituye a los arrays fijos de P2 (elimina límite de 1000 y huecos null)
    private List<Alquiler> alquileres = new ArrayList<>();
    private final List<Cliente> clientes = new ArrayList<>();
    private final List<Vehiculo> vehiculos = new ArrayList<>();

    // RF-06 y RF-07: Delegación de la E/S de ficheros JSON UTF-8 para separar responsabilidades
    private final PersistenciaAlquileresJson persistencia = new PersistenciaAlquileresJson();

    public GestorAlquileresApp() {
        inicializarClientes();
        inicializarVehiculos();
    }

    /////////////////////////////////////////////////////////////////////////////////////
    // INICIALIZACIÓN DE CLIENTES Y VEHÍCULOS DE EJEMPLO (RF-02)

    private void inicializarClientes() {
        clientes.add(new Cliente("Clara Videncia", "001"));
        clientes.add(new Cliente("Aitor Menta", "002"));
        clientes.add(new Cliente("Lola Mento", "003"));
        clientes.add(new Cliente("Armando Guerra", "004"));
        clientes.add(new Cliente("Ana Lítica", "005"));
        clientes.add(new Cliente("Carmelo Cotón", "006"));
    }

    private void inicializarVehiculos() {
        vehiculos.add(new Turismo("TNA2020", Categoria.NORMAL, 2020, 5, 450.0));
        vehiculos.add(new Motocicleta("MNA2021", Categoria.NORMAL, 2021, 200));
        vehiculos.add(new VehiculoIndustrial("CNA2019", Categoria.NORMAL, 2019, 1400, 2));
        vehiculos.add(new Turismo("TSA2024", Categoria.SUPERIOR, 2024, 5, 550.0));
        vehiculos.add(new Motocicleta("MSA2021", Categoria.SUPERIOR, 2021, 500));
        vehiculos.add(new VehiculoIndustrial("CSA2025", Categoria.SUPERIOR, 2025, 2400, 3));
        vehiculos.add(new Turismo("TEA2026", Categoria.ESPECIAL, 2026, 7, 650.0));
        vehiculos.add(new Motocicleta("MEA2026", Categoria.ESPECIAL, 2026, 1000));
        vehiculos.add(new VehiculoIndustrial("CEA2025", Categoria.ESPECIAL, 2025, 4400, 5));
    }

    /////////////////////////////////////////////////////////////////////////////////////
    // MÉTODOS PARA GESTIONAR CATÁLOGOS DE CLIENTES Y VEHÍCULOS (RF-02)

    /**
     * Devuelve una vista de solo lectura del catálogo de clientes.
     *
     * @return lista inmutable de clientes registrados
     */
    public List<Cliente> obtenerClientes() {
        // Vista inmutable: evita modificaciones externas sin duplicar el catálogo en memoria
        return Collections.unmodifiableList(clientes);
    }

    /**
     * Devuelve una vista de solo lectura del catálogo de vehículos.
     *
     * @return lista inmutable de vehículos disponibles en el catálogo
     */
    public List<Vehiculo> obtenerVehiculos() {
        return Collections.unmodifiableList(vehiculos);
    }

    /**
     * Devuelve los vehículos del catálogo que coinciden con el tipo indicado.
     *
     * @param tipo tipo de vehículo ("Turismo", "Motocicleta", "VehiculoIndustrial")
     * @return lista de vehículos filtrados por tipo
     */
    public List<Vehiculo> obtenerVehiculos(String tipo) {
        if (tipo == null) {
            return Collections.emptyList();
        }
        // Stream con expresión lambda para filtrar catálogo sin mutar la lista original
        return vehiculos.stream()
                .filter(v -> tipo.equals(v.getTipo()))
                .collect(Collectors.toList());
    }

    /**
     * Devuelve los vehículos del catálogo que coinciden con el tipo y la categoría indicados.
     *
     * @param tipo tipo de vehículo
     * @param categoria categoría del vehículo
     * @return lista de vehículos filtrados por tipo y categoría
     */
    public List<Vehiculo> obtenerVehiculos(String tipo, Categoria categoria) {
        if (tipo == null || categoria == null) {
            return Collections.emptyList();
        }
        return vehiculos.stream()
                .filter(v -> tipo.equals(v.getTipo()) && v.getCategoria() == categoria)
                .collect(Collectors.toList());
    }

    /////////////////////////////////////////////////////////////////////////////////////
    // MÉTODOS PARA GESTIONAR ALQUILERES (RF-01)

    /**
     * Agrega un nuevo alquiler a la lista dinámica de alquileres sin límite fijo de tamaño.
     *
     * @param alquiler alquiler a registrar (no nulo)
     * @throws IllegalArgumentException si el alquiler es nulo
     */
    public void agregarAlquiler(Alquiler alquiler) {
        if (alquiler == null) {
            throw new IllegalArgumentException("El alquiler no puede ser nulo.");
        }
        alquileres.add(alquiler);
    }

    /**
     * Devuelve una lista con todos los alquileres registrados, sin huecos nulos.
     *
     * @return copia de la lista de alquileres registrados
     */
    public List<Alquiler> obtenerAlquileres() {
        // Copia defensiva: protege la colección interna frente a alteraciones externas
        return new ArrayList<>(alquileres);
    }

    /**
     * Devuelve todos los alquileres correspondientes a un cliente específico.
     *
     * @param cliente cliente a consultar
     * @return lista de alquileres del cliente, o vacía si no hay coincidencias
     */
    public List<Alquiler> obtenerAlquileres(Cliente cliente) {
        if (cliente == null) {
            return Collections.emptyList();
        }
        return alquileres.stream()
                .filter(a -> coincideCliente(a, cliente))
                .collect(Collectors.toList());
    }

    /**
     * Devuelve todos los alquileres correspondientes a un vehículo específico.
     *
     * @param vehiculo vehículo a consultar
     * @return lista de alquileres del vehículo, o vacía si no hay coincidencias
     */
    public List<Alquiler> obtenerAlquileres(Vehiculo vehiculo) {
        if (vehiculo == null) {
            return Collections.emptyList();
        }
        return alquileres.stream()
                .filter(a -> coincideVehiculo(a, vehiculo))
                .collect(Collectors.toList());
    }

    /**
     * Registra un nuevo alquiler comprobando que el vehículo esté disponible y
     * marcándolo automáticamente como no disponible mientras dure el alquiler.
     *
     * @param cliente cliente que realiza el alquiler
     * @param vehiculo vehículo a alquilar (debe estar disponible)
     * @param fechaInicio fecha de inicio del alquiler
     * @param dias duración en días (mayor que cero)
     * @return el alquiler registrado
     * @throws IllegalArgumentException si algún parámetro es nulo o la duración no es positiva
     * @throws IllegalStateException si el vehículo ya está alquilado (no disponible)
     */
    public Alquiler alquilarVehiculo(Cliente cliente, Vehiculo vehiculo,
            LocalDate fechaInicio, int dias) {
        if (cliente == null || vehiculo == null || fechaInicio == null) {
            throw new IllegalArgumentException("Cliente, vehículo y fecha de inicio son obligatorios.");
        }
        if (dias <= 0) {
            throw new IllegalArgumentException("La duración debe ser mayor que cero.");
        }
        if (!vehiculo.isDisponible()) {
            throw new IllegalStateException("El vehículo " + vehiculo.getMatricula()
                    + " no está disponible porque ya está alquilado.");
        }
        // Ambos extremos son inclusivos en los calculadores (between + 1), por eso se suma (dias - 1)
        LocalDate fechaFin = fechaInicio.plusDays(dias - 1);
        Alquiler alquiler = new Alquiler(vehiculo, cliente, fechaInicio, fechaFin);
        agregarAlquiler(alquiler);
        vehiculo.setDisponible(false);
        return alquiler;
    }

    /**
     * Marca un vehículo actualmente alquilado como devuelto y disponible de nuevo.
     *
     * @param vehiculo vehículo a devolver
     * @throws IllegalArgumentException si el vehículo es nulo
     * @throws IllegalStateException si el vehículo ya estaba disponible
     */
    public void devolverVehiculo(Vehiculo vehiculo) {
        if (vehiculo == null) {
            throw new IllegalArgumentException("Debe indicar un vehículo válido para devolver.");
        }
        if (vehiculo.isDisponible()) {
            throw new IllegalStateException("El vehículo " + vehiculo.getMatricula()
                    + " ya se encuentra disponible.");
        }
        vehiculo.setDisponible(true);
    }

    /**
     * Devuelve la lista de vehículos del catálogo que se encuentran actualmente alquilados.
     *
     * @return lista de vehículos con {@code isDisponible() == false}
     */
    public List<Vehiculo> obtenerVehiculosAlquilados() {
        return vehiculos.stream()
                .filter(v -> !v.isDisponible())
                .collect(Collectors.toList());
    }

    /**
     * Determina la política de precios aplicable al cliente según su histórico de alquileres.
     *
     * @param cliente cliente a evaluar
     * @return {@link PoliticasDePrecios#ClienteFrecuente} si alcanza el umbral, o {@link PoliticasDePrecios#Normal}
     */
    public PoliticasDePrecios determinarPoliticaPrecio(Cliente cliente) {
        return esClienteFrecuente(cliente, 3)
                ? PoliticasDePrecios.ClienteFrecuente
                : PoliticasDePrecios.Normal;
    }

    /**
     * Calcula el coste de un alquiler aplicando la política de precios correspondiente al cliente.
     *
     * @param alquiler alquiler cuyo coste se desea calcular
     * @return importe en euros
     */
    public int calcularPrecioAlquiler(Alquiler alquiler) {
        if (alquiler == null) {
            throw new IllegalArgumentException("El alquiler no puede ser nulo.");
        }
        PoliticasDePrecios politica = determinarPoliticaPrecio(alquiler.getCliente());
        return alquiler.calcularPrecioAlquiler(
                alquiler.getFechaInicio(), alquiler.getFechaFin(), politica, alquiler.getVehiculo());
    }

    public boolean esClienteFrecuente(Cliente cliente, int umbral) {
        // A partir de 3 alquileres registrados (inclusive) se aplica tarifa ClienteFrecuente
        int umbralEfectivo = umbral > 0 ? umbral : 3;
        long totalCliente = alquileres.stream()
                .filter(a -> coincideCliente(a, cliente))
                .count();
        return totalCliente >= umbralEfectivo;
    }

    // Compara primero por referencia/equals y, como respaldo, por clave de negocio (DNI / matrícula)
    private boolean coincideCliente(Alquiler alquiler, Cliente cliente) {
        Cliente clienteAlquiler = alquiler.getCliente();
        if (clienteAlquiler == null || cliente == null) {
            return false;
        }
        if (clienteAlquiler.equals(cliente)) {
            return true;
        }
        return clienteAlquiler.getDni() != null && clienteAlquiler.getDni().equals(cliente.getDni());
    }

    private boolean coincideVehiculo(Alquiler alquiler, Vehiculo vehiculo) {
        Vehiculo vehiculoAlquiler = alquiler.getVehiculo();
        if (vehiculoAlquiler == null || vehiculo == null) {
            return false;
        }
        if (vehiculoAlquiler.equals(vehiculo)) {
            return true;
        }
        return vehiculoAlquiler.getMatricula() != null
                && vehiculoAlquiler.getMatricula().equals(vehiculo.getMatricula());
    }

    private boolean coincideTipoVehiculo(Alquiler alquiler, String tipoVehiculo) {
        return alquiler.getVehiculo() != null
                && tipoVehiculo.equalsIgnoreCase(alquiler.getVehiculo().getTipo());
    }

    /////////////////////////////////////////////////////////////////////////////////////
    // CONSULTAS, FILTROS, ORDENACIÓN E INFORME CON STREAMS (RF-03, RF-04 y RF-05)

    /**
     * Filtra los alquileres combinando opcionalmente cliente, tipo de vehículo e intervalo
     * inclusivo de fecha de inicio, sin modificar la colección almacenada.
     * Un criterio ausente ({@code null} o cadena vacía) no restringe el resultado.
     *
     * @param cliente cliente a filtrar, o {@code null} para no restringir por cliente
     * @param tipoVehiculo tipo de vehículo a filtrar, o {@code null}/vacío para no restringir
     * @param fechaDesde límite inferior inclusivo para {@code fechaInicio}, o {@code null}
     * @param fechaHasta límite superior inclusivo para {@code fechaInicio}, o {@code null}
     * @return nueva lista con los alquileres que cumplen los criterios indicados
     * @throws IllegalArgumentException si {@code fechaHasta} es anterior a {@code fechaDesde}
     */
    public List<Alquiler> filtrarAlquileres(Cliente cliente, String tipoVehiculo,
            LocalDate fechaDesde, LocalDate fechaHasta) {
        if (fechaDesde != null && fechaHasta != null && fechaHasta.isBefore(fechaDesde)) {
            throw new IllegalArgumentException(
                    "La fecha final del intervalo no puede ser anterior a la fecha inicial.");
        }
        String tipoLimpio = (tipoVehiculo == null) ? "" : tipoVehiculo.trim();
        // Pipeline único reutilizado por los 6 filtros de RF-03: criterios null/vacíos no restringen
        // !isBefore / !isAfter implementan extremos inclusivos (>= y <=) solo sobre fechaInicio
        return alquileres.stream()
                .filter(a -> cliente == null || coincideCliente(a, cliente))
                .filter(a -> tipoLimpio.isEmpty() || coincideTipoVehiculo(a, tipoLimpio))
                .filter(a -> fechaDesde == null
                        || (a.getFechaInicio() != null && !a.getFechaInicio().isBefore(fechaDesde)))
                .filter(a -> fechaHasta == null
                        || (a.getFechaInicio() != null && !a.getFechaInicio().isAfter(fechaHasta)))
                .collect(Collectors.toList());
    }

    /** Filtro individual por cliente (RF-03). Si es {@code null}, no restringe el resultado. */
    public List<Alquiler> filtrarPorCliente(Cliente cliente) {
        return filtrarAlquileres(cliente, null, null, null);
    }

    /** Filtro individual por tipo de vehículo (RF-03). Si es nulo/vacío, no restringe. */
    public List<Alquiler> filtrarPorTipoVehiculo(String tipoVehiculo) {
        return filtrarAlquileres(null, tipoVehiculo, null, null);
    }

    /** Filtro individual por intervalo inclusivo de fecha de inicio (RF-03). */
    public List<Alquiler> filtrarPorFechasInicio(LocalDate fechaDesde, LocalDate fechaHasta) {
        return filtrarAlquileres(null, null, fechaDesde, fechaHasta);
    }

    /** Filtro combinado por cliente y tipo de vehículo (RF-03). */
    public List<Alquiler> filtrarPorClienteYTipo(Cliente cliente, String tipoVehiculo) {
        return filtrarAlquileres(cliente, tipoVehiculo, null, null);
    }

    /** Filtro combinado por cliente e intervalo inclusivo de fecha de inicio (RF-03). */
    public List<Alquiler> filtrarPorClienteYFechas(Cliente cliente,
            LocalDate fechaDesde, LocalDate fechaHasta) {
        return filtrarAlquileres(cliente, null, fechaDesde, fechaHasta);
    }

    /** Filtro combinado por tipo de vehículo e intervalo inclusivo de fecha de inicio (RF-03). */
    public List<Alquiler> filtrarPorTipoYFechas(String tipoVehiculo,
            LocalDate fechaDesde, LocalDate fechaHasta) {
        return filtrarAlquileres(null, tipoVehiculo, fechaDesde, fechaHasta);
    }

    /**
     * Devuelve una nueva lista con los alquileres ordenados en orden ascendente por
     * fecha de inicio (con desempate por matrícula), sin modificar la lista original (RF-04).
     *
     * @return lista ordenada de alquileres
     */
    public List<Alquiler> obtenerAlquileresOrdenadosPorFechaInicio() {
        // RF-04: Comparador compuesto (fechaInicio ascendente + desempate voluntario por matrícula)
        Comparator<Alquiler> porFechaYMatricula = Comparator
                .comparing(Alquiler::getFechaInicio)
                .thenComparing(
                        a -> a.getVehiculo() != null ? a.getVehiculo().getMatricula() : "",
                        Comparator.nullsLast(String::compareTo));
        // sorted() sobre Stream genera una lista nueva sin alterar el orden original de this.alquileres
        return alquileres.stream()
                .sorted(porFechaYMatricula)
                .collect(Collectors.toList());
    }

    /**
     * Genera el informe agregado con el total de alquileres y el recuento agrupado
     * por tipo de vehículo mediante Streams, sin modificar los datos almacenados (RF-05).
     *
     * @return informe inmutable con total y recuentos por tipo de vehículo
     */
    public InformeAlquileres generarInformeAlquileres() {
        // RF-05: Agrupación y conteo con Streams (groupingBy + counting en TreeMap ordenado)
        long total = alquileres.stream().count();
        Map<String, Long> recuentoPorTipo = alquileres.stream()
                .collect(Collectors.groupingBy(
                        a -> a.getVehiculo().getTipo(),
                        TreeMap::new,
                        Collectors.counting()));
        return new InformeAlquileres(total, recuentoPorTipo);
    }

    /////////////////////////////////////////////////////////////////////////////////////
    // PERSISTENCIA EN FICHEROS JSON UTF-8 (RF-06 y RF-07)

    /**
     * Guarda la lista actual de alquileres en el fichero indicado en formato JSON UTF-8 (RF-06).
     *
     * @param ruta fichero de destino
     * @throws IOException si ocurre un error de entrada/salida al escribir el fichero
     * @throws IllegalArgumentException si la ruta o algún alquiler no es válido
     */
    public void guardarAlquileres(Path ruta) throws IOException {
        persistencia.guardar(ruta, alquileres);
    }

    /**
     * Guarda la lista actual de alquileres en la ruta de fichero indicada (RF-06).
     *
     * @param rutaFichero ruta del fichero de destino
     * @throws IOException si ocurre un error de escritura
     * @throws IllegalArgumentException si la ruta es nula, vacía o inválida
     */
    public void guardarAlquileres(String rutaFichero) throws IOException {
        guardarAlquileres(convertirRuta(rutaFichero));
    }

    /**
     * Recupera los alquileres desde un fichero JSON UTF-8 enlazándolos con los catálogos
     * actuales de clientes y vehículos (RF-07).
     * Solo sustituye la colección en memoria si la lectura y la conversión finalizan con éxito;
     * ante cualquier fallo, los alquileres anteriores se conservan íntegramente.
     *
     * @param ruta fichero JSON de origen
     * @throws IOException si el fichero no existe o no puede leerse
     * @throws IllegalArgumentException si el contenido JSON o sus referencias son inválidos
     */
    public void recuperarAlquileres(Path ruta) throws IOException {
        // RF-07 (Recuperación segura): si falla lectura o conversión salta excepción aquí
        // y this.alquileres NO se toca; si tiene éxito, sustituye sin fusionar ni duplicar
        List<Alquiler> recuperados = persistencia.recuperar(ruta, clientes, vehiculos);
        this.alquileres = new ArrayList<>(recuperados);
    }

    /**
     * Recupera los alquileres desde la ruta de fichero indicada sustituyendo la colección
     * únicamente si lectura y conversión resultan satisfactorias (RF-07).
     *
     * @param rutaFichero ruta del fichero JSON de origen
     * @throws IOException si el fichero no existe o no puede leerse
     * @throws IllegalArgumentException si la ruta, el formato JSON o los datos son inválidos
     */
    public void recuperarAlquileres(String rutaFichero) throws IOException {
        recuperarAlquileres(convertirRuta(rutaFichero));
    }

    private Path convertirRuta(String rutaFichero) {
        if (rutaFichero == null || rutaFichero.trim().isEmpty()) {
            throw new IllegalArgumentException("Debe indicar una ruta de fichero no vacía.");
        }
        try {
            return Paths.get(rutaFichero.trim());
        } catch (InvalidPathException e) {
            throw new IllegalArgumentException("Ruta de fichero inválida: " + e.getMessage(), e);
        }
    }

    /////////////////////////////////////////////////////////////////////////////////////
    // PERSISTENCIA OPCIONAL EN SQLITE (RF-O1)

    /**
     * Guarda un alquiler individual en la base de datos SQLite indicada (RF-O1).
     *
     * @param alquiler alquiler a guardar
     * @param rutaBaseDatos ruta del fichero SQLite (si es nula o vacía se usa {@code alquileres.db})
     * @throws SQLException si ocurre un error de acceso o escritura en SQLite
     */
    public void guardarAlquilerEnSqlite(Alquiler alquiler, String rutaBaseDatos) throws SQLException {
        PersistenciaAlquileresSqlite sqlite = new PersistenciaAlquileresSqlite(resolverRutaSqlite(rutaBaseDatos));
        sqlite.guardarAlquiler(alquiler);
    }

    /**
     * Guarda todos los alquileres actuales en la base de datos SQLite indicada (RF-O1).
     *
     * @param rutaBaseDatos ruta del fichero SQLite (si es nula o vacía se usa {@code alquileres.db})
     * @return número de alquileres insertados
     * @throws SQLException si ocurre un error al escribir en SQLite
     */
    public int guardarAlquileresEnSqlite(String rutaBaseDatos) throws SQLException {
        PersistenciaAlquileresSqlite sqlite = new PersistenciaAlquileresSqlite(resolverRutaSqlite(rutaBaseDatos));
        return sqlite.guardarAlquileres(alquileres);
    }

    /**
     * Consulta los alquileres almacenados en la base de datos SQLite indicada,
     * enlazándolos con los catálogos actuales de clientes y vehículos (RF-O1).
     *
     * @param rutaBaseDatos ruta del fichero SQLite (si es nula o vacía se usa {@code alquileres.db})
     * @return lista de alquileres recuperados desde SQLite
     * @throws SQLException si ocurre un error de lectura en SQLite
     */
    public List<Alquiler> consultarAlquileresEnSqlite(String rutaBaseDatos) throws SQLException {
        PersistenciaAlquileresSqlite sqlite = new PersistenciaAlquileresSqlite(resolverRutaSqlite(rutaBaseDatos));
        return sqlite.consultarAlquileres(clientes, vehiculos);
    }

    /**
     * Cuenta cuántos registros existen actualmente en la tabla {@code alquileres} de SQLite.
     *
     * @param rutaBaseDatos ruta del fichero SQLite (si es nula o vacía se usa {@code alquileres.db})
     * @return número total de filas almacenadas
     * @throws SQLException si ocurre un error al consultar SQLite
     */
    public int contarAlquileresEnSqlite(String rutaBaseDatos) throws SQLException {
        PersistenciaAlquileresSqlite sqlite = new PersistenciaAlquileresSqlite(resolverRutaSqlite(rutaBaseDatos));
        return sqlite.contarRegistros();
    }

    /**
     * Carga los alquileres guardados en la base de datos SQLite indicada y actualiza la
     * disponibilidad de los vehículos según los alquileres activos (no devueltos).
     * Si el fichero SQLite todavía no existe, no modifica el estado y devuelve {@code false}.
     * Ante cualquier fallo de lectura o datos, conserva intacto el estado anterior.
     *
     * @param rutaBaseDatos ruta del fichero SQLite (vacío = {@code alquileres.db})
     * @return {@code true} si existía el fichero y se cargaron sus registros, {@code false} si no existía
     * @throws SQLException si ocurre un error al leer la base de datos
     */
    public boolean cargarAlquileresDesdeSqlite(String rutaBaseDatos) throws SQLException {
        String ruta = resolverRutaSqlite(rutaBaseDatos);
        if (!Files.exists(Paths.get(ruta))) {
            return false;
        }
        PersistenciaAlquileresSqlite sqlite = new PersistenciaAlquileresSqlite(ruta);
        // Primero lee y valida todo desde SQLite; solo después actualiza memoria y disponibilidad
        List<Alquiler> recuperados = sqlite.consultarAlquileres(clientes, vehiculos);
        Set<String> matriculasActivas = sqlite.obtenerMatriculasActivas();

        this.alquileres = new ArrayList<>(recuperados);
        for (Vehiculo v : vehiculos) {
            v.setDisponible(!matriculasActivas.contains(v.getMatricula()));
        }
        return true;
    }

    /**
     * Actualiza en SQLite el estado de devolución de un vehículo si el fichero existe.
     *
     * @param vehiculo vehículo devuelto
     * @param rutaBaseDatos ruta del fichero SQLite (vacío = {@code alquileres.db})
     * @throws SQLException si ocurre un error al actualizar SQLite
     */
    public void marcarDevueltoEnSqlite(Vehiculo vehiculo, String rutaBaseDatos) throws SQLException {
        if (vehiculo == null) {
            return;
        }
        String ruta = resolverRutaSqlite(rutaBaseDatos);
        if (!Files.exists(Paths.get(ruta))) {
            return;
        }
        PersistenciaAlquileresSqlite sqlite = new PersistenciaAlquileresSqlite(ruta);
        sqlite.marcarVehiculoDevuelto(vehiculo.getMatricula());
    }

    private String resolverRutaSqlite(String rutaBaseDatos) {
        return (rutaBaseDatos == null || rutaBaseDatos.trim().isEmpty())
                ? PersistenciaAlquileresSqlite.RUTA_DEFECTO
                : rutaBaseDatos.trim();
    }

    /////////////////////////////////////////////////////////////////////////////////////
    // INTERFAZ DE USUARIO (CONSOLA) Y LÓGICA DE NEGOCIO (RF-08 y RF-09)

    public void menuPrincipal() {
        boolean salir = false;

        while (!salir) {
            // Se da oportunidad de salir inmediatamente de la app.
            System.out.println("Gestión de Alquileres");
            System.out.println("¿Desea salir de la app (S/N)?");

            char s = KeyBoard.readChar();
            if (s == 's' || s == 'S') {
                System.out.println("Bye ...");
                return;
            }

            // Primero se identifica al cliente:
            Cliente cliente = identificarCliente();

            if (cliente != null) {
                System.out.println("Sr./Sra. " + cliente.getNombre() + ", introduzca una opción:");
                System.out.println("(1) seleccionar coche para alquilar");
                System.out.println("(2) entregar un coche alquilado");
                System.out.println("(3) listar su histórico de alquileres");
                System.out.println("(4) consultar y filtrar alquileres");
                System.out.println("(5) listar alquileres ordenados por fecha de inicio");
                System.out.println("(6) mostrar informe agregado de alquileres");
                System.out.println("(7) guardar alquileres en fichero JSON");
                System.out.println("(8) recuperar alquileres desde fichero JSON");
                System.out.println("(9) guardar alquileres en SQLite (opcional)");
                System.out.println("(10) consultar alquileres guardados en SQLite (opcional)");

                int opcion = KeyBoard.readInt();
                System.out.println("opción escogida: " + opcion);

                switch (opcion) {
                    case 1:
                        realizarNuevoAlquiler(cliente);
                        break;
                    case 2:
                        entregarVehiculoAlquilado();
                        break;
                    case 3:
                        mostrarListaAlquileres("Histórico de alquileres de " + cliente.getNombre(),
                                obtenerAlquileres(cliente));
                        break;
                    case 4:
                        menuConsultasFiltradas();
                        break;
                    case 5:
                        mostrarListaAlquileres("Alquileres ordenados por fecha de inicio",
                                obtenerAlquileresOrdenadosPorFechaInicio());
                        break;
                    case 6:
                        System.out.println(generarInformeAlquileres());
                        break;
                    case 7:
                        menuGuardarAlquileres();
                        break;
                    case 8:
                        menuRecuperarAlquileres();
                        break;
                    case 9:
                        menuGuardarSqlite();
                        break;
                    case 10:
                        menuConsultarSqlite();
                        break;
                    default:
                        System.out.println("Opción no válida. Por favor, seleccione una opción del 1 al 10.");
                        break;
                }
            } else {
                System.out.println("Debe identificarse correctamente o salir de la app");
            }
        }
    }

    private void realizarNuevoAlquiler(Cliente cliente) {
        Vehiculo v = seleccionarVehiculo(cliente);
        if (v != null && v.isDisponible()) {
            // Para simplificar la IU se supone que el alquiler comienza "ahora"
            // y el usuario especifica duración en días.
            System.out.println("¿cuántos días desea alquilar el vehículo?");

            int dias = KeyBoard.readInt();

            if (dias == KeyBoard.INT_ERR || dias <= 0) {
                System.out.println("La duración debe ser un número entero mayor que cero.");
                return;
            }

            try {
                // Creamos, registramos el alquiler y marcamos el vehículo como no disponible
                Alquiler q = this.alquilarVehiculo(cliente, v, LocalDate.now(), dias);
                PoliticasDePrecios politica = this.determinarPoliticaPrecio(cliente);
                int coste = this.calcularPrecioAlquiler(q);

                if (politica == PoliticasDePrecios.ClienteFrecuente) {
                    System.out.println("Alquiler realizado. Tarifa Usuario frecuente.");
                } else {
                    System.out.println("Alquiler realizado. Tarifa normal.");
                }
                System.out.println("coste = " + coste);
            } catch (IllegalArgumentException | IllegalStateException e) {
                System.out.println("No se pudo realizar el alquiler: " + e.getMessage());
            }
        } else {
            System.out.println("Operación cancelada o vehículo no disponible.");
        }
    }

    private void entregarVehiculoAlquilado() {
        List<Vehiculo> alquilados = obtenerVehiculosAlquilados();
        if (alquilados.isEmpty()) {
            System.out.println("No hay vehículos alquilados pendientes de devolución.");
            return;
        }
        System.out.println("Vehículos actualmente alquilados:");
        for (int i = 0; i < alquilados.size(); i++) {
            System.out.println(i + " ---> " + alquilados.get(i));
        }
        System.out.println("Introduzca el número del vehículo a devolver (-1 para cancelar):");
        int seleccion = KeyBoard.readInt();
        if (seleccion == -1) {
            System.out.println("Devolución cancelada.");
            return;
        }
        if (seleccion < 0 || seleccion >= alquilados.size()) {
            System.out.println("Número de vehículo no válido.");
            return;
        }
        try {
            Vehiculo devuelto = alquilados.get(seleccion);
            devolverVehiculo(devuelto);
            try {
                marcarDevueltoEnSqlite(devuelto, PersistenciaAlquileresSqlite.RUTA_DEFECTO);
            } catch (SQLException sqlEx) {
                System.out.println("Aviso: no se pudo actualizar la devolución en SQLite: " + sqlEx.getMessage());
            }
            System.out.println("Vehículo " + devuelto.getMatricula() + " devuelto correctamente. Ya está disponible.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.out.println("No se pudo devolver el vehículo: " + e.getMessage());
        }
    }

    private void menuConsultasFiltradas() {
        System.out.println("--- Consultas y filtros de alquileres ---");
        System.out.println("(1) Filtrar por cliente");
        System.out.println("(2) Filtrar por tipo de vehículo");
        System.out.println("(3) Filtrar por intervalo de fechas de inicio");
        System.out.println("(4) Filtrar por cliente y tipo de vehículo");
        System.out.println("(5) Filtrar por cliente e intervalo de fechas de inicio");
        System.out.println("(6) Filtrar por tipo de vehículo e intervalo de fechas de inicio");
        System.out.println("(7) Listar todos los alquileres");

        int subOpcion = KeyBoard.readInt();
        try {
            List<Alquiler> resultados;
            switch (subOpcion) {
                case 1: {
                    Cliente c = seleccionarClienteOpcional();
                    resultados = filtrarPorCliente(c);
                    break;
                }
                case 2: {
                    String tipo = seleccionarTipoVehiculoOpcional();
                    resultados = filtrarPorTipoVehiculo(tipo);
                    break;
                }
                case 3: {
                    LocalDate desde = leerFechaOpcional("Fecha de inicio desde (yyyy-MM-dd, vacío = sin límite):");
                    LocalDate hasta = leerFechaOpcional("Fecha de inicio hasta (yyyy-MM-dd, vacío = sin límite):");
                    resultados = filtrarPorFechasInicio(desde, hasta);
                    break;
                }
                case 4: {
                    Cliente c = seleccionarClienteOpcional();
                    String tipo = seleccionarTipoVehiculoOpcional();
                    resultados = filtrarPorClienteYTipo(c, tipo);
                    break;
                }
                case 5: {
                    Cliente c = seleccionarClienteOpcional();
                    LocalDate desde = leerFechaOpcional("Fecha de inicio desde (yyyy-MM-dd, vacío = sin límite):");
                    LocalDate hasta = leerFechaOpcional("Fecha de inicio hasta (yyyy-MM-dd, vacío = sin límite):");
                    resultados = filtrarPorClienteYFechas(c, desde, hasta);
                    break;
                }
                case 6: {
                    String tipo = seleccionarTipoVehiculoOpcional();
                    LocalDate desde = leerFechaOpcional("Fecha de inicio desde (yyyy-MM-dd, vacío = sin límite):");
                    LocalDate hasta = leerFechaOpcional("Fecha de inicio hasta (yyyy-MM-dd, vacío = sin límite):");
                    resultados = filtrarPorTipoYFechas(tipo, desde, hasta);
                    break;
                }
                case 7:
                    resultados = obtenerAlquileres();
                    break;
                default:
                    System.out.println("Opción de consulta no válida.");
                    return;
            }
            mostrarListaAlquileres("Resultados de la consulta", resultados);
        } catch (IllegalArgumentException e) {
            System.out.println("Error en los criterios de consulta: " + e.getMessage());
        }
    }

    private Cliente seleccionarClienteOpcional() {
        for (int i = 0; i < clientes.size(); i++) {
            Cliente c = clientes.get(i);
            System.out.println(i + " ---> " + c.getNombre() + " - " + c.getDni());
        }
        System.out.println("Seleccione número de cliente (-1 para no filtrar por cliente):");
        int indice = KeyBoard.readInt();
        if (indice == -1) {
            return null;
        }
        if (indice < 0 || indice >= clientes.size()) {
            throw new IllegalArgumentException("Número de cliente fuera de rango.");
        }
        return clientes.get(indice);
    }

    private String seleccionarTipoVehiculoOpcional() {
        System.out.println("Seleccione tipo de vehículo (0. Cualquiera, 1. Turismo, 2. Motocicleta, 3. VehiculoIndustrial):");
        int opcion = KeyBoard.readInt();
        switch (opcion) {
            case 0:
                return null;
            case 1:
                return "Turismo";
            case 2:
                return "Motocicleta";
            case 3:
                return "VehiculoIndustrial";
            default:
                throw new IllegalArgumentException("Tipo de vehículo no válido.");
        }
    }

    private LocalDate leerFechaOpcional(String mensaje) {
        System.out.println(mensaje);
        String texto = KeyBoard.readString();
        if (texto == null || texto.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(texto.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    "Formato de fecha inválido (se esperaba yyyy-MM-dd): " + texto.trim(), e);
        }
    }

    private void menuGuardarAlquileres() {
        System.out.println("Introduzca la ruta del fichero JSON donde guardar los alquileres:");
        String ruta = KeyBoard.readString();
        try {
            guardarAlquileres(ruta);
            System.out.println("Alquileres guardados correctamente (" + alquileres.size()
                    + " registros) en: " + ruta.trim());
        } catch (IOException e) {
            System.out.println("Error de entrada/salida al guardar el fichero: " + e.getMessage());
        } catch (IllegalArgumentException e) {
            System.out.println("No se pudieron guardar los alquileres: " + e.getMessage());
        }
    }

    private void menuRecuperarAlquileres() {
        System.out.println("Introduzca la ruta del fichero JSON desde el que recuperar alquileres:");
        String ruta = KeyBoard.readString();
        // RF-09: Captura separada de errores de E/S y de formato JSON sin abortar el bucle de consola
        try {
            recuperarAlquileres(ruta);
            System.out.println("Alquileres recuperados correctamente (" + alquileres.size()
                    + " registros) desde: " + ruta.trim());
        } catch (IOException e) {
            System.out.println("Error de entrada/salida al leer el fichero: " + e.getMessage());
            System.out.println("Se conservan intactos los " + alquileres.size()
                    + " alquileres anteriores en memoria.");
        } catch (IllegalArgumentException e) {
            System.out.println("Error al convertir el fichero JSON: " + e.getMessage());
            System.out.println("Se conservan intactos los " + alquileres.size()
                    + " alquileres anteriores en memoria.");
        }
    }

    private void menuGuardarSqlite() {
        System.out.println("Introduzca la ruta de la base de datos SQLite (vacío = "
                + PersistenciaAlquileresSqlite.RUTA_DEFECTO + "):");
        String ruta = resolverRutaSqlite(KeyBoard.readString());
        try {
            int insertados = guardarAlquileresEnSqlite(ruta);
            int totalEnDb = contarAlquileresEnSqlite(ruta);
            System.out.println("Guardados " + insertados + " alquileres en SQLite (" + ruta
                    + "). Total acumulado en la tabla: " + totalEnDb + ".");
        } catch (SQLException e) {
            System.out.println("Error de SQLite al guardar los alquileres: " + e.getMessage());
        } catch (IllegalArgumentException e) {
            System.out.println("Datos no válidos para guardar en SQLite: " + e.getMessage());
        }
    }

    private void menuConsultarSqlite() {
        System.out.println("Introduzca la ruta de la base de datos SQLite a consultar (vacío = "
                + PersistenciaAlquileresSqlite.RUTA_DEFECTO + "):");
        String ruta = resolverRutaSqlite(KeyBoard.readString());
        try {
            List<Alquiler> enDb = consultarAlquileresEnSqlite(ruta);
            mostrarListaAlquileres("Alquileres guardados en SQLite (" + ruta + ")", enDb);
        } catch (SQLException e) {
            System.out.println("Error de SQLite al consultar la base de datos: " + e.getMessage());
        } catch (IllegalArgumentException e) {
            System.out.println("Error en los registros almacenados en SQLite: " + e.getMessage());
        }
    }

    private void mostrarListaAlquileres(String titulo, List<Alquiler> lista) {
        System.out.println("--- " + titulo + " (" + lista.size() + ") ---");
        if (lista.isEmpty()) {
            System.out.println("No se encontraron alquileres.");
        } else {
            for (Alquiler alq : lista) {
                System.out.println(alq);
            }
        }
        System.out.println();
    }

    public Cliente identificarCliente() {
        boolean seleccionado = false;
        Cliente cliente = null;

        while (!seleccionado) {
            System.out.println("Bienvenido al Gestor de Alquileres");
            for (int i = 0; i < clientes.size(); i++) {
                Cliente c = clientes.get(i);
                System.out.println(i + " ---> " + c.getNombre() + " - " + c.getDni());
            }
            System.out.println("Identífiquese como cliente con su número de cliente (-1 para salir):");
            int numeroCliente = KeyBoard.readInt();
            if (numeroCliente == -1) {
                return null;
            } else if (numeroCliente < 0 || numeroCliente >= clientes.size()) {
                System.out.println("identificarCliente: Número de cliente inválido.");
                return null;
            } else {
                seleccionado = true;
                cliente = clientes.get(numeroCliente);
            }
        }
        return cliente;
    }

    public Vehiculo seleccionarVehiculo(Cliente cliente) {
        boolean seleccionado = false;
        Vehiculo vehiculo = null;

        while (!seleccionado) {
            System.out.println("Estimado Sr./Sra. " + cliente.getNombre());
            System.out.println("Introduzca el número correspondiente al tipo de vehículo que desea alquilar:");
            System.out.println("0. Cancelar, 1. Turismo, 2. Motocicleta, 3. Vehículo Industrial: ");

            int tipoVehiculo = KeyBoard.readInt();
            String tipo;

            switch (tipoVehiculo) {
                case 0:
                    return null;
                case 1:
                    System.out.println("Ha seleccionado Turismo.");
                    tipo = "Turismo";
                    break;
                case 2:
                    System.out.println("Ha seleccionado Motocicleta.");
                    tipo = "Motocicleta";
                    break;
                case 3:
                    System.out.println("Ha seleccionado Vehículo Industrial.");
                    tipo = "VehiculoIndustrial";
                    break;
                default:
                    System.out.println("Opción inválida. Por favor, seleccione un tipo de vehículo válido.");
                    continue;
            }

            System.out.println("Vehiculos disponibles");
            System.out.println("Estimado Sr./Sra. " + cliente.getNombre() + "\n seleccione categoría.");
            System.out.println("Introduzca el número correspondiente a la categoría que desea alquilar:");
            System.out.println("1. Normal, 2. Superior, 3. Especial, 4.Cualquiera: ");

            int categoriaVehiculo = KeyBoard.readInt();
            List<Vehiculo> elegibles;

            switch (categoriaVehiculo) {
                case 1:
                    System.out.println("Ha seleccionado Categoría Normal.");
                    elegibles = obtenerVehiculos(tipo, Categoria.NORMAL);
                    break;
                case 2:
                    System.out.println("Ha seleccionado Categoría Superior.");
                    elegibles = obtenerVehiculos(tipo, Categoria.SUPERIOR);
                    break;
                case 3:
                    System.out.println("Ha seleccionado Categoría Especial.");
                    elegibles = obtenerVehiculos(tipo, Categoria.ESPECIAL);
                    break;
                case 4:
                    System.out.println("Ha seleccionado cualquier categoría.");
                    elegibles = obtenerVehiculos(tipo);
                    break;
                default:
                    System.out.println("Categoría no válida.");
                    continue;
            }

            if (elegibles.isEmpty()) {
                System.out.println("No hay vehículos del tipo y categoría seleccionados.");
                continue;
            }

            System.out.println("Coches elegibles");
            boolean hayAlgunoDisponible = false;
            for (int i = 0; i < elegibles.size(); i++) {
                Vehiculo v = elegibles.get(i);
                String estado = v.isDisponible() ? "[DISPONIBLE]" : "[NO DISPONIBLE]";
                if (v.isDisponible()) {
                    hayAlgunoDisponible = true;
                }
                System.out.println(i + " ---> " + estado + " " + v);
            }

            if (!hayAlgunoDisponible) {
                System.out.println("No quedan vehículos disponibles del tipo y categoría seleccionados.");
                continue;
            }

            System.out.println("Introduzca número coche (sólo si está disponible, -1 para cancelar)");
            int seleccion = KeyBoard.readInt();

            if (seleccion == -1) {
                return null;
            }

            if (seleccion < 0 || seleccion >= elegibles.size()) {
                System.out.println("Número de vehículo no válido.");
                continue;
            }

            if (!elegibles.get(seleccion).isDisponible()) {
                System.out.println("El vehículo seleccionado no está disponible.");
                continue;
            }

            vehiculo = elegibles.get(seleccion);
            seleccionado = true;
        }
        return vehiculo;
    }

    public void listarAlquileres() {
        mostrarListaAlquileres("Listado de alquileres", alquileres);
    }

    public void listarVehiculos() {
        System.out.println("Listado de vehículos");
        for (Vehiculo veh : vehiculos) {
            System.out.println(veh);
        }
        System.out.println();
    }

    public static void main(String[] args) {
        GestorAlquileresApp app = new GestorAlquileresApp();
        try {
            if (app.cargarAlquileresDesdeSqlite(PersistenciaAlquileresSqlite.RUTA_DEFECTO)) {
                System.out.println("Cargados " + app.obtenerAlquileres().size()
                        + " alquileres previos desde SQLite ("
                        + PersistenciaAlquileresSqlite.RUTA_DEFECTO + ").");
            }
        } catch (SQLException | IllegalArgumentException e) {
            System.out.println("Aviso: no se pudieron cargar datos previos de SQLite: " + e.getMessage());
        }
        app.menuPrincipal();
    }
}
