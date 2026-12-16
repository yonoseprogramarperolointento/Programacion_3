package pit2027;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;

/**
 * Pruebas unitarias para filtros, ordenación e informe agregado con Streams
 * (RF-03, RF-04 y RF-05).
 */
public class ConsultasEInformesTest {

    private GestorAlquileresApp gestor;
    private Cliente clara;
    private Cliente aitor;
    private Cliente lola;
    private Vehiculo turismoNormal;
    private Vehiculo motoNormal;
    private Vehiculo industrialNormal;
    private Vehiculo turismoSuperior;

    private Alquiler a1;
    private Alquiler a2;
    private Alquiler a3;
    private Alquiler a4;

    @Before
    public void prepararDatos() {
        gestor = new GestorAlquileresApp();
        clara = gestor.obtenerClientes().get(0); // 001
        aitor = gestor.obtenerClientes().get(1); // 002
        lola = gestor.obtenerClientes().get(2);  // 003

        turismoNormal = gestor.obtenerVehiculos("Turismo", Categoria.NORMAL).get(0);           // TNA2020
        motoNormal = gestor.obtenerVehiculos("Motocicleta", Categoria.NORMAL).get(0);          // MNA2021
        industrialNormal = gestor.obtenerVehiculos("VehiculoIndustrial", Categoria.NORMAL).get(0); // CNA2019
        turismoSuperior = gestor.obtenerVehiculos("Turismo", Categoria.SUPERIOR).get(0);       // TSA2024

        // Registros introducidos deliberadamente fuera de orden cronológico
        a1 = new Alquiler(turismoNormal, clara, LocalDate.of(2026, 10, 20), LocalDate.of(2026, 10, 25));
        a2 = new Alquiler(motoNormal, aitor, LocalDate.of(2026, 10, 10), LocalDate.of(2026, 10, 12));
        a3 = new Alquiler(industrialNormal, clara, LocalDate.of(2026, 10, 15), LocalDate.of(2026, 10, 18));
        a4 = new Alquiler(turismoSuperior, aitor, LocalDate.of(2026, 10, 15), LocalDate.of(2026, 10, 16));

        gestor.agregarAlquiler(a1);
        gestor.agregarAlquiler(a2);
        gestor.agregarAlquiler(a3);
        gestor.agregarAlquiler(a4);
    }

    @Test
    public void filtroIndividualPorCliente() {
        List<Alquiler> deClara = gestor.filtrarPorCliente(clara);

        assertEquals(2, deClara.size());
        assertSame(a1, deClara.get(0));
        assertSame(a3, deClara.get(1));
        assertTrue(gestor.filtrarPorCliente(lola).isEmpty());
    }

    @Test
    public void filtroIndividualPorTipoDeVehiculo() {
        List<Alquiler> turismos = gestor.filtrarPorTipoVehiculo("Turismo");
        List<Alquiler> motos = gestor.filtrarPorTipoVehiculo("Motocicleta");

        assertEquals(2, turismos.size());
        assertSame(a1, turismos.get(0));
        assertSame(a4, turismos.get(1));
        assertEquals(1, motos.size());
        assertSame(a2, motos.get(0));
        assertTrue(gestor.filtrarPorTipoVehiculo("Desconocido").isEmpty());
    }

    @Test
    public void filtroIndividualPorIntervaloInclusivoDeFechasInicio() {
        // Extremos inclusivos: 2026-10-10 y 2026-10-15 deben incluirse; 2026-10-20 no
        List<Alquiler> enRango = gestor.filtrarPorFechasInicio(
                LocalDate.of(2026, 10, 10), LocalDate.of(2026, 10, 15));

        assertEquals(3, enRango.size());
        assertSame(a2, enRango.get(0));
        assertSame(a3, enRango.get(1));
        assertSame(a4, enRango.get(2));

        // Solo considera fechaInicio (no solapamiento: a1 termina el 25 pero empieza el 20)
        List<Alquiler> soloDia22 = gestor.filtrarPorFechasInicio(
                LocalDate.of(2026, 10, 22), LocalDate.of(2026, 10, 24));
        assertTrue(soloDia22.isEmpty());
    }

    @Test
    public void filtroCombinadoClienteYTipo() {
        List<Alquiler> resultado = gestor.filtrarPorClienteYTipo(clara, "Turismo");

        assertEquals(1, resultado.size());
        assertSame(a1, resultado.get(0));
        assertTrue(gestor.filtrarPorClienteYTipo(clara, "Motocicleta").isEmpty());
    }

    @Test
    public void filtroCombinadoClienteYFechas() {
        List<Alquiler> resultado = gestor.filtrarPorClienteYFechas(
                clara, LocalDate.of(2026, 10, 15), LocalDate.of(2026, 10, 19));

        assertEquals(1, resultado.size());
        assertSame(a3, resultado.get(0));
    }

    @Test
    public void filtroCombinadoTipoYFechas() {
        List<Alquiler> resultado = gestor.filtrarPorTipoYFechas(
                "Turismo", LocalDate.of(2026, 10, 15), LocalDate.of(2026, 10, 15));

        assertEquals(1, resultado.size());
        assertSame(a4, resultado.get(0));
    }

    @Test
    public void criteriosAusentesNoRestringenResultado() {
        assertEquals(4, gestor.filtrarPorCliente(null).size());
        assertEquals(4, gestor.filtrarPorTipoVehiculo(null).size());
        assertEquals(4, gestor.filtrarPorTipoVehiculo("   ").size());
        assertEquals(4, gestor.filtrarPorFechasInicio(null, null).size());
        assertEquals(3, gestor.filtrarPorFechasInicio(LocalDate.of(2026, 10, 15), null).size());
        assertEquals(1, gestor.filtrarPorFechasInicio(null, LocalDate.of(2026, 10, 10)).size());
    }

    @Test(expected = IllegalArgumentException.class)
    public void filtroConIntervaloDeFechasInvertidoLanzaExcepcion() {
        gestor.filtrarPorFechasInicio(LocalDate.of(2026, 10, 20), LocalDate.of(2026, 10, 10));
    }

    @Test
    public void ordenaPorFechaInicioAscendenteSinAlterarColeccionOriginal() {
        List<Alquiler> ordenados = gestor.obtenerAlquileresOrdenadosPorFechaInicio();

        assertEquals(4, ordenados.size());
        assertSame(a2, ordenados.get(0)); // 2026-10-10
        assertSame(a3, ordenados.get(1)); // 2026-10-15, CNA2019
        assertSame(a4, ordenados.get(2)); // 2026-10-15, TSA2024
        assertSame(a1, ordenados.get(3)); // 2026-10-20

        // Verificar que la lista interna del gestor conserva el orden original de inserción
        List<Alquiler> originales = gestor.obtenerAlquileres();
        assertSame(a1, originales.get(0));
        assertSame(a2, originales.get(1));
        assertSame(a3, originales.get(2));
        assertSame(a4, originales.get(3));
    }

    @Test
    public void informeAgregadoCalculaTotalYRecuentosCoherentesSinAlterarDatos() {
        InformeAlquileres informe = gestor.generarInformeAlquileres();

        assertEquals(4L, informe.getTotalAlquileres());
        Map<String, Long> porTipo = informe.getRecuentoPorTipo();
        assertEquals(Long.valueOf(2L), porTipo.get("Turismo"));
        assertEquals(Long.valueOf(1L), porTipo.get("Motocicleta"));
        assertEquals(Long.valueOf(1L), porTipo.get("VehiculoIndustrial"));

        long sumaRecuentos = porTipo.values().stream().mapToLong(Long::longValue).sum();
        assertEquals(informe.getTotalAlquileres(), sumaRecuentos);

        // No modifica los registros almacenados
        assertEquals(4, gestor.obtenerAlquileres().size());
        assertTrue(informe.toString().contains("Total de alquileres: 4"));
    }

    @Test
    public void informeYConsultasFuncionanSinAlquileres() {
        GestorAlquileresApp gestorVacio = new GestorAlquileresApp();

        assertTrue(gestorVacio.filtrarPorTipoVehiculo("Turismo").isEmpty());
        assertTrue(gestorVacio.obtenerAlquileresOrdenadosPorFechaInicio().isEmpty());

        InformeAlquileres informe = gestorVacio.generarInformeAlquileres();
        assertEquals(0L, informe.getTotalAlquileres());
        assertTrue(informe.getRecuentoPorTipo().isEmpty());
        assertEquals(0L, informe.getRecuentoDeTipo("Turismo"));
    }
}
