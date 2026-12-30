package domain;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;

//IAG (herramienta: Claude)
//ADAPTADO (fase 3: se añade el número de cruce)
// Partido entre dos equipos de un torneo; el resultado es null hasta que se juega
public class Partido implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final int PUNTOS_VICTORIA = 3;
    public static final int PUNTOS_EMPATE = 1;

    private final int id; // lo asigna la BD al crearlo (0 mientras no se haya guardado)
    private final LocalDate fecha;
    private final String ubicacion;
    private final Equipo local;
    private final Equipo visitante;
    private final int cruce; // número de cruce del cuadro (0 si es un partido de liga)
    private Integer golesLocal;
    private Integer golesVisitante;


    // Partido nuevo, sin jugar
    public Partido(LocalDate fecha, String ubicacion, Equipo local, Equipo visitante) {
        this(0, fecha, ubicacion, local, visitante, null, null);
    }
    
    //IAG (herramienta: Claude)
    //CON-CAMBIOS (se añade el quals junto a una excepción para evitar que un equipo juegue contra si mismo)
    // Partido de liga leído de la BD (los goles pueden ser null)
    public Partido(int id, LocalDate fecha, String ubicacion, Equipo local, Equipo visitante, Integer golesLocal,
            Integer golesVisitante) {
        this(id, fecha, ubicacion, local, visitante, golesLocal, golesVisitante, 0);
    }

    // Partido leído de la BD con su número de cruce
    public Partido(int id, LocalDate fecha, String ubicacion, Equipo local, Equipo visitante, Integer golesLocal,
            Integer golesVisitante, int cruce) {
        if (local.equals(visitante)) {
            throw new IllegalArgumentException("Un equipo no puede jugar contra sí mismo (" + local + ").");
        }
        this.id = id;
        this.fecha = fecha;
        this.ubicacion = ubicacion;
        this.local = local;
        this.visitante = visitante;
        this.golesLocal = golesLocal;
        this.golesVisitante = golesVisitante;
        this.cruce = cruce;
    }

    public int getId() {
        return id;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public String getUbicacion() {
        return ubicacion;
    }

    public Equipo getLocal() {
        return local;
    }

    public Equipo getVisitante() {
        return visitante;
    }

    public int getCruce() {
        return cruce;
    }

    public Integer getGolesLocal() {
        return golesLocal;
    }

    public Integer getGolesVisitante() {
        return golesVisitante;
    }

    // Guarda el resultado y reparte los puntos: 3 al que gana, 1 a cada uno si empatan
    public void registrarResultado(int golesLocal, int golesVisitante) {
        if (isJugado()) {
            throw new IllegalStateException("El partido " + this + " ya tiene resultado.");
        }
        if (golesLocal < 0 || golesVisitante < 0) {
            throw new IllegalArgumentException("El resultado no puede ser negativo.");
        }
        if (cruce != 0 && golesLocal == golesVisitante) {
            throw new IllegalArgumentException("En una eliminatoria no puede haber empate.");
        }
        this.golesLocal = golesLocal;
        this.golesVisitante = golesVisitante;
        if (golesLocal > golesVisitante) {
            local.sumarPuntos(PUNTOS_VICTORIA);
        } else if (golesLocal < golesVisitante) {
            visitante.sumarPuntos(PUNTOS_VICTORIA);
        } else {
            local.sumarPuntos(PUNTOS_EMPATE);
            visitante.sumarPuntos(PUNTOS_EMPATE);
        }
    }

    public boolean isJugado() {
        return golesLocal != null && golesVisitante != null;
    }

    // si se ha jugado devuelve el resultado de el partido, sino "Pendiente"
    public String getResultado() {
        return isJugado() ? golesLocal + " - " + golesVisitante : "Pendiente";
    }

    // Dos partidos son el mismo si coinciden fecha y equipos
    @Override
    public int hashCode() {
        return Objects.hash(fecha, local, visitante);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (obj == null)
            return false;
        if (getClass() != obj.getClass())
            return false;
        Partido other = (Partido) obj;
        return Objects.equals(fecha, other.fecha) && Objects.equals(local, other.local)
                && Objects.equals(visitante, other.visitante);
    }

    @Override
    public String toString() {
        return local + " - " + visitante;
    }
}
