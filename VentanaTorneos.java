package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.TableCellRenderer;

import db.GestorBD;
import domain.Torneo;

// Ventana torneos, desde aquí se accede a Ventana Clasificación y Ventana Partidos.
// Con clic derecho sobre un torneo se puede borrar.
public class VentanaTorneos extends JDialog {

    private static final long serialVersionUID = 1L;

    public VentanaTorneos(Window padre, GestorBD gestor, List<Torneo> torneos) {
        super(padre, "Torneos");
        setModal(true);

        // Modelo propio: las filas salen de la lista de torneos de la BD
        ModeloTablaTorneos modelo = new ModeloTablaTorneos(torneos);
        JTable tabla = new JTable(modelo);
        tabla.setTableHeader(null);
        tabla.setRowHeight(64);
        tabla.setFont(tabla.getFont().deriveFont(Font.BOLD, 16f));
        tabla.setRowSelectionAllowed(false); // no se seleccionan
        tabla.setFocusable(false);

        // Renderer 1 (ID y deporte): texto centrado y las fechas del torneo al pasar el ratón
        TableCellRenderer centrado = (t, valor, seleccionada, foco, fila, columna) -> {
            JLabel etiqueta = new JLabel(String.valueOf(valor), SwingConstants.CENTER);
            etiqueta.setFont(t.getFont());
            etiqueta.setToolTipText(modelo.torneoEn(t.convertRowIndexToModel(fila)).getFechasTexto());
            return etiqueta;
        };
        tabla.getColumnModel().getColumn(0).setCellRenderer(centrado);
        tabla.getColumnModel().getColumn(1).setCellRenderer(centrado);

        // Renderer 2 (botones partidos y clasificación)
        TableCellRenderer boton = (t, valor, seleccionada, foco, fila, columna) -> {
            JPanel panel = new JPanel(new BorderLayout());
            panel.setBackground(Color.WHITE);
            panel.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
            panel.add(new JButton(String.valueOf(valor)));
            return panel;
        };
        tabla.getColumnModel().getColumn(2).setCellRenderer(boton);
        tabla.getColumnModel().getColumn(3).setCellRenderer(boton);

        // MouseListener: clic izquierdo en un botón abre su ventana, clic derecho borra el torneo
        tabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int fila = tabla.rowAtPoint(e.getPoint());
                int columna = tabla.columnAtPoint(e.getPoint());
                if (fila < 0) {
                    return;
                }
                int filaModelo = tabla.convertRowIndexToModel(fila);
                Torneo torneo = modelo.torneoEn(filaModelo);
                if (SwingUtilities.isRightMouseButton(e)) {
                    borrarTorneo(gestor, modelo, filaModelo);
                } else if (columna == 2) {
                    new VentanaClasificacion(VentanaTorneos.this, torneo).setVisible(true);
                } else if (columna == 3) {
                    new VentanaPartidos(VentanaTorneos.this, gestor, torneo).setVisible(true);
                }
            }
        });

        JLabel ayuda = new JLabel("Clic derecho sobre un torneo para borrarlo", SwingConstants.CENTER);
        ayuda.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

        add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(ayuda, BorderLayout.SOUTH);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(640, 420);
        setLocationRelativeTo(padre);
    }

    // Pide confirmación y borra el torneo de la BD y de la tabla
    private void borrarTorneo(GestorBD gestor, ModeloTablaTorneos modelo, int filaModelo) {
        Torneo torneo = modelo.torneoEn(filaModelo);
        int respuesta = JOptionPane.showConfirmDialog(this,
                "¿Seguro que quieres borrar el torneo de " + torneo.getDeporte() + "?\n"
                        + "También se borrarán sus equipos y partidos.",
                "Borrar torneo", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (respuesta != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            if (gestor.borrarTorneo(torneo.getId())) { // 1. BD
                modelo.eliminar(filaModelo); // 2. tabla
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "No se ha podido borrar el torneo:\n" + ex.getMessage(),
                    "Error de base de datos", JOptionPane.ERROR_MESSAGE);
        }
    }
}
