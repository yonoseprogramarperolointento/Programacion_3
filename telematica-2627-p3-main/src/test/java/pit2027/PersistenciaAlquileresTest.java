package pit2027;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.List;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * Pruebas unitarias de persistencia en ficheros JSON UTF-8 y conservación del estado
 * ante fallos (RF-06, RF-07 y RF-09).
 */
public class PersistenciaAlquileresTest {

    @Rule
    public TemporaryFolder carpetaTemporal = new TemporaryFolder();

    @Test
    public void guardaYRecuperaVariosAlquileresConservandoFechasYAsociaciones() throws IOException {
        GestorAlquileresApp origen = new GestorAlquileresApp();
        Cliente clara = origen.obtenerClientes().get(0); // 001
        Cliente aitor = origen.obtenerClientes().get(1); // 002
        Vehiculo turismo = origen.obtenerVehiculos("Turismo", Categoria.NORMAL).get(0);
        Vehiculo moto = origen.obtenerVehiculos("Motocicleta", Categoria.NORMAL).get(0);
        Vehiculo industrial = origen.obtenerVehiculos("VehiculoIndustrial", Categoria.NORMAL).get(0);

        LocalDate d1 = LocalDate.of(2026, 10, 28);
        LocalDate d2 = LocalDate.of(2026, 10, 30);
        origen.agregarAlquiler(new Alquiler(turismo, clara, d1, d2));
        origen.agregarAlquiler(new Alquiler(moto, aitor, d1.plusDays(1), d1.plusDays(1)));
        origen.agregarAlquiler(new Alquiler(industrial, clara, d1.plusDays(2), d2.plusDays(2)));
        // Registro repetido permitido según CONTRATO-JSON.md
        origen.agregarAlquiler(new Alquiler(turismo, clara, d1, d2));

        Path fichero = carpetaTemporal.newFile("alquileres.json").toPath();
        origen.guardarAlquileres(fichero);

        GestorAlquileresApp destino = new GestorAlquileresApp();
        destino.recuperarAlquileres(fichero);

        List<Alquiler> recuperados = destino.obtenerAlquileres();
        assertEquals(4, recuperados.size());

        // Debe reutilizar exactamente los objetos de los catálogos del gestor destino
        assertSame(destino.obtenerClientes().get(0), recuperados.get(0).getCliente());
        assertSame(destino.obtenerVehiculos("Turismo", Categoria.NORMAL).get(0), recuperados.get(0).getVehiculo());
        assertEquals(d1, recuperados.get(0).getFechaInicio());
        assertEquals(d2, recuperados.get(0).getFechaFin());

        assertSame(destino.obtenerClientes().get(1), recuperados.get(1).getCliente());
        assertSame(destino.obtenerVehiculos("Motocicleta", Categoria.NORMAL).get(0), recuperados.get(1).getVehiculo());
        assertSame(destino.obtenerVehiculos("VehiculoIndustrial", Categoria.NORMAL).get(0),
                recuperados.get(2).getVehiculo());
        assertEquals(d1, recuperados.get(3).getFechaInicio());
    }

    @Test
    public void recuperarSustituyeAlquileresAnterioresSinDuplicarNiAcumular() throws IOException {
        GestorAlquileresApp gestor = new GestorAlquileresApp();
        Cliente clara = gestor.obtenerClientes().get(0);
        Cliente aitor = gestor.obtenerClientes().get(1);
        Vehiculo turismo = gestor.obtenerVehiculos().get(0);
        Vehiculo moto = gestor.obtenerVehiculos().get(1);

        gestor.agregarAlquiler(new Alquiler(turismo, clara,
                LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 3)));
        Path fichero = carpetaTemporal.newFile("uno.json").toPath();
        gestor.guardarAlquileres(fichero);

        // Añadimos más registros en memoria antes de recuperar
        gestor.agregarAlquiler(new Alquiler(moto, aitor,
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 2)));
        gestor.agregarAlquiler(new Alquiler(moto, clara,
                LocalDate.of(2026, 11, 5), LocalDate.of(2026, 11, 6)));
        assertEquals(3, gestor.obtenerAlquileres().size());

        // Al recuperar, debe sustituir los 3 actuales por el único registro del fichero
        gestor.recuperarAlquileres(fichero);

        List<Alquiler> actuales = gestor.obtenerAlquileres();
        assertEquals(1, actuales.size());
        assertSame(clara, actuales.get(0).getCliente());
        assertSame(turismo, actuales.get(0).getVehiculo());
        assertEquals(LocalDate.of(2026, 10, 1), actuales.get(0).getFechaInicio());
    }

    @Test
    public void permiteGuardarYRecuperarColeccionVacia() throws IOException {
        GestorAlquileresApp gestor = new GestorAlquileresApp();
        Path fichero = carpetaTemporal.newFile("vacio.json").toPath();

        gestor.guardarAlquileres(fichero);

        String contenido = new String(Files.readAllBytes(fichero), StandardCharsets.UTF_8);
        assertEquals("[]", contenido);

        // Añadimos un alquiler y recuperamos el fichero vacío para comprobar sustitución
        gestor.agregarAlquiler(new Alquiler(gestor.obtenerVehiculos().get(0),
                gestor.obtenerClientes().get(0),
                LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 2)));
        gestor.recuperarAlquileres(fichero);
        assertTrue(gestor.obtenerAlquileres().isEmpty());
    }

    @Test
    public void recuperaCorrectamenteElFicheroDeEjemploProporcionado() throws IOException {
        Path ejemplo = Paths.get("ejemplos", "alquileres.json");
        if (!Files.exists(ejemplo)) {
            ejemplo = Paths.get("telematica-2627-p3-main", "ejemplos", "alquileres.json");
        }
        assertTrue("Debe existir ejemplos/alquileres.json", Files.exists(ejemplo));

        GestorAlquileresApp gestor = new GestorAlquileresApp();
        gestor.recuperarAlquileres(ejemplo);

        List<Alquiler> lista = gestor.obtenerAlquileres();
        assertEquals(2, lista.size());
        assertSame(gestor.obtenerClientes().get(0), lista.get(0).getCliente());
        assertSame(gestor.obtenerVehiculos().get(0), lista.get(0).getVehiculo());
        assertSame(gestor.obtenerClientes().get(1), lista.get(1).getCliente());
        assertSame(gestor.obtenerVehiculos().get(1), lista.get(1).getVehiculo());
    }

    @Test
    public void ficheroInexistenteLanzaIOExceptionYConservaEstadoAnterior() {
        GestorAlquileresApp gestor = new GestorAlquileresApp();
        Alquiler previo = new Alquiler(gestor.obtenerVehiculos().get(0),
                gestor.obtenerClientes().get(0),
                LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 2));
        gestor.agregarAlquiler(previo);

        Path inexistente = carpetaTemporal.getRoot().toPath().resolve("no-existe.json");
        try {
            gestor.recuperarAlquileres(inexistente);
            fail("Debería lanzar IOException al leer un fichero inexistente");
        } catch (IOException esperado) {
            // Comportamiento esperado
        }

        assertEquals(1, gestor.obtenerAlquileres().size());
        assertSame(previo, gestor.obtenerAlquileres().get(0));
    }

    @Test
    public void falloDeConversionTrasRegistroValidoConservaIntegroElEstadoAnterior() throws IOException {
        GestorAlquileresApp gestor = new GestorAlquileresApp();
        Alquiler previo = new Alquiler(gestor.obtenerVehiculos().get(0),
                gestor.obtenerClientes().get(0),
                LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 2));
        gestor.agregarAlquiler(previo);

        // Primer registro válido, segundo registro con DNI inexistente
        String jsonConFalloAlFinal = "["
                + "{\"dni\":\"001\",\"matricula\":\"TNA2020\",\"fechaInicio\":\"2026-10-28\",\"fechaFin\":\"2026-10-30\"},"
                + "{\"dni\":\"999\",\"matricula\":\"MNA2021\",\"fechaInicio\":\"2026-10-29\",\"fechaFin\":\"2026-10-30\"}"
                + "]";
        Path fichero = carpetaTemporal.newFile("parcial-invalido.json").toPath();
        Files.write(fichero, jsonConFalloAlFinal.getBytes(StandardCharsets.UTF_8));

        try {
            gestor.recuperarAlquileres(fichero);
            fail("Debería lanzar IllegalArgumentException por DNI desconocido");
        } catch (IllegalArgumentException esperado) {
            // Comportamiento esperado
        }

        assertEquals(1, gestor.obtenerAlquileres().size());
        assertSame(previo, gestor.obtenerAlquileres().get(0));
    }

    @Test
    public void jsonMalFormadoOFechaErroneaConservaEstadoAnterior() throws IOException {
        GestorAlquileresApp gestor = new GestorAlquileresApp();
        Alquiler previo = new Alquiler(gestor.obtenerVehiculos().get(0),
                gestor.obtenerClientes().get(0),
                LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 2));
        gestor.agregarAlquiler(previo);

        Path corrupto = carpetaTemporal.newFile("corrupto.json").toPath();
        Files.write(corrupto, "{esto no es un array".getBytes(StandardCharsets.UTF_8));

        try {
            gestor.recuperarAlquileres(corrupto);
            fail("Debería rechazar JSON mal formado");
        } catch (IllegalArgumentException esperado) {
            // Comportamiento esperado
        }

        Path fechaInvalida = carpetaTemporal.newFile("fecha-invalida.json").toPath();
        String jsonFecha = "[{\"dni\":\"001\",\"matricula\":\"TNA2020\","
                + "\"fechaInicio\":\"2026-10-30\",\"fechaFin\":\"2026-10-28\"}]";
        Files.write(fechaInvalida, jsonFecha.getBytes(StandardCharsets.UTF_8));

        try {
            gestor.recuperarAlquileres(fechaInvalida);
            fail("Debería rechazar fechaFin anterior a fechaInicio");
        } catch (IllegalArgumentException esperado) {
            // Comportamiento esperado
        }

        assertEquals(1, gestor.obtenerAlquileres().size());
        assertSame(previo, gestor.obtenerAlquileres().get(0));
    }

    @Test(expected = IOException.class)
    public void falloDeEscrituraEnDirectorioLanzaIOException() throws IOException {
        GestorAlquileresApp gestor = new GestorAlquileresApp();
        Path directorioInvalidoComoFichero = carpetaTemporal.newFolder("subcarpeta").toPath();

        gestor.guardarAlquileres(directorioInvalidoComoFichero);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rutaVaciaLanzaIllegalArgumentException() throws IOException {
        GestorAlquileresApp gestor = new GestorAlquileresApp();
        gestor.guardarAlquileres("   ");
    }
}
