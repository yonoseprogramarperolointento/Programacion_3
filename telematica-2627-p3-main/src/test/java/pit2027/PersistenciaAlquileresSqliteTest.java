package pit2027;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * Pruebas unitarias de la ampliación opcional de persistencia en SQLite (RF-O1).
 */
public class PersistenciaAlquileresSqliteTest {

    @Rule
    public TemporaryFolder carpetaTemporal = new TemporaryFolder();

    @Test
    public void guardaYConsultaUnNuevoAlquilerEnSqliteConservandoAsociaciones() throws Exception {
        GestorAlquileresApp gestor = new GestorAlquileresApp();
        Cliente clara = gestor.obtenerClientes().get(0); // 001
        Vehiculo turismo = gestor.obtenerVehiculos("Turismo", Categoria.NORMAL).get(0); // TNA2020
        Alquiler alquiler = gestor.alquilarVehiculo(clara, turismo, LocalDate.of(2026, 12, 9), 3);

        File db = new File(carpetaTemporal.getRoot(), "prueba.db");
        gestor.guardarAlquilerEnSqlite(alquiler, db.getAbsolutePath());

        assertTrue("Debe haberse creado el fichero SQLite", db.exists());
        assertEquals(1, gestor.contarAlquileresEnSqlite(db.getAbsolutePath()));

        List<Alquiler> guardados = gestor.consultarAlquileresEnSqlite(db.getAbsolutePath());
        assertEquals(1, guardados.size());
        assertSame(clara, guardados.get(0).getCliente());
        assertSame(turismo, guardados.get(0).getVehiculo());
        assertEquals(LocalDate.of(2026, 12, 9), guardados.get(0).getFechaInicio());
        assertEquals(LocalDate.of(2026, 12, 11), guardados.get(0).getFechaFin());
    }

    @Test
    public void guardaVariosAlquileresEnTransaccionYVerificaOrdenYCantidad() throws Exception {
        GestorAlquileresApp gestor = new GestorAlquileresApp();
        Cliente clara = gestor.obtenerClientes().get(0);
        Cliente aitor = gestor.obtenerClientes().get(1);
        Vehiculo turismo = gestor.obtenerVehiculos("Turismo", Categoria.NORMAL).get(0);
        Vehiculo moto = gestor.obtenerVehiculos("Motocicleta", Categoria.NORMAL).get(0);
        Vehiculo industrial = gestor.obtenerVehiculos("VehiculoIndustrial", Categoria.NORMAL).get(0);

        gestor.agregarAlquiler(new Alquiler(turismo, clara, LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 3)));
        gestor.agregarAlquiler(new Alquiler(moto, aitor, LocalDate.of(2026, 10, 5), LocalDate.of(2026, 10, 6)));
        gestor.agregarAlquiler(new Alquiler(industrial, clara, LocalDate.of(2026, 10, 8), LocalDate.of(2026, 10, 10)));

        File db = new File(carpetaTemporal.getRoot(), "varios.db");
        int insertados = gestor.guardarAlquileresEnSqlite(db.getAbsolutePath());

        assertEquals(3, insertados);
        assertEquals(3, gestor.contarAlquileresEnSqlite(db.getAbsolutePath()));

        List<Alquiler> recuperados = gestor.consultarAlquileresEnSqlite(db.getAbsolutePath());
        assertEquals(3, recuperados.size());
        assertSame(turismo, recuperados.get(0).getVehiculo());
        assertSame(moto, recuperados.get(1).getVehiculo());
        assertSame(industrial, recuperados.get(2).getVehiculo());
        // No altera la lista en memoria del gestor
        assertEquals(3, gestor.obtenerAlquileres().size());
    }

    @Test
    public void baseDeDatosNuevaVaciaDevuelveCeroRegistrosYListaVacia() throws Exception {
        GestorAlquileresApp gestor = new GestorAlquileresApp();
        File db = new File(carpetaTemporal.getRoot(), "vacia.db");

        assertEquals(0, gestor.contarAlquileresEnSqlite(db.getAbsolutePath()));
        assertTrue(gestor.consultarAlquileresEnSqlite(db.getAbsolutePath()).isEmpty());
    }

    @Test(expected = IllegalArgumentException.class)
    public void rechazaGuardarAlquilerNuloEnSqlite() throws Exception {
        GestorAlquileresApp gestor = new GestorAlquileresApp();
        File db = new File(carpetaTemporal.getRoot(), "nulo.db");
        gestor.guardarAlquilerEnSqlite(null, db.getAbsolutePath());
    }

    @Test(expected = SQLException.class)
    public void rutaDirectorioInvalidaLanzaSQLException() throws Exception {
        GestorAlquileresApp gestor = new GestorAlquileresApp();
        File directorio = carpetaTemporal.newFolder("no-es-fichero-db");
        gestor.contarAlquileresEnSqlite(directorio.getAbsolutePath());
    }

    @Test
    public void cargarDesdeSqliteRestauraAlquileresYDisponibilidadYRespetaDevoluciones() throws Exception {
        GestorAlquileresApp sesion1 = new GestorAlquileresApp();
        Cliente clara = sesion1.obtenerClientes().get(0);
        Vehiculo turismo = sesion1.obtenerVehiculos("Turismo", Categoria.NORMAL).get(0);
        Vehiculo moto = sesion1.obtenerVehiculos("Motocicleta", Categoria.NORMAL).get(0);

        File db = new File(carpetaTemporal.getRoot(), "sesion.db");
        Alquiler a1 = sesion1.alquilarVehiculo(clara, turismo, LocalDate.of(2026, 12, 9), 3);
        Alquiler a2 = sesion1.alquilarVehiculo(clara, moto, LocalDate.of(2026, 12, 9), 2);
        sesion1.guardarAlquilerEnSqlite(a1, db.getAbsolutePath());
        sesion1.guardarAlquilerEnSqlite(a2, db.getAbsolutePath());

        // Devolvemos la moto y lo reflejamos en SQLite; el turismo sigue alquilado
        sesion1.devolverVehiculo(moto);
        sesion1.marcarDevueltoEnSqlite(moto, db.getAbsolutePath());

        // Nueva sesión: carga desde SQLite
        GestorAlquileresApp sesion2 = new GestorAlquileresApp();
        assertTrue(sesion2.cargarAlquileresDesdeSqlite(db.getAbsolutePath()));

        assertEquals(2, sesion2.obtenerAlquileres().size());
        assertFalse(sesion2.obtenerVehiculos("Turismo", Categoria.NORMAL).get(0).isDisponible());
        assertTrue(sesion2.obtenerVehiculos("Motocicleta", Categoria.NORMAL).get(0).isDisponible());
    }

    @Test
    public void cargarDesdeSqliteInexistenteDevuelveFalseSinCrearFichero() throws Exception {
        GestorAlquileresApp gestor = new GestorAlquileresApp();
        File inexistente = new File(carpetaTemporal.getRoot(), "no-existe-todavia.db");

        assertFalse(gestor.cargarAlquileresDesdeSqlite(inexistente.getAbsolutePath()));
        assertFalse(inexistente.exists());
        assertTrue(gestor.obtenerAlquileres().isEmpty());
    }
}
