package domain;

// Formato de un torneo: todos contra todos o por eliminación
public enum Formato {
    LIGA("Liga"), ELIMINATORIA("Eliminatoria");

    private final String nombre;

    Formato(String nombre) {
        this.nombre = nombre;
    }

    // Es el texto que se ve en el desplegable de VentanaCrearTorneo
    @Override
    public String toString() {
        return nombre;
    }
}
