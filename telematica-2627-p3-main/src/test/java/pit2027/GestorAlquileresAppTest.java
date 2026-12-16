package pit2027;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.time.LocalDate;
import java.util.List;

import org.junit.Test;

/**
 * Pruebas heredadas de P2 adaptadas a colecciones genéricas (RF-01 y RF-02),
 * conservando todas las comprobaciones originales y añadiendo verificación de
 * colecciones dinámicas y catálogos.
 */
public class GestorAlquileresAppTest {

    @Test
    public void obtieneVehiculosPorTipo() {
        GestorAlquileresApp gestor = new GestorAlquileresApp();

        List<Vehiculo> vehiculos = gestor.obtenerVehiculos("Turismo");

        assertEquals(3, vehiculos.size());
        for (Vehiculo vehiculo : vehiculos) {
            assertEquals("Turismo", vehiculo.getTipo());
        }
    }

    @Test
    public void obtieneVehiculosPorTipoYCategoria() {
        GestorAlquileresApp gestor = new GestorAlquileresApp();

        List<Vehiculo> vehiculos = gestor.obtenerVehiculos("Motocicleta", Categoria.SUPERIOR);

        assertEquals(1, vehiculos.size());
        assertEquals("MSA2021", vehiculos.get(0).getMatricula());
        assertEquals(Categoria.SUPERIOR, vehiculos.get(0).getCategoria());
    }

    @Test
    public void agregaYObtieneTodosLosAlquileres() {
        GestorAlquileresApp gestor = new GestorAlquileresApp();
        Cliente cliente = new Cliente("Cliente de prueba", "999");
        Vehiculo vehiculo = gestor.obtenerVehiculos("Turismo", Categoria.NORMAL).get(0);
        Alquiler alquiler = crearAlquiler(vehiculo, cliente);

        gestor.agregarAlquiler(alquiler);

        List<Alquiler> todos = gestor.obtenerAlquileres();
        assertEquals(1, todos.size());
        assertSame(alquiler, todos.get(0));
    }

    @Test
    public void obtieneAlquileresPorCliente() {
        GestorAlquileresApp gestor = new GestorAlquileresApp();
        Cliente cliente = new Cliente("Cliente de prueba", "999");
        Vehiculo vehiculo = gestor.obtenerVehiculos("Turismo", Categoria.NORMAL).get(0);
        Alquiler alquiler = crearAlquiler(vehiculo, cliente);
        gestor.agregarAlquiler(alquiler);

        List<Alquiler> alquileres = gestor.obtenerAlquileres(cliente);

        assertEquals(1, alquileres.size());
        assertSame(alquiler, alquileres.get(0));
    }

    @Test
    public void obtieneAlquileresPorVehiculo() {
        GestorAlquileresApp gestor = new GestorAlquileresApp();
        Cliente cliente = new Cliente("Cliente de prueba", "999");
        Vehiculo vehiculo = gestor.obtenerVehiculos("Turismo", Categoria.NORMAL).get(0);
        Alquiler alquiler = crearAlquiler(vehiculo, cliente);
        gestor.agregarAlquiler(alquiler);

        List<Alquiler> alquileres = gestor.obtenerAlquileres(vehiculo);

        assertEquals(1, alquileres.size());
        assertSame(alquiler, alquileres.get(0));
    }

    @Test
    public void catalogosInicialesConservanSeisClientesYNueveVehiculos() {
        GestorAlquileresApp gestor = new GestorAlquileresApp();

        assertEquals(6, gestor.obtenerClientes().size());
        assertEquals(9, gestor.obtenerVehiculos().size());
        assertEquals("001", gestor.obtenerClientes().get(0).getDni());
        assertEquals("006", gestor.obtenerClientes().get(5).getDni());
        assertTrue(gestor.obtenerAlquileres().isEmpty());
    }

    @Test
    public void permiteRegistrarMasDeMilAlquileresSinLimiteDeArray() {
        // RF-01: Verifica que ArrayList supera el límite fijo de 1000 posiciones del array de P2
        GestorAlquileresApp gestor = new GestorAlquileresApp();
        Cliente cliente = gestor.obtenerClientes().get(0);
        Vehiculo vehiculo = gestor.obtenerVehiculos().get(0);

        int total = 1050;
        for (int i = 0; i < total; i++) {
            gestor.agregarAlquiler(crearAlquiler(vehiculo, cliente));
        }

        List<Alquiler> alquileres = gestor.obtenerAlquileres();
        assertEquals(total, alquileres.size());
        assertSame(cliente, alquileres.get(total - 1).getCliente());
        assertSame(vehiculo, alquileres.get(total - 1).getVehiculo());
    }

    @Test(expected = IllegalArgumentException.class)
    public void rechazaAgregarAlquilerNulo() {
        GestorAlquileresApp gestor = new GestorAlquileresApp();
        gestor.agregarAlquiler(null);
    }

    @Test
    public void filtrarCatalogoConTipoOCategoriaInvalidoDevuelveListaVacia() {
        GestorAlquileresApp gestor = new GestorAlquileresApp();

        assertTrue(gestor.obtenerVehiculos("Barco").isEmpty());
        assertTrue(gestor.obtenerVehiculos(null).isEmpty());
        assertTrue(gestor.obtenerVehiculos("Turismo", null).isEmpty());
    }

    @Test
    public void alquilarVehiculoLoMarcaNoDisponibleEImpideAlquilarloAOtroCliente() {
        GestorAlquileresApp gestor = new GestorAlquileresApp();
        Cliente clara = gestor.obtenerClientes().get(0);
        Cliente aitor = gestor.obtenerClientes().get(1);
        Vehiculo turismo = gestor.obtenerVehiculos("Turismo", Categoria.NORMAL).get(0);

        assertTrue(turismo.isDisponible());

        Alquiler alquiler = gestor.alquilarVehiculo(clara, turismo, LocalDate.of(2026, 12, 9), 3);

        assertFalse(turismo.isDisponible());
        assertEquals(1, gestor.obtenerVehiculosAlquilados().size());
        assertSame(turismo, gestor.obtenerVehiculosAlquilados().get(0));
        assertEquals(150, gestor.calcularPrecioAlquiler(alquiler));

        try {
            gestor.alquilarVehiculo(aitor, turismo, LocalDate.of(2026, 12, 9), 2);
            fail("No debería permitir alquilar un vehículo ya alquilado por otro cliente");
        } catch (IllegalStateException esperado) {
            assertTrue(esperado.getMessage().contains(turismo.getMatricula()));
        }
        assertEquals(1, gestor.obtenerAlquileres().size());
    }

    @Test
    public void devolverVehiculoRestauraDisponibilidadYPermiteNuevoAlquiler() {
        GestorAlquileresApp gestor = new GestorAlquileresApp();
        Cliente clara = gestor.obtenerClientes().get(0);
        Vehiculo turismo = gestor.obtenerVehiculos("Turismo", Categoria.NORMAL).get(0);
        LocalDate hoy = LocalDate.of(2026, 12, 9);

        // Tres ciclos de alquiler + devolución verifican disponibilidad y tarifa cliente frecuente
        Alquiler q1 = gestor.alquilarVehiculo(clara, turismo, hoy, 3);
        assertEquals(150, gestor.calcularPrecioAlquiler(q1));
        gestor.devolverVehiculo(turismo);
        assertTrue(turismo.isDisponible());

        Alquiler q2 = gestor.alquilarVehiculo(clara, turismo, hoy, 3);
        assertEquals(150, gestor.calcularPrecioAlquiler(q2));
        gestor.devolverVehiculo(turismo);

        Alquiler q3 = gestor.alquilarVehiculo(clara, turismo, hoy, 3);
        assertEquals(PoliticasDePrecios.ClienteFrecuente, gestor.determinarPoliticaPrecio(clara));
        assertEquals(120, gestor.calcularPrecioAlquiler(q3));
        assertFalse(turismo.isDisponible());
    }

    @Test(expected = IllegalStateException.class)
    public void devolverVehiculoYaDisponibleLanzaExcepcion() {
        GestorAlquileresApp gestor = new GestorAlquileresApp();
        Vehiculo turismo = gestor.obtenerVehiculos().get(0);
        gestor.devolverVehiculo(turismo);
    }

    private Alquiler crearAlquiler(Vehiculo vehiculo, Cliente cliente) {
        return new Alquiler(vehiculo, cliente,
                LocalDate.of(2026, 9, 20), LocalDate.of(2026, 9, 22));
    }
}
