package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.sql.SQLException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

import db.GestorBD;
import domain.Usuario;

// Ventana de inicio de sesión: es la primera que se abre. Comprueba el usuario en la BD
// Si es correcto, abre la ventana principal. También permite registrarse.
public class VentanaLogin extends JFrame {

    private static final long serialVersionUID = 1L;

    private final JTextField tfUsuario = new JTextField(16);
    private final JPasswordField pfContrasena = new JPasswordField(16);

    public VentanaLogin(GestorBD gestor) {
        setTitle("GameFlow - Iniciar sesión");

        // Cabecera azul, igual que la de la ventana principal
        JLabel titulo = new JLabel("GameFlow", SwingConstants.CENTER);
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 24f));
        titulo.setForeground(Color.WHITE);
        JPanel barra = new JPanel(new BorderLayout());
        barra.setBackground(new Color(31, 78, 121));
        barra.setBorder(BorderFactory.createEmptyBorder(12, 10, 12, 10));
        barra.add(titulo);

        // Formulario: etiqueta a la izquierda, campo a la derecha
        JPanel formulario = new JPanel(new GridLayout(2, 2, 10, 12));
        formulario.setBorder(BorderFactory.createEmptyBorder(20, 30, 10, 30));
        formulario.add(new JLabel("Usuario:"));
        formulario.add(tfUsuario);
        formulario.add(new JLabel("Contraseña:"));
        formulario.add(pfContrasena);

        JButton btnEntrar = new JButton("Iniciar sesión");
        btnEntrar.addActionListener(e -> iniciarSesion(gestor));
        getRootPane().setDefaultButton(btnEntrar); // Enter pulsa Iniciar sesión

        // Registrarse abre la ventana de perfil vacía; al volver se rellena el usuario creado
        JButton btnRegistro = new JButton("Registrarse");
        btnRegistro.addActionListener(e -> {
            VentanaPerfil registro = new VentanaPerfil(this, gestor, null);
            registro.setVisible(true);
            if (registro.getUsuario() != null) {
                tfUsuario.setText(registro.getUsuario().getNombreUsuario());
                pfContrasena.requestFocusInWindow();
            }
        });

        JPanel botones = new JPanel();
        botones.setBorder(BorderFactory.createEmptyBorder(5, 0, 15, 0));
        botones.add(btnEntrar);
        botones.add(btnRegistro);

        add(barra, BorderLayout.NORTH);
        add(formulario, BorderLayout.CENTER);
        add(botones, BorderLayout.SOUTH);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        pack(); // tamaño justo para que los campos no se estiren
        setResizable(false);
        setLocationRelativeTo(null);
    }

    // Busca el usuario en la BD y comprueba la contraseña
    private void iniciarSesion(GestorBD gestor) {
        String nombreUsuario = tfUsuario.getText().trim();
        String contrasena = new String(pfContrasena.getPassword());
        if (nombreUsuario.isEmpty() || contrasena.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Escribe tu usuario y tu contraseña.", "Error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }
        try {
            Usuario usuario = gestor.buscarUsuario(nombreUsuario);
            if (usuario == null || !usuario.comprobarContrasena(contrasena)) {
                JOptionPane.showMessageDialog(this, "Usuario o contraseña incorrectos.", "Error",
                        JOptionPane.ERROR_MESSAGE);
                pfContrasena.setText("");
                return;
            }
            new VentanaPrincipal(gestor, usuario).setVisible(true);
            dispose();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "No se ha podido consultar la base de datos:\n" + ex.getMessage(),
                    "Error de base de datos", JOptionPane.ERROR_MESSAGE);
        }
    }
}
