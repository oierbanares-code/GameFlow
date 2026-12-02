package gui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;

import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;

// Renderer de la clasificación: colorea el podio y pone en negrita al líder
public class RenderClasificacion extends DefaultTableCellRenderer {

    private static final long serialVersionUID = 1L;

    // Oro, plata y bronce
    private static final Color[] PODIO = { new Color(255, 236, 153), new Color(225, 225, 225),
            new Color(240, 205, 170) };

    @Override
    public Component getTableCellRendererComponent(JTable table, Object valor, boolean isSelected, boolean hasFocus,
            int fila, int columna) {
        super.getTableCellRendererComponent(table, valor, isSelected, hasFocus, fila, columna);

        // fila y columna son de la vista: se traducen al modelo por si se ha ordenado la tabla
        int filaModelo = table.convertRowIndexToModel(fila);
        int columnaModelo = table.convertColumnIndexToModel(columna);

        setHorizontalAlignment(columnaModelo == 1 ? LEFT : CENTER); // el nombre a la izquierda
        setFont(getFont().deriveFont(filaModelo == 0 ? Font.BOLD : Font.PLAIN));
        if (!isSelected) {
            setBackground(filaModelo < PODIO.length ? PODIO[filaModelo] : Color.WHITE);
        }
        return this;
    }
}
