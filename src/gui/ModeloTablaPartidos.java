package gui;

import java.util.List;

import javax.swing.table.AbstractTableModel;

import domain.Partido;

public class ModeloTablaPartidos extends AbstractTableModel {

    private static final long serialVersionUID = 1L;

    private final List<Partido> partidos;

    public ModeloTablaPartidos(List<Partido> partidos) {
        this.partidos = partidos;
    }

    @Override
    public int getRowCount() {
        return partidos.size();
    }

    @Override
    public int getColumnCount() {
        return 1;
    }

    @Override
    public String getColumnName(int columna) {
        return "Partido";
    }

    @Override
    public Object getValueAt(int fila, int columna) {
        return partidos.get(fila);
    }

    @Override
    public Class<?> getColumnClass(int columna) {
        return Partido.class;
    }

    @Override
    public boolean isCellEditable(int fila, int columna) {
        return false;
    }

    public Partido partidoEn(int fila) {
        return partidos.get(fila);
    }

    public void actualizar(int fila) {
        fireTableRowsUpdated(fila, fila);
    }
}
