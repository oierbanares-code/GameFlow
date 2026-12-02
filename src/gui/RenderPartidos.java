package gui;

import java.awt.Color;
import java.awt.Component;

import javax.swing.BorderFactory;
import javax.swing.JTable;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableCellRenderer;

import domain.Partido;
import domain.Torneo;

//IAG (herramienta: Claude)
//SIN-CAMBIOS
public class RenderPartidos extends DefaultTableCellRenderer {

    private static final long serialVersionUID = 1L;

    private static final Color COLOR_JUGADO = new Color(220, 240, 220);

    @Override
    public Component getTableCellRendererComponent(JTable table, Object valor, boolean isSelected, boolean hasFocus,
            int fila, int columna) {
        super.getTableCellRendererComponent(table, valor, isSelected, hasFocus, fila, columna);
        Partido partido = (Partido) valor;

        String equipos = partido.isJugado()
                ? partido.getLocal() + "&nbsp;&nbsp;<b>" + partido.getResultado() + "</b>&nbsp;&nbsp;"
                        + partido.getVisitante()
                : partido.toString();
        setText("<html><center>" + partido.getFecha().format(Torneo.FORMATO_FECHA) + "<br>" + partido.getUbicacion()
                + "<br>" + equipos + "</center></html>");
        setHorizontalAlignment(CENTER);
        setToolTipText(partido.isJugado() ? "Partido jugado" : "Doble clic o Enter para meter el resultado");

        if (!isSelected) {
            setBackground(partido.isJugado() ? COLOR_JUGADO : Color.WHITE);
        }
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(6, 12, 6, 12, UIManager.getColor("Panel.background")),
                BorderFactory.createLineBorder(Color.GRAY)));
        return this;
    }
}
