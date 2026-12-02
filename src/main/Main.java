package main;

import java.sql.SQLException;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import db.GestorBD;
import gui.VentanaLogin;

public class Main {

    public static void main(String[] args) {
        GestorBD gestor = new GestorBD("resources/db/gameflow.db");

        try {
            gestor.crearBD("resources/data");
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null, "No se pudo crear la base de datos:\n" + e.getMessage(),
                    "Error de base de datos", JOptionPane.ERROR_MESSAGE);
            return;
        }

   
        SwingUtilities.invokeLater(() -> new VentanaLogin(gestor).setVisible(true));
    }
}
