package gui;

import java.util.List;

import javax.swing.table.AbstractTableModel;

import domain.Torneo;

public class ModeloTablaTorneos extends AbstractTableModel {

    private static final long serialVersionUID = 1L;

    private static final String[] COLUMNAS = { "ID", "Deporte", "Clasificación", "Partidos" };

    private final List<Torneo> torneos;

    public ModeloTablaTorneos(List<Torneo> torneos) {
        this.torneos = torneos;
    }

    @Override
    public int getRowCount() {
        return torneos.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNAS.length;
    }

    @Override
    public String getColumnName(int columna) {
        return COLUMNAS[columna];
    }

    @Override
    public Object getValueAt(int fila, int columna) {
        Torneo torneo = torneos.get(fila);
        switch (columna) {
        case 0:
            return String.format("%03d", torneo.getId());
        case 1:
            return torneo.getDeporte();
        case 2:
            return "Clasificación";
        case 3:
            return "Partidos";
        default:
            return null;
        }
    }

    @Override
    public boolean isCellEditable(int fila, int columna) {
        return false;
    }

    public Torneo torneoEn(int fila) {
        return torneos.get(fila);
    }

    public void eliminar(int fila) {
        torneos.remove(fila);
        fireTableRowsDeleted(fila, fila);
    }
}
