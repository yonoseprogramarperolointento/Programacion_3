package pit2027;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;

/**
 * Interfaz gráfica básica en Swing (actividad opcional RF-O2) compatible con Java 8.
 * Reutiliza íntegramente la lógica de {@link GestorAlquileresApp} sin duplicarla:
 * alquiler y devolución con control de disponibilidad, filtros, ordenación,
 * informe agregado y persistencia JSON UTF-8.
 */
public class GestorAlquileresSwingApp extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final String OPCION_TODOS = "Todos";
    private static final String OPCION_TODAS = "Todas";

    // Inyección del gestor: toda la lógica de negocio, Streams y persistencia se delega aquí (0 duplicación)
    private final GestorAlquileresApp gestor;

    // Componentes de la pestaña de vehículos y alquileres
    private JComboBox<ItemCliente> comboClienteAlquiler;
    private JComboBox<String> comboTipoCatalogo;
    private JComboBox<String> comboCategoriaCatalogo;
    private JSpinner spinnerDias;
    private JCheckBox checkAutoGuardarSqlite;
    private DefaultTableModel modeloVehiculos;
    private JTable tablaVehiculos;
    private List<Vehiculo> vehiculosMostrados = new ArrayList<>();

    // Componentes de la pestaña de consultas, ordenación e informe
    private JComboBox<ItemCliente> comboClienteFiltro;
    private JComboBox<String> comboTipoFiltro;
    private JTextField campoFechaDesde;
    private JTextField campoFechaHasta;
    private JCheckBox checkOrdenarFecha;
    private DefaultTableModel modeloAlquileres;
    private JTable tablaAlquileres;

    // Barra de estado
    private JLabel etiquetaEstado;

    /**
     * Crea la ventana principal conectada a una instancia existente del gestor.
     *
     * @param gestor instancia de lógica de negocio a reutilizar
     */
    public GestorAlquileresSwingApp(GestorAlquileresApp gestor) {
        super("Gestor de Alquileres — Práctica 3");
        if (gestor == null) {
            throw new IllegalArgumentException("El gestor no puede ser nulo.");
        }
        this.gestor = gestor;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(980, 580);
        setLocationRelativeTo(null);

        construirInterfaz();
        refrescarCatalogoVehiculos();
        refrescarTablaAlquileres();
        actualizarEstado();
    }

    private void construirInterfaz() {
        setLayout(new BorderLayout(8, 8));

        JTabbedPane pestanas = new JTabbedPane();
        pestanas.addTab("Vehículos y alquiler", crearPanelVehiculos());
        pestanas.addTab("Consultas, ordenación e informe", crearPanelConsultas());

        add(pestanas, BorderLayout.CENTER);
        add(crearBarraInferior(), BorderLayout.SOUTH);
    }

    /////////////////////////////////////////////////////////////////////////////////////
    // PESTAÑA 1: VEHÍCULOS, DISPONIBILIDAD, ALQUILER Y DEVOLUCIÓN

    private JPanel crearPanelVehiculos() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Filtros del catálogo
        JPanel barraFiltros = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        barraFiltros.setBorder(BorderFactory.createTitledBorder("Filtrar catálogo de vehículos"));

        comboTipoCatalogo = new JComboBox<>(new String[] {
                OPCION_TODOS, "Turismo", "Motocicleta", "VehiculoIndustrial"
        });
        comboCategoriaCatalogo = new JComboBox<>(new String[] {
                OPCION_TODAS, Categoria.NORMAL.name(), Categoria.SUPERIOR.name(), Categoria.ESPECIAL.name()
        });

        comboTipoCatalogo.addActionListener(e -> refrescarCatalogoVehiculos());
        comboCategoriaCatalogo.addActionListener(e -> refrescarCatalogoVehiculos());

        barraFiltros.add(new JLabel("Tipo:"));
        barraFiltros.add(comboTipoCatalogo);
        barraFiltros.add(new JLabel("Categoría:"));
        barraFiltros.add(comboCategoriaCatalogo);

        // Tabla de vehículos
        modeloVehiculos = crearModeloNoEditable(new String[] {
                "Matrícula", "Tipo", "Categoría", "Año", "Precio base (€/día)", "Estado"
        });
        tablaVehiculos = new JTable(modeloVehiculos);
        tablaVehiculos.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablaVehiculos.getTableHeader().setReorderingAllowed(false);

        // Panel de acciones (alquilar y devolver)
        JPanel panelAcciones = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        panelAcciones.setBorder(BorderFactory.createTitledBorder("Operaciones con el vehículo seleccionado"));

        comboClienteAlquiler = new JComboBox<>();
        for (Cliente c : gestor.obtenerClientes()) {
            comboClienteAlquiler.addItem(new ItemCliente(c));
        }

        spinnerDias = new JSpinner(new SpinnerNumberModel(3, 1, 365, 1));

        JButton btnAlquilar = new JButton("Alquilar seleccionado");
        btnAlquilar.addActionListener(e -> accionAlquilarVehiculo());

        JButton btnDevolver = new JButton("Devolver seleccionado");
        btnDevolver.addActionListener(e -> accionDevolverVehiculo());

        checkAutoGuardarSqlite = new JCheckBox(
                "Guardar nuevos en SQLite (" + PersistenciaAlquileresSqlite.RUTA_DEFECTO + ")", true);

        panelAcciones.add(new JLabel("Cliente:"));
        panelAcciones.add(comboClienteAlquiler);
        panelAcciones.add(new JLabel("Días:"));
        panelAcciones.add(spinnerDias);
        panelAcciones.add(btnAlquilar);
        panelAcciones.add(btnDevolver);
        panelAcciones.add(checkAutoGuardarSqlite);

        panel.add(barraFiltros, BorderLayout.NORTH);
        panel.add(new JScrollPane(tablaVehiculos), BorderLayout.CENTER);
        panel.add(panelAcciones, BorderLayout.SOUTH);
        return panel;
    }

    private void refrescarCatalogoVehiculos() {
        String tipo = (String) comboTipoCatalogo.getSelectedItem();
        String catTexto = (String) comboCategoriaCatalogo.getSelectedItem();

        if (OPCION_TODOS.equals(tipo)) {
            if (OPCION_TODAS.equals(catTexto)) {
                vehiculosMostrados = new ArrayList<>(gestor.obtenerVehiculos());
            } else {
                Categoria categoria = Categoria.valueOf(catTexto);
                vehiculosMostrados = gestor.obtenerVehiculos().stream()
                        .filter(v -> v.getCategoria() == categoria)
                        .collect(Collectors.toList());
            }
        } else if (OPCION_TODAS.equals(catTexto)) {
            vehiculosMostrados = gestor.obtenerVehiculos(tipo);
        } else {
            vehiculosMostrados = gestor.obtenerVehiculos(tipo, Categoria.valueOf(catTexto));
        }

        modeloVehiculos.setRowCount(0);
        for (Vehiculo v : vehiculosMostrados) {
            modeloVehiculos.addRow(new Object[] {
                    v.getMatricula(),
                    v.getTipo(),
                    v.getCategoria().name(),
                    v.getAnnio(),
                    v.getPrecioBase(),
                    v.isDisponible() ? "Disponible" : "Alquilado"
            });
        }
        actualizarEstado();
    }

    private void accionAlquilarVehiculo() {
        int fila = tablaVehiculos.getSelectedRow();
        if (fila < 0 || fila >= vehiculosMostrados.size()) {
            JOptionPane.showMessageDialog(this,
                    "Seleccione primero un vehículo de la tabla.",
                    "Sin selección", JOptionPane.WARNING_MESSAGE);
            return;
        }

        ItemCliente itemCliente = (ItemCliente) comboClienteAlquiler.getSelectedItem();
        Vehiculo vehiculo = vehiculosMostrados.get(fila);
        int dias = ((Integer) spinnerDias.getValue()).intValue();

        try {
            Alquiler alquiler = gestor.alquilarVehiculo(
                    itemCliente.cliente, vehiculo, LocalDate.now(), dias);
            PoliticasDePrecios politica = gestor.determinarPoliticaPrecio(itemCliente.cliente);
            int coste = gestor.calcularPrecioAlquiler(alquiler);

            String infoSqlite = "";
            if (checkAutoGuardarSqlite.isSelected()) {
                try {
                    gestor.guardarAlquilerEnSqlite(alquiler, PersistenciaAlquileresSqlite.RUTA_DEFECTO);
                    infoSqlite = "\nGuardado también en SQLite ("
                            + PersistenciaAlquileresSqlite.RUTA_DEFECTO + ").";
                } catch (SQLException sqlEx) {
                    infoSqlite = "\nAviso: no se pudo guardar en SQLite (" + sqlEx.getMessage() + ").";
                }
            }

            refrescarCatalogoVehiculos();
            refrescarTablaAlquileres();

            String nombreTarifa = (politica == PoliticasDePrecios.ClienteFrecuente)
                    ? "Cliente frecuente"
                    : "Normal";
            JOptionPane.showMessageDialog(this,
                    "Alquiler registrado correctamente.\n"
                            + "Cliente: " + itemCliente.cliente.getNombre() + "\n"
                            + "Vehículo: " + vehiculo.getMatricula() + " (" + vehiculo.getTipo() + ")\n"
                            + "Periodo: " + alquiler.getFechaInicio() + " a " + alquiler.getFechaFin() + "\n"
                            + "Tarifa: " + nombreTarifa + " — Coste: " + coste + " €" + infoSqlite,
                    "Alquiler realizado", JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            JOptionPane.showMessageDialog(this,
                    ex.getMessage(),
                    "No se pudo alquilar", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void accionDevolverVehiculo() {
        int fila = tablaVehiculos.getSelectedRow();
        if (fila < 0 || fila >= vehiculosMostrados.size()) {
            JOptionPane.showMessageDialog(this,
                    "Seleccione en la tabla el vehículo que desea devolver.",
                    "Sin selección", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Vehiculo vehiculo = vehiculosMostrados.get(fila);
        try {
            gestor.devolverVehiculo(vehiculo);
            String infoSqlite = "";
            if (checkAutoGuardarSqlite.isSelected()) {
                try {
                    gestor.marcarDevueltoEnSqlite(vehiculo, PersistenciaAlquileresSqlite.RUTA_DEFECTO);
                    infoSqlite = "\nEstado actualizado también en SQLite.";
                } catch (SQLException sqlEx) {
                    infoSqlite = "\nAviso: no se pudo actualizar SQLite (" + sqlEx.getMessage() + ").";
                }
            }
            refrescarCatalogoVehiculos();
            JOptionPane.showMessageDialog(this,
                    "Vehículo " + vehiculo.getMatricula() + " devuelto. Ya vuelve a estar disponible." + infoSqlite,
                    "Devolución registrada", JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            JOptionPane.showMessageDialog(this,
                    ex.getMessage(),
                    "No se pudo devolver", JOptionPane.WARNING_MESSAGE);
        }
    }

    /////////////////////////////////////////////////////////////////////////////////////
    // PESTAÑA 2: CONSULTAS, FILTROS, ORDENACIÓN E INFORME (RF-03, RF-04 y RF-05)

    private JPanel crearPanelConsultas() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel panelFiltros = new JPanel(new GridBagLayout());
        panelFiltros.setBorder(BorderFactory.createTitledBorder("Filtros de alquileres (opcionales)"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.anchor = GridBagConstraints.WEST;

        comboClienteFiltro = new JComboBox<>();
        comboClienteFiltro.addItem(new ItemCliente(null));
        for (Cliente c : gestor.obtenerClientes()) {
            comboClienteFiltro.addItem(new ItemCliente(c));
        }

        comboTipoFiltro = new JComboBox<>(new String[] {
                OPCION_TODOS, "Turismo", "Motocicleta", "VehiculoIndustrial"
        });

        campoFechaDesde = new JTextField(10);
        campoFechaHasta = new JTextField(10);
        checkOrdenarFecha = new JCheckBox("Ordenar por fecha de inicio (ascendente)");

        JButton btnAplicar = new JButton("Aplicar filtros");
        btnAplicar.addActionListener(e -> refrescarTablaAlquileres());

        JButton btnLimpiar = new JButton("Limpiar filtros");
        btnLimpiar.addActionListener(e -> {
            comboClienteFiltro.setSelectedIndex(0);
            comboTipoFiltro.setSelectedIndex(0);
            campoFechaDesde.setText("");
            campoFechaHasta.setText("");
            checkOrdenarFecha.setSelected(false);
            refrescarTablaAlquileres();
        });

        JButton btnInforme = new JButton("Mostrar informe agregado");
        btnInforme.addActionListener(e -> {
            InformeAlquileres informe = gestor.generarInformeAlquileres();
            JOptionPane.showMessageDialog(this,
                    informe.toString(),
                    "Informe agregado de alquileres", JOptionPane.INFORMATION_MESSAGE);
        });

        // Fila 0
        gbc.gridx = 0; gbc.gridy = 0; panelFiltros.add(new JLabel("Cliente:"), gbc);
        gbc.gridx = 1; panelFiltros.add(comboClienteFiltro, gbc);
        gbc.gridx = 2; panelFiltros.add(new JLabel("Tipo vehículo:"), gbc);
        gbc.gridx = 3; panelFiltros.add(comboTipoFiltro, gbc);

        // Fila 1
        gbc.gridx = 0; gbc.gridy = 1; panelFiltros.add(new JLabel("Inicio desde (yyyy-MM-dd):"), gbc);
        gbc.gridx = 1; panelFiltros.add(campoFechaDesde, gbc);
        gbc.gridx = 2; panelFiltros.add(new JLabel("Inicio hasta (yyyy-MM-dd):"), gbc);
        gbc.gridx = 3; panelFiltros.add(campoFechaHasta, gbc);

        // Fila 2
        JPanel filaBotones = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filaBotones.add(checkOrdenarFecha);
        filaBotones.add(btnAplicar);
        filaBotones.add(btnLimpiar);
        filaBotones.add(btnInforme);

        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 4;
        panelFiltros.add(filaBotones, gbc);

        modeloAlquileres = crearModeloNoEditable(new String[] {
                "Cliente", "DNI", "Matrícula", "Tipo", "Fecha inicio", "Fecha fin"
        });
        tablaAlquileres = new JTable(modeloAlquileres);
        tablaAlquileres.getTableHeader().setReorderingAllowed(false);

        panel.add(panelFiltros, BorderLayout.NORTH);
        panel.add(new JScrollPane(tablaAlquileres), BorderLayout.CENTER);
        return panel;
    }

    private void refrescarTablaAlquileres() {
        try {
            ItemCliente itemCliente = (ItemCliente) comboClienteFiltro.getSelectedItem();
            Cliente cliente = (itemCliente != null) ? itemCliente.cliente : null;

            String tipoSel = (String) comboTipoFiltro.getSelectedItem();
            String tipo = OPCION_TODOS.equals(tipoSel) ? null : tipoSel;

            LocalDate desde = parsearFechaOpcional(campoFechaDesde.getText());
            LocalDate hasta = parsearFechaOpcional(campoFechaHasta.getText());

            List<Alquiler> lista;
            if (cliente == null && tipo == null && desde == null && hasta == null
                    && checkOrdenarFecha.isSelected()) {
                lista = gestor.obtenerAlquileresOrdenadosPorFechaInicio();
            } else {
                lista = gestor.filtrarAlquileres(cliente, tipo, desde, hasta);
                if (checkOrdenarFecha.isSelected()) {
                    lista = lista.stream()
                            .sorted(Comparator.comparing(Alquiler::getFechaInicio)
                                    .thenComparing(a -> a.getVehiculo().getMatricula()))
                            .collect(Collectors.toList());
                }
            }

            modeloAlquileres.setRowCount(0);
            for (Alquiler a : lista) {
                modeloAlquileres.addRow(new Object[] {
                        a.getCliente().getNombre(),
                        a.getCliente().getDni(),
                        a.getVehiculo().getMatricula(),
                        a.getVehiculo().getTipo(),
                        a.getFechaInicio().toString(),
                        a.getFechaFin().toString()
                });
            }
            actualizarEstado();
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this,
                    ex.getMessage(),
                    "Criterio de filtro no válido", JOptionPane.ERROR_MESSAGE);
        }
    }

    private LocalDate parsearFechaOpcional(String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(texto.trim());
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(
                    "Formato de fecha inválido (use yyyy-MM-dd): " + texto.trim(), ex);
        }
    }

    /////////////////////////////////////////////////////////////////////////////////////
    // BARRA INFERIOR: PERSISTENCIA JSON UTF-8 Y ESTADO (RF-06, RF-07 y RF-09)

    private JPanel crearBarraInferior() {
        JPanel barra = new JPanel(new BorderLayout(8, 4));
        barra.setBorder(BorderFactory.createEmptyBorder(4, 10, 8, 10));

        JPanel botonesPersistencia = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        JButton btnGuardar = new JButton("Guardar JSON...");
        btnGuardar.addActionListener(e -> accionGuardarJson());

        JButton btnRecuperar = new JButton("Recuperar JSON...");
        btnRecuperar.addActionListener(e -> accionRecuperarJson());

        JButton btnGuardarSqlite = new JButton("Guardar en SQLite...");
        btnGuardarSqlite.addActionListener(e -> accionGuardarSqlite());

        JButton btnCargarSqlite = new JButton("Cargar SQLite...");
        btnCargarSqlite.addActionListener(e -> accionCargarSqlite());

        botonesPersistencia.add(btnGuardar);
        botonesPersistencia.add(btnRecuperar);
        botonesPersistencia.add(btnGuardarSqlite);
        botonesPersistencia.add(btnCargarSqlite);

        etiquetaEstado = new JLabel();
        etiquetaEstado.setFont(etiquetaEstado.getFont().deriveFont(Font.PLAIN, 12f));

        barra.add(botonesPersistencia, BorderLayout.WEST);
        barra.add(etiquetaEstado, BorderLayout.EAST);
        return barra;
    }

    private void accionGuardarJson() {
        JFileChooser selector = crearSelectorJson("Guardar alquileres en JSON");
        if (selector.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File destino = selector.getSelectedFile();
            try {
                gestor.guardarAlquileres(destino.toPath());
                JOptionPane.showMessageDialog(this,
                        "Guardados " + gestor.obtenerAlquileres().size()
                                + " alquileres en:\n" + destino.getAbsolutePath(),
                        "Guardado correcto", JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException | IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this,
                        "No se pudo guardar el fichero:\n" + ex.getMessage(),
                        "Error al guardar", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void accionRecuperarJson() {
        JFileChooser selector = crearSelectorJson("Recuperar alquileres desde JSON");
        if (selector.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File origen = selector.getSelectedFile();
            try {
                gestor.recuperarAlquileres(origen.toPath());
                refrescarTablaAlquileres();
                JOptionPane.showMessageDialog(this,
                        "Recuperados " + gestor.obtenerAlquileres().size()
                                + " alquileres desde:\n" + origen.getAbsolutePath(),
                        "Recuperación correcta", JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException | IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this,
                        "Error al recuperar el fichero:\n" + ex.getMessage()
                                + "\n\nSe conservan intactos los "
                                + gestor.obtenerAlquileres().size()
                                + " alquileres anteriores en memoria.",
                        "Error al recuperar", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void accionGuardarSqlite() {
        JFileChooser selector = crearSelectorSqlite("Guardar alquileres en SQLite");
        selector.setSelectedFile(new File(PersistenciaAlquileresSqlite.RUTA_DEFECTO));
        if (selector.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File destino = selector.getSelectedFile();
            try {
                int insertados = gestor.guardarAlquileresEnSqlite(destino.getAbsolutePath());
                int totalEnDb = gestor.contarAlquileresEnSqlite(destino.getAbsolutePath());
                JOptionPane.showMessageDialog(this,
                        "Guardados " + insertados + " alquileres en SQLite:\n"
                                + destino.getAbsolutePath()
                                + "\nTotal de registros en la tabla alquileres: " + totalEnDb,
                        "Guardado en SQLite", JOptionPane.INFORMATION_MESSAGE);
            } catch (SQLException | IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this,
                        "No se pudo guardar en SQLite:\n" + ex.getMessage(),
                        "Error SQLite", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void accionCargarSqlite() {
        JFileChooser selector = crearSelectorSqlite("Cargar alquileres desde SQLite");
        selector.setSelectedFile(new File(PersistenciaAlquileresSqlite.RUTA_DEFECTO));
        if (selector.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File origen = selector.getSelectedFile();
            try {
                boolean cargado = gestor.cargarAlquileresDesdeSqlite(origen.getAbsolutePath());
                if (!cargado) {
                    JOptionPane.showMessageDialog(this,
                            "El fichero seleccionado no existe:\n" + origen.getAbsolutePath(),
                            "Fichero no encontrado", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                refrescarCatalogoVehiculos();
                refrescarTablaAlquileres();
                JOptionPane.showMessageDialog(this,
                        "Cargados " + gestor.obtenerAlquileres().size()
                                + " alquileres desde SQLite:\n" + origen.getAbsolutePath(),
                        "Carga desde SQLite correcta", JOptionPane.INFORMATION_MESSAGE);
            } catch (SQLException | IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this,
                        "No se pudo cargar desde SQLite:\n" + ex.getMessage()
                                + "\n\nSe conservan intactos los datos anteriores en memoria.",
                        "Error SQLite", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private JFileChooser crearSelectorJson(String titulo) {
        JFileChooser selector = new JFileChooser(new File("."));
        selector.setDialogTitle(titulo);
        selector.setFileFilter(new FileNameExtensionFilter("Ficheros JSON (*.json)", "json"));
        return selector;
    }

    private JFileChooser crearSelectorSqlite(String titulo) {
        JFileChooser selector = new JFileChooser(new File("."));
        selector.setDialogTitle(titulo);
        selector.setFileFilter(new FileNameExtensionFilter("Bases de datos SQLite (*.db, *.sqlite)", "db", "sqlite"));
        return selector;
    }

    private void actualizarEstado() {
        long disponibles = gestor.obtenerVehiculos().stream()
                .filter(Vehiculo::isDisponible)
                .count();
        int totalVehiculos = gestor.obtenerVehiculos().size();
        etiquetaEstado.setText("Alquileres registrados: " + gestor.obtenerAlquileres().size()
                + "   |   Vehículos disponibles: " + disponibles + "/" + totalVehiculos);
    }

    private DefaultTableModel crearModeloNoEditable(String[] columnas) {
        // Impide edición directa de celdas en la tabla para mantener sincronía con el modelo de dominio
        return new DefaultTableModel(columnas, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    /**
     * Envoltorio ligero para mostrar el cliente de forma legible en los JComboBox
     * sin depender del formato JSON de {@link Cliente#toString()}.
     */
    private static class ItemCliente {
        private final Cliente cliente;

        ItemCliente(Cliente cliente) {
            this.cliente = cliente;
        }

        @Override
        public String toString() {
            if (cliente == null) {
                return OPCION_TODOS;
            }
            return cliente.getDni() + " - " + cliente.getNombre();
        }
    }

    public static void main(String[] args) {
        // invokeLater garantiza que toda la GUI se cree y manipule en el hilo de eventos de Swing (EDT)
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // Si no se puede aplicar el aspecto nativo, se usa el predeterminado de Swing.
            }
            GestorAlquileresApp gestor = new GestorAlquileresApp();
            String avisoCarga = null;
            try {
                gestor.cargarAlquileresDesdeSqlite(PersistenciaAlquileresSqlite.RUTA_DEFECTO);
            } catch (SQLException | IllegalArgumentException ex) {
                avisoCarga = ex.getMessage();
            }
            GestorAlquileresSwingApp ventana = new GestorAlquileresSwingApp(gestor);
            ventana.setVisible(true);
            if (avisoCarga != null) {
                JOptionPane.showMessageDialog(ventana,
                        "No se pudieron cargar los datos iniciales de SQLite:\n" + avisoCarga,
                        "Aviso SQLite", JOptionPane.WARNING_MESSAGE);
            }
        });
    }
}
