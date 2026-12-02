package domain;

import java.io.Serializable;
import java.util.Objects;

// Equipo de un torneo con los puntos que lleva en la clasificación
public class Equipo implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int id; // Lo asigna la BD al crearlo (0 mientras no se haya guardado)
    private final String nombre;
    private int puntos;

    // Equipo nuevo, todavía sin guardar y sin puntos
    public Equipo(String nombre) {
        this(0, nombre, 0);
    }

    // Equipo leído de la BD
    public Equipo(int id, String nombre, int puntos) {
        this.id = id;
        this.nombre = nombre;
        this.puntos = puntos;
    }

    public int getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public int getPuntos() {
        return puntos;
    }

    // Suma los puntos ganados en un partido
    public void sumarPuntos(int puntos) {
        this.puntos += puntos;
    }

    // Dos equipos son el mismo si se llaman igual (sin mirar mayúsculas)
    @Override
    public int hashCode() {
        return Objects.hash(nombre.toLowerCase());
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (obj == null)
            return false;
        if (getClass() != obj.getClass())
            return false;
        Equipo other = (Equipo) obj;
        return nombre.equalsIgnoreCase(other.nombre);
    }

    @Override
    public String toString() {
        return nombre;
    }
}
