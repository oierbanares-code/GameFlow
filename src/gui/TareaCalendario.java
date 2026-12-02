package gui;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import javax.swing.SwingUtilities;

import db.GestorBD;
import domain.Partido;
import domain.Torneo;

public class TareaCalendario implements Runnable {

    private static final int PAUSA_JORNADA = 400;

    private final GestorBD gestor;
    private final Torneo torneo;
    private final VentanaPartidos ventana;

    public TareaCalendario(GestorBD gestor, Torneo torneo, VentanaPartidos ventana) {
        this.gestor = gestor;
        this.torneo = torneo;
        this.ventana = ventana;
    }

    @Override
    public void run() {
        int jornadas = torneo.getNumeroJornadas();
        List<Partido> partidos = new ArrayList<>(); // lista propia del hilo: el torneo no se toca aquí

        for (int jornada = 0; jornada < jornadas; jornada++) {
            partidos.addAll(torneo.generarJornada(jornada));

            int porcentaje = (jornada + 1) * 100 / jornadas;
            int hechas = jornada + 1;
            SwingUtilities.invokeLater(() -> ventana.mostrarProgreso(porcentaje, hechas, jornadas));

            try {
                Thread.sleep(PAUSA_JORNADA);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                SwingUtilities.invokeLater(ventana::calendarioCancelado);
                return;
            }
        }

        try {
            List<Partido> guardados = gestor.insertarPartidos(torneo, partidos);
            SwingUtilities.invokeLater(() -> ventana.calendarioGenerado(guardados));
        } catch (SQLException e) {
            SwingUtilities.invokeLater(() -> ventana.calendarioError(e));
        }
    }
}
