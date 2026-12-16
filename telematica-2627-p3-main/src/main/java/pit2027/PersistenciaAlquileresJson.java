package pit2027;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Capa de entrada/salida en ficheros JSON UTF-8 para alquileres (RF-06 y RF-07).
 * Delega la conversión entre objetos Java y texto JSON en {@link ConversorAlquileresJson}
 * sin modificar la clase auxiliar proporcionada.
 */
public class PersistenciaAlquileresJson {

    private final ConversorAlquileresJson conversor;

    public PersistenciaAlquileresJson() {
        this.conversor = new ConversorAlquileresJson();
    }

    /**
     * Serializa la lista de alquileres y la escribe en el fichero indicado usando UTF-8.
     *
     * @param ruta fichero de destino
     * @param alquileres colección de alquileres a guardar (puede estar vacía)
     * @throws IOException si ocurre un error al abrir o escribir el fichero
     * @throws IllegalArgumentException si la ruta es nula o algún alquiler es inválido
     */
    public void guardar(Path ruta, List<Alquiler> alquileres) throws IOException {
        if (ruta == null) {
            throw new IllegalArgumentException("La ruta del fichero no puede ser nula.");
        }
        // 1) Serializa en memoria con el auxiliar del profesor; 2) Escribe en UTF-8 cerrando con try-with-resources
        String textoJson = conversor.serializar(alquileres);
        try (BufferedWriter writer = Files.newBufferedWriter(ruta, StandardCharsets.UTF_8)) {
            writer.write(textoJson);
        }
    }

    /**
     * Lee un fichero JSON en UTF-8 y reconstruye una lista completa de alquileres
     * enlazados con los catálogos de clientes y vehículos existentes.
     *
     * @param ruta fichero de origen
     * @param clientes catálogo actual de clientes
     * @param vehiculos catálogo actual de vehículos
     * @return nueva lista completa de alquileres recuperados
     * @throws IOException si el fichero no existe o no se puede leer
     * @throws IllegalArgumentException si la ruta es nula o el contenido JSON es inválido
     */
    public List<Alquiler> recuperar(Path ruta, List<Cliente> clientes, List<Vehiculo> vehiculos)
            throws IOException {
        if (ruta == null) {
            throw new IllegalArgumentException("La ruta del fichero no puede ser nula.");
        }
        // Lectura por bloques en UTF-8 con cierre automático del recurso (compatible con Java 8)
        StringBuilder contenido = new StringBuilder();
        try (BufferedReader reader = Files.newBufferedReader(ruta, StandardCharsets.UTF_8)) {
            char[] buffer = new char[4096];
            int leidos;
            while ((leidos = reader.read(buffer)) != -1) {
                contenido.append(buffer, 0, leidos);
            }
        }
        // Reutiliza los objetos existentes de clientes y vehículos; lanza excepción sin lista parcial si algo falla
        return conversor.deserializar(contenido.toString(), clientes, vehiculos);
    }
}
