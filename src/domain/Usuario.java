package domain;

import java.io.Serializable;
import java.util.Objects;

// Usuario de la aplicación, entra con su nombre de usuario y su contraseña
public class Usuario implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String nombreUsuario; // identifica al usuario (clave en la BD)
    private final String contrasena;
    private final String nombre;
    private final int edad;
    private final String dni;

    public Usuario(String nombreUsuario, String contrasena, String nombre, int edad, String dni) {
        this.nombreUsuario = nombreUsuario;
        this.contrasena = contrasena;
        this.nombre = nombre;
        this.edad = edad;
        this.dni = dni;
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public String getContrasena() {
        return contrasena;
    }

    public String getNombre() {
        return nombre;
    }

    public int getEdad() {
        return edad;
    }

    public String getDni() {
        return dni;
    }

    // Comprueba la contraseña escrita en el login
    public boolean comprobarContrasena(String contrasena) {
        return this.contrasena.equals(contrasena);
    }

    // Dos usuarios son el mismo si tienen el mismo nombre de usuario
    @Override
    public int hashCode() {
        return Objects.hash(nombreUsuario);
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
        Usuario other = (Usuario) obj;
        return Objects.equals(nombreUsuario, other.nombreUsuario);
    }

    @Override
    public String toString() {
        return nombreUsuario;
    }
}
