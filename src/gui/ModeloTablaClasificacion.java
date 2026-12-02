package gui;

import java.util.List;

import javax.swing.table.AbstractTableModel;

import domain.Equipo;

public class ModeloTablaClasificacion extends AbstractTableModel {

    private static final long serialVersionUID = 1L;

    private static final String[] COLUMNAS = { "Puesto", "Nombre", "Puntos" };

    private final List<Equipo> equipos;

    public ModeloTablaClasificacion(List<Equipo> equipos) {
        this.equipos = equipos;
    }

    @Override
    public int getRowCount() {
        return equipos.size();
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
        Equipo equipo = equipos.get(fila);
        switch (columna) {
        case 0:
            return fila + 1;
        case 1:
            return equipo.getNombre();
        case 2:
            return equipo.getPuntos();
        default:
            return null;
        }
    }

    @Override
    public Class<?> getColumnClass(int columna) {
        return columna == 1 ? String.class : Integer.class;
    }

    @Override
    public boolean isCellEditable(int fila, int columna) {
        return false;
    }

    public Equipo equipoEn(int fila) {
        return equipos.get(fila);
    }
}
