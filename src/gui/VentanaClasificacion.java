package gui;

import java.awt.Window;

import javax.swing.JDialog;
import javax.swing.JScrollPane;
import javax.swing.JTable;

import domain.Torneo;

// Ventana Clasificación: tabla con Puesto, Nombre y Puntos de los equipos de un torneo
public class VentanaClasificacion extends JDialog {

    private static final long serialVersionUID = 1L;

    public VentanaClasificacion(Window padre, Torneo torneo) {
        super(padre, "Clasificación " + torneo.getDeporte());

        // El modelo lee los objetos Equipo del torneo (ya ordenados por puntos)
        JTable tabla = new JTable(new ModeloTablaClasificacion(torneo.getClasificacion()));
        tabla.setRowHeight(34);
        tabla.setAutoCreateRowSorter(true); // Clic en la cabecera para ordenar
        tabla.getTableHeader().setReorderingAllowed(false); // No se mueven las columnas
        tabla.getColumnModel().getColumn(0).setMaxWidth(80);
        tabla.getColumnModel().getColumn(2).setMaxWidth(90);

        // Mismo renderer para texto y números (getColumnClass devuelve Integer en Puesto y Puntos)
        RenderClasificacion render = new RenderClasificacion();
        tabla.setDefaultRenderer(Object.class, render);
        tabla.setDefaultRenderer(String.class, render);
        tabla.setDefaultRenderer(Integer.class, render);

        add(new JScrollPane(tabla));
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(440, 300);
        setLocationRelativeTo(padre);
    }
}
