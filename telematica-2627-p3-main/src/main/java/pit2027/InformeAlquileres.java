package pit2027;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

/**
 * Representa el informe agregado de alquileres (RF-05):
 * total de alquileres registrados y recuento agrupado por tipo de vehículo.
 */
public class InformeAlquileres {

    private final long totalAlquileres;
    private final Map<String, Long> recuentoPorTipo;

    /**
     * Crea un informe inmutable con el total de alquileres y el recuento por tipo.
     *
     * @param totalAlquileres número total de alquileres contabilizados
     * @param recuentoPorTipo mapa con la cantidad de alquileres por tipo de vehículo
     */
    public InformeAlquileres(long totalAlquileres, Map<String, Long> recuentoPorTipo) {
        this.totalAlquileres = totalAlquileres;
        // Copia defensiva en TreeMap (orden alfabético por tipo) envuelta como mapa inmutable
        Map<String, Long> copiaOrdenada = new TreeMap<>();
        if (recuentoPorTipo != null) {
            copiaOrdenada.putAll(recuentoPorTipo);
        }
        this.recuentoPorTipo = Collections.unmodifiableMap(copiaOrdenada);
    }

    public long getTotalAlquileres() {
        return totalAlquileres;
    }

    /**
     * Devuelve un mapa inmutable con el recuento de alquileres por tipo de vehículo.
     *
     * @return mapa tipo de vehículo -> número de alquileres
     */
    public Map<String, Long> getRecuentoPorTipo() {
        return recuentoPorTipo;
    }

    /**
     * Devuelve el número de alquileres para un tipo de vehículo concreto, o 0 si no aparece.
     *
     * @param tipo tipo de vehículo (por ejemplo, "Turismo", "Motocicleta", "VehiculoIndustrial")
     * @return cantidad de alquileres de ese tipo
     */
    public long getRecuentoDeTipo(String tipo) {
        if (tipo == null) {
            return 0L;
        }
        return recuentoPorTipo.getOrDefault(tipo, 0L);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== Informe agregado de alquileres ===").append(System.lineSeparator());
        sb.append("Total de alquileres: ").append(totalAlquileres).append(System.lineSeparator());
        sb.append("Recuento por tipo de vehículo:").append(System.lineSeparator());
        if (recuentoPorTipo.isEmpty()) {
            sb.append("  (Sin alquileres registrados)").append(System.lineSeparator());
        } else {
            for (Map.Entry<String, Long> entrada : recuentoPorTipo.entrySet()) {
                sb.append("  - ").append(entrada.getKey()).append(": ")
                        .append(entrada.getValue()).append(System.lineSeparator());
            }
        }
        return sb.toString();
    }
}
