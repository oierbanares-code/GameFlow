package gui;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.SQLException;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;

import db.GestorBD;
import domain.Partido;
import domain.Torneo;

//IAG (herramienta: Claude)
//SIN-CAMBIOS
// Ventana Partidos: una tarjeta por partido con fecha, lugar y equipos.
// Doble clic (o Enter) en un partido pendiente para guardar su resultado.
// Si el torneo no tiene partidos, se puede generar el calendario en un hilo aparte (TareaCalendario).
public class VentanaPartidos extends JDialog {

    private static final long serialVersionUID = 1L;

    private final GestorBD gestor;
    private final Torneo torneo;

    // Componentes del panel "Generar calendario"
    private final JLabel lblEstado = new JLabel("Este torneo todavía no tiene partidos.", SwingConstants.CENTER);
    private final JProgressBar barra = new JProgressBar(0, 100);
    private final JButton btnGenerar = new JButton("Generar calendario");
    private final JButton btnCancelar = new JButton("Cancelar");
    private Thread hilo; // hilo que genera el calendario (null mientras no se lance)

    public VentanaPartidos(Window padre, GestorBD gestor, Torneo torneo) {
        super(padre, "Partidos " + torneo.getDeporte());
        setModal(true); // mientras está abierta no se puede borrar el torneo desde la ventana Torneos
        this.gestor = gestor;
        this.torneo = torneo;

        if (torneo.getPartidos().isEmpty()) {
            mostrarPanelCalendario();
        } else {
            mostrarTabla();
        }

        // Si se cierra la ventana a mitad de generar, se pide al hilo que pare
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                if (hilo != null && hilo.isAlive()) {
                    hilo.interrupt();
                }
            }
        });
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(460, 500);
        setLocationRelativeTo(padre);
    }

    // ---------- Tabla de partidos ----------

    // Una tarjeta por partido (modelo propio + renderer) con sus eventos de ratón y teclado
    private void mostrarTabla() {
        ModeloTablaPartidos modelo = new ModeloTablaPartidos(torneo.getPartidos());
        JTable tabla = new JTable(modelo);
        tabla.setTableHeader(null);
        tabla.setRowHeight(92);
        tabla.setShowGrid(false); // la separación la pone el borde de cada tarjeta
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setDefaultRenderer(Partido.class, new RenderPartidos());

        // Evento de ratón: doble clic sobre un partido
        tabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int fila = tabla.rowAtPoint(e.getPoint());
                if (e.getClickCount() == 2 && fila >= 0) {
                    registrarResultado(modelo, tabla.convertRowIndexToModel(fila));
                }
            }
        });
        // Evento de teclado: Enter sobre el partido seleccionado
        tabla.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                int fila = tabla.getSelectedRow();
                if (e.getKeyCode() == KeyEvent.VK_ENTER && fila >= 0) {
                    e.consume(); // si no, el Enter baja a la fila siguiente
                    registrarResultado(modelo, tabla.convertRowIndexToModel(fila));
                }
            }
        });

        JLabel ayuda = new JLabel("Doble clic o Enter en un partido pendiente para meter el resultado",
                SwingConstants.CENTER);
        ayuda.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

        getContentPane().removeAll(); // por si antes estaba el panel de generar el calendario
        add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(ayuda, BorderLayout.SOUTH);
        revalidate();
        repaint();
    }

    // Pide el resultado con un JOptionPane, lo valida y lo guarda en la BD
    private void registrarResultado(ModeloTablaPartidos modelo, int fila) {
        Partido partido = modelo.partidoEn(fila);
        if (partido.isJugado()) {
            JOptionPane.showMessageDialog(this, "Este partido ya se ha jugado: " + partido.getResultado(),
                    "Partido jugado", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String texto = JOptionPane.showInputDialog(this, "Resultado de " + partido + " (por ejemplo 2-1):",
                "Meter resultado", JOptionPane.QUESTION_MESSAGE);
        if (texto == null) {
            return; // ha pulsado Cancelar
        }
        try {
            String[] goles = texto.split("-");
            if (goles.length != 2) {
                throw new NumberFormatException();
            }
            // El dominio guarda el resultado y suma los puntos a los equipos
            partido.registrarResultado(Integer.parseInt(goles[0].trim()), Integer.parseInt(goles[1].trim()));
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Escribe el resultado como dos números separados por un guion, "
                    + "por ejemplo 2-1.", "Resultado no válido", JOptionPane.ERROR_MESSAGE);
            return;
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Resultado no válido", JOptionPane.ERROR_MESSAGE);
            return;
        }

        try {
            if (gestor.guardarResultado(partido)) {
                modelo.actualizar(fila);
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "No se ha podido guardar el resultado:\n" + ex.getMessage(),
                    "Error de base de datos", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ---------- Generar el calendario (hilo) ----------

    // Aviso, barra de progreso y botones para generar el calendario
    private void mostrarPanelCalendario() {
        barra.setStringPainted(true); // muestra el % dentro de la barra
        barra.setVisible(false); // solo se ve mientras trabaja el hilo
        btnCancelar.setEnabled(false);
        btnGenerar.addActionListener(e -> generarCalendario());
        btnCancelar.addActionListener(e -> hilo.interrupt()); // interrupt() pide al hilo que pare

        JPanel botones = new JPanel();
        botones.add(btnGenerar);
        botones.add(btnCancelar);

        JPanel panel = new JPanel(new GridLayout(3, 1, 0, 12));
        panel.add(lblEstado);
        panel.add(barra);
        panel.add(botones);

        JPanel envoltorio = new JPanel(new BorderLayout());
        envoltorio.setBorder(BorderFactory.createEmptyBorder(130, 30, 0, 30));
        envoltorio.add(panel, BorderLayout.NORTH);
        add(envoltorio);
    }

    // Comprueba que caben las jornadas y lanza el hilo; la ventana no se queda congelada
    private void generarCalendario() {
        if (!torneo.cabeCalendario()) {
            JOptionPane.showMessageDialog(this, "No caben las " + torneo.getNumeroJornadas()
                    + " jornadas (una por semana) entre las fechas del torneo:\n" + torneo.getFechasTexto(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        btnGenerar.setEnabled(false); // así no se lanza dos veces
        btnCancelar.setEnabled(true);
        barra.setValue(0);
        barra.setVisible(true);
        lblEstado.setText("Generando el calendario...");

        // 1. Se crea la tarea  2. Se crea el hilo con la tarea y un nombre  3. start()
        TareaCalendario tarea = new TareaCalendario(gestor, torneo, this);
        hilo = new Thread(tarea, "Hilo-Calendario");
        hilo.start();
    }

    // Lo llama el hilo (con invokeLater) después de cada jornada
    public void mostrarProgreso(int porcentaje, int hechas, int total) {
        barra.setValue(porcentaje);
        lblEstado.setText("Generando el calendario: jornada " + hechas + " de " + total);
    }

    // Lo llama el hilo al terminar: los partidos ya están guardados en la BD (con su id)
    public void calendarioGenerado(List<Partido> partidos) {
        if (!isDisplayable()) {
            return; // se cerró la ventana justo al terminar: no hay nada que enseñar
        }
        for (Partido partido : partidos) {
            torneo.addPartido(partido);
        }
        mostrarTabla();
        JOptionPane.showMessageDialog(this, "Calendario generado: " + partidos.size() + " partidos en "
                + torneo.getNumeroJornadas() + " jornadas.", "Calendario", JOptionPane.INFORMATION_MESSAGE);
    }

    // Lo llama el hilo si se ha pulsado Cancelar: no se ha guardado nada
    public void calendarioCancelado() {
        reiniciarPanel("Generación cancelada: no se ha guardado ningún partido.");
    }

    // Lo llama el hilo si ha fallado la BD
    public void calendarioError(SQLException e) {
        reiniciarPanel("Este torneo todavía no tiene partidos.");
        if (isDisplayable()) {
            JOptionPane.showMessageDialog(this, "No se ha podido guardar el calendario:\n" + e.getMessage(),
                    "Error de base de datos", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Deja el panel como al principio para poder volver a intentarlo
    private void reiniciarPanel(String mensaje) {
        barra.setVisible(false);
        btnGenerar.setEnabled(true);
        btnCancelar.setEnabled(false);
        lblEstado.setText(mensaje);
    }
}
