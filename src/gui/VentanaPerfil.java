package gui;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.sql.SQLException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

import db.GestorBD;
import domain.Usuario;

// Ventana Perfil. Sirve para dos cosas:
// - usuario == null: registrarse (se crea un usuario nuevo en la BD)
// - usuario != null: ver y cambiar los datos del usuario que ha iniciado sesión
public class VentanaPerfil extends JDialog {

    private static final long serialVersionUID = 1L;

    private final JTextField tfUsuario = new JTextField(18);
    private final JPasswordField pfContrasena = new JPasswordField(18);
    private final JTextField tfNombre = new JTextField(18);
    private final JSpinner spEdad = new JSpinner(new SpinnerNumberModel(18, 18, 120, 1));
    private final JTextField tfDni = new JTextField(10);
    private Usuario usuario;

    public VentanaPerfil(Window padre, GestorBD gestor, Usuario usuario) {
        super(padre, usuario == null ? "Registrarse" : "Tu Perfil");
        setModal(true);
        this.usuario = usuario;

        // Al editar, los campos empiezan con los datos guardados
        if (usuario != null) {
            tfUsuario.setText(usuario.getNombreUsuario());
            tfUsuario.setEditable(false); // El nombre de usuario no se puede cambiar
            pfContrasena.setText(usuario.getContrasena());
            tfNombre.setText(usuario.getNombre());
            spEdad.setValue(usuario.getEdad());
            tfDni.setText(usuario.getDni());
        }

        // Formulario de cinco filas
        JPanel formulario = new JPanel(new GridLayout(5, 2, 10, 14));
        formulario.add(new JLabel("Usuario:"));
        formulario.add(tfUsuario);
        formulario.add(new JLabel("Contraseña:"));
        formulario.add(pfContrasena);
        formulario.add(new JLabel("Nombre:"));
        formulario.add(tfNombre);
        formulario.add(new JLabel("Edad:"));
        formulario.add(spEdad);
        formulario.add(new JLabel("DNI:"));
        formulario.add(tfDni);

        JButton btnGuardar = new JButton(usuario == null ? "Crear usuario" : "Guardar");
        btnGuardar.addActionListener(e -> guardar(gestor));
        getRootPane().setDefaultButton(btnGuardar); // Enter pulsa Guardar
        JPanel panelBoton = new JPanel();
        panelBoton.add(btnGuardar);

        JPanel principal = new JPanel(new BorderLayout(0, 20));
        principal.setBorder(BorderFactory.createEmptyBorder(25, 30, 20, 30));
        principal.add(formulario, BorderLayout.CENTER);
        principal.add(panelBoton, BorderLayout.SOUTH);

        add(principal);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(420, 380);
        setLocationRelativeTo(padre);
    }

    // Valida los campos y guarda en la BD (INSERT al registrarse, UPDATE al editar)
    // Con ayuda de la IA (Claude)
    private void guardar(GestorBD gestor) {
        String nombreUsuario = tfUsuario.getText().trim();
        String contrasena = new String(pfContrasena.getPassword());
        String nombre = tfNombre.getText().trim();
        String dni = tfDni.getText().trim().toUpperCase();
        if (nombreUsuario.isEmpty() || contrasena.isEmpty() || nombre.isEmpty() || dni.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Rellena todos los campos.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (!dni.matches("\\d{8}[A-Z]")) {
            JOptionPane.showMessageDialog(this, "El DNI debe tener 8 números y una letra (por ejemplo 12345678Z).",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        Usuario datos = new Usuario(nombreUsuario, contrasena, nombre, (Integer) spEdad.getValue(), dni);
        try {
            if (usuario == null) {
                // Registro: el nombre de usuario no puede estar ya cogido
                if (gestor.buscarUsuario(nombreUsuario) != null) {
                    JOptionPane.showMessageDialog(this, "El usuario \"" + nombreUsuario + "\" ya existe, elige otro.",
                            "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                gestor.insertarUsuario(datos);
                JOptionPane.showMessageDialog(this, "Usuario creado. Ya puedes iniciar sesión.", "Registro",
                        JOptionPane.INFORMATION_MESSAGE);
            } else if (gestor.actualizarUsuario(datos)) {
                JOptionPane.showMessageDialog(this, "Tus datos se han guardado correctamente.", "Perfil guardado",
                        JOptionPane.INFORMATION_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this, "Tu usuario ya no está en la base de datos.", "Error",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }
            usuario = datos;
            dispose();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "No se han podido guardar los datos:\n" + ex.getMessage(),
                    "Error de base de datos", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Usuario guardado (null si se cierra el registro sin crear nada)
    public Usuario getUsuario() {
        return usuario;
    }
}
