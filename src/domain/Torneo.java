package domain;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

//IAG (herramienta: Claude)
//ADAPTADO (fase 3: se añade el formato del torneo)
// Torneo de un deporte con sus equipos, ubicaciones y partidos
public class Torneo implements Serializable {

    private static final long serialVersionUID = 1L;

    //IAG (herramienta: Claude)
    //CON-CAMBIOS (Formato de las fechas clásico, pero añade STRICT que rechaza fechas imposibles como 31/02/2027)
    public static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    private final int id; // lo asigna la BD al insertar (0 mientras no se haya guardado)
    private final String deporte;
    private final LocalDate fechaInicio;
    private final LocalDate fechaFin;
    private final Formato formato;
    private final List<Equipo> equipos = new ArrayList<>();
    private final List<String> ubicaciones = new ArrayList<>();
    private final List<Partido> partidos = new ArrayList<>();

    // Liga nueva, todavía sin guardar
    public Torneo(String deporte, LocalDate fechaInicio, LocalDate fechaFin, List<String> ubicaciones) {
        this(0, deporte, fechaInicio, fechaFin, ubicaciones, Formato.LIGA);
    }

    // Liga leída de la BD
    public Torneo(int id, String deporte, LocalDate fechaInicio, LocalDate fechaFin, List<String> ubicaciones) {
        this(id, deporte, fechaInicio, fechaFin, ubicaciones, Formato.LIGA);
    }

    // Torneo nuevo con su formato, todavía sin guardar
    public Torneo(String deporte, LocalDate fechaInicio, LocalDate fechaFin, List<String> ubicaciones,
            Formato formato) {
        this(0, deporte, fechaInicio, fechaFin, ubicaciones, formato);
    }

    // Torneo leído de la BD con su formato
    public Torneo(int id, String deporte, LocalDate fechaInicio, LocalDate fechaFin, List<String> ubicaciones,
            Formato formato) {
        if (fechaFin.isBefore(fechaInicio)) {
            throw new IllegalArgumentException("La fecha de fin no puede ser anterior a la de inicio.");
        }
        this.id = id;
        this.deporte = deporte;
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
        this.formato = formato;
        this.ubicaciones.addAll(ubicaciones);
    }

    public int getId() {
        return id;
    }

    public String getDeporte() {
        return deporte;
    }

    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    public LocalDate getFechaFin() {
        return fechaFin;
    }

    public Formato getFormato() {
        return formato;
    }

    // "01/10/2026 - 28/02/2027"
    public String getFechasTexto() {
        return fechaInicio.format(FORMATO_FECHA) + " - " + fechaFin.format(FORMATO_FECHA);
    }

    public List<Equipo> getEquipos() {
        return Collections.unmodifiableList(equipos);
    }

    public List<String> getUbicaciones() {
        return Collections.unmodifiableList(ubicaciones);
    }

    public List<Partido> getPartidos() {
        return Collections.unmodifiableList(partidos);
    }

    // Equipo del torneo con ese nombre, o null si no hay ninguno
    public Equipo buscarEquipo(String nombre) {
        for (Equipo equipo : equipos) {
            if (equipo.getNombre().equalsIgnoreCase(nombre)) {
                return equipo;
            }
        }
        return null;
    }

    // No se admiten dos equipos con el mismo nombre (usa equals de Equipo)
    public void addEquipo(Equipo equipo) {
        if (equipos.contains(equipo)) {
            throw new IllegalArgumentException("El equipo \"" + equipo + "\" está repetido.");
        }
        equipos.add(equipo);
    }
    
    //IAG (herramienta: Claude)
    //CON-CAMBIOS (añade excepciones para evitar errores)
    // El partido debe ser entre equipos del torneo y dentro de sus fechas
    public void addPartido(Partido partido) {
        if (!equipos.contains(partido.getLocal()) || !equipos.contains(partido.getVisitante())) {
            throw new IllegalArgumentException("El partido " + partido + " tiene equipos que no son del torneo.");
        }
        if (partido.getFecha().isBefore(fechaInicio) || partido.getFecha().isAfter(fechaFin)) {
            throw new IllegalArgumentException("El partido " + partido + " está fuera de las fechas del torneo.");
        }
        partidos.add(partido);
        partidos.sort(Comparator.comparing(Partido::getFecha)); // siempre ordenados por fecha
    }

    // Equipos ordenados por puntos (de más a menos) y, si empatan, por nombre
    public List<Equipo> getClasificacion() {
        List<Equipo> clasificacion = new ArrayList<>(equipos);
        clasificacion.sort(Comparator.comparingInt(Equipo::getPuntos).reversed().thenComparing(Equipo::getNombre));
        return clasificacion;
    }

    
    //IAG (herramienta: Claude)
    //CON-CAMBIOS (primero se ha hecho el código a mano, y al terminar, para evitar todo tipo de errores lógicos se ha usado la IA para completar
    //la generación de el calendario de los torneos.
    
    // ---------- Generación del calendario (liga a una vuelta) ----------

    // Jornadas necesarias para que todos jueguen una vez contra todos.
    // Con un número impar de equipos se cuenta un hueco más (en cada jornada descansa uno).
    public int getNumeroJornadas() {
        int huecos = equipos.size() % 2 == 0 ? equipos.size() : equipos.size() + 1;
        return huecos - 1;
    }

    // Se juega una jornada por semana, comprueba que la última cabe antes de la fecha de fin
    public boolean cabeCalendario() {
        return !fechaInicio.plusWeeks(getNumeroJornadas() - 1).isAfter(fechaFin);
    }

    // Partidos de una jornada (0 = la primera) con el método del círculo, el primer equipo se
    // queda fijo y los demás giran una posición en cada jornada. Así nadie repite rival.
    public List<Partido> generarJornada(int jornada) {
        List<Equipo> huecos = new ArrayList<>(equipos);
        if (huecos.size() % 2 != 0) {
            huecos.add(null); // a quien le toque este hueco, descansa
        }
        int n = huecos.size();
        LocalDate fecha = fechaInicio.plusWeeks(jornada);

        List<Partido> jornadaPartidos = new ArrayList<>();
        for (int i = 0; i < n / 2; i++) {
            // Se enfrentan el hueco i y el hueco n-1-i (el primero con el último, etc.)
            Equipo uno = huecos.get(posicionEnJornada(i, jornada, n));
            Equipo otro = huecos.get(posicionEnJornada(n - 1 - i, jornada, n));
            if (uno != null && otro != null) {
                String ubicacion = ubicaciones.get(i % ubicaciones.size()); // se reparten las ubicaciones
                // En jornadas impares se cambia quién juega en casa, para repartir local y visitante
                if (jornada % 2 == 0) {
                    jornadaPartidos.add(new Partido(fecha, ubicacion, uno, otro));
                } else {
                    jornadaPartidos.add(new Partido(fecha, ubicacion, otro, uno));
                }
            }
        }
        return jornadaPartidos;
    }

    // Qué equipo de la lista ocupa un hueco en una jornada (el hueco 0 nunca se mueve)
    private int posicionEnJornada(int hueco, int jornada, int n) {
        if (hueco == 0) {
            return 0;
        }
        return 1 + (hueco - 1 + jornada) % (n - 1);
    }

    // Dos torneos son el mismo si coinciden deporte y fechas
    @Override
    public int hashCode() {
        return Objects.hash(deporte.toLowerCase(), fechaInicio, fechaFin);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null) {
            return false;
        }
        if (getClass() != obj.getClass()) {
            return false;
        }
        Torneo other = (Torneo) obj;
        return deporte.equalsIgnoreCase(other.deporte) && Objects.equals(fechaInicio, other.fechaInicio)
                && Objects.equals(fechaFin, other.fechaFin);
    }

    @Override
    public String toString() {
        return deporte;
    }
}
