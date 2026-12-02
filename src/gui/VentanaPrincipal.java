package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

import db.GestorBD;
import domain.Partido;
import domain.Torneo;
import domain.Usuario;

//Ventana principal, desde aquí se accede a Ventana perfil, Ventana Crear Torneo y Ventana Torneos.
//Todos los datos (torneos, clasificación y calendario) se leen de la BD.
public class VentanaPrincipal extends JFrame {

    private static final long serialVersionUID = 1L;

    private static final String PISTA = "Buscar torneos";
    private static final String[] MESES = { "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio", "Julio",
            "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre" };
    private static final String[] DIAS = { "L", "M", "X", "J", "V", "S", "D" };
    private static final Color COLOR_PARTIDO = new Color(255, 224, 178);

    //Calendario (Límite --> octubre 2026 - febrero 2027)
    private static final YearMonth MES_MIN = YearMonth.of(2026, 10);
    private static final YearMonth MES_MAX = YearMonth.of(2027, 2);

    private final GestorBD gestor;
    private Usuario usuario;
    private List<Torneo> torneos = new ArrayList<>();
    // Días con partido y el texto que sale al pasar el ratón (color calendario)
    private final Map<LocalDate, String> diasPartido = new HashMap<>();

    private final JLabel lblSaludo = new JLabel();
    private final JTextField buscador = new JTextField(PISTA, 28);
    private final JPanel panelTorneos = new JPanel(new GridLayout(0, 1));
    private final JTable tablaClasificacion = new JTable();
    private final JScrollPane scrollClasificacion = new JScrollPane(tablaClasificacion);
    private final JPanel rejilla = new JPanel(new GridLayout(0, 7, 2, 2));
    private final JLabel lblMes = new JLabel("", SwingConstants.CENTER);
    private final JButton btnAnterior = new JButton("←");
    private final JButton btnSiguiente = new JButton("→");
    private YearMonth mes = mesInicial();

    public VentanaPrincipal(GestorBD gestor, Usuario usuario) {
        this.gestor = gestor;
        this.usuario = usuario;
        setTitle("GameFlow - Gestión de Torneos Deportivos");
        setSize(1000, 640);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        // Separar JFrame en 4 partes
        add(crearCabecera(), BorderLayout.NORTH);
        add(crearMenuLateral(), BorderLayout.WEST);
        add(crearPanelCentral(), BorderLayout.CENTER);
        add(crearPanelDerecho(), BorderLayout.EAST);
        cargarDatos();
    }

    // Título, saludo, perfil y buscador
    private JPanel crearCabecera() {
        JLabel titulo = new JLabel("GameFlow - Gestión de Torneos Deportivos");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 20f));
        titulo.setForeground(Color.WHITE);

        lblSaludo.setText("Hola, " + usuario.getNombre());
        lblSaludo.setForeground(Color.WHITE);
        JButton btnPerfil = new JButton("Perfil");
        btnPerfil.setPreferredSize(new Dimension(110, 36));
        btnPerfil.addActionListener(e -> abrirPerfil());
        JPanel derecha = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        derecha.setOpaque(false);
        derecha.add(lblSaludo);
        derecha.add(btnPerfil);

        JPanel barra = new JPanel(new BorderLayout());
        barra.setBackground(new Color(31, 78, 121));
        barra.setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 8));
        barra.add(titulo, BorderLayout.CENTER);
        barra.add(derecha, BorderLayout.EAST);

        // Al entrar en el buscador se borra la pista "Buscar torneos"
        buscador.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                if (buscador.getText().equals(PISTA)) {
                    buscador.setText("");
                }
            }
        });
        //Función buscador (KeyListener): filtra a cada tecla
        buscador.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                mostrarTorneos();
            }
        });
        JPanel panelBuscador = new JPanel();
        panelBuscador.add(buscador);

        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.add(barra, BorderLayout.NORTH);
        cabecera.add(panelBuscador, BorderLayout.CENTER);
        return cabecera;
    }

    //Menú de la izquierda (Inicio y Torneos)
    private JPanel crearMenuLateral() {
        JButton btnInicio = crearBotonMenu("› Inicio");
        btnInicio.addActionListener(e -> {
            buscador.setText(PISTA);
            mostrarTorneos();
        });
        JButton btnTorneos = crearBotonMenu("› Torneos");
        btnTorneos.addActionListener(e -> abrirTorneos());

        JPanel botones = new JPanel(new GridLayout(2, 1, 0, 10));
        botones.add(btnInicio);
        botones.add(btnTorneos);

        JPanel menu = new JPanel(new BorderLayout());
        menu.setBorder(BorderFactory.createEmptyBorder(30, 10, 0, 10));
        menu.setPreferredSize(new Dimension(150, 0));
        menu.add(botones, BorderLayout.NORTH);
        return menu;
    }

    // Botones
    private JButton crearBotonMenu(String texto) {
        JButton boton = new JButton(texto);
        boton.setBorderPainted(false);
        boton.setContentAreaFilled(false);
        boton.setHorizontalAlignment(SwingConstants.LEFT);
        boton.setFont(boton.getFont().deriveFont(16f));
        return boton;
    }

    // Zona central (torneos destacados, clasificación)
    private JPanel crearPanelCentral() {
        // El envoltorio evita que las filas se estiren; el scroll aparece si hay muchos torneos
        JPanel envoltorio = new JPanel(new BorderLayout());
        envoltorio.add(panelTorneos, BorderLayout.NORTH);
        JScrollPane scrollTorneos = new JScrollPane(envoltorio);
        scrollTorneos.setBorder(null);
        JPanel destacados = new JPanel(new BorderLayout());
        destacados.setBorder(BorderFactory.createTitledBorder("Torneos destacados"));
        destacados.add(scrollTorneos);

        //Clasificación del primer torneo que se ve (usa el modelo y el renderer propios)
        tablaClasificacion.setRowHeight(26);
        tablaClasificacion.getTableHeader().setReorderingAllowed(false);
        RenderClasificacion render = new RenderClasificacion();
        tablaClasificacion.setDefaultRenderer(String.class, render);
        tablaClasificacion.setDefaultRenderer(Integer.class, render);

        JPanel centro = new JPanel(new GridLayout(2, 1, 0, 12));
        centro.setBorder(BorderFactory.createEmptyBorder(5, 10, 10, 10));
        centro.add(destacados);
        centro.add(scrollClasificacion);
        return centro;
    }

    // Columna derecha(Crear torneo y calendario)
    private JPanel crearPanelDerecho() {
        JButton btnCrear = new JButton("+ Crear Torneo");
        btnCrear.setPreferredSize(new Dimension(0, 48));
        btnCrear.addActionListener(e -> {
            new VentanaCrearTorneo(this, gestor, torneos).setVisible(true);
            cargarDatos(); // la ventana es modal: se llega aquí cuando se cierra
        });

        //Flechas calendario
        btnAnterior.addActionListener(e -> {
            mes = mes.minusMonths(1);
            mostrarMes();
        });
        btnSiguiente.addActionListener(e -> {
            mes = mes.plusMonths(1);
            mostrarMes();
        });
        JPanel flechas = new JPanel(new GridLayout(1, 2, 6, 0));
        flechas.add(btnAnterior);
        flechas.add(btnSiguiente);

        JPanel calendario = new JPanel(new BorderLayout(0, 8));
        calendario.setBorder(BorderFactory.createTitledBorder("Calendario"));
        calendario.add(lblMes, BorderLayout.NORTH);
        calendario.add(rejilla, BorderLayout.CENTER);
        calendario.add(flechas, BorderLayout.SOUTH);

        JPanel derecho = new JPanel(new BorderLayout(0, 10));
        derecho.setBorder(BorderFactory.createEmptyBorder(5, 5, 10, 15));
        derecho.setPreferredSize(new Dimension(240, 0));
        derecho.add(btnCrear, BorderLayout.NORTH);
        derecho.add(calendario, BorderLayout.CENTER);
        return derecho;
    }

    // Lee los torneos de la BD y refresca destacados, clasificación y calendario
    private void cargarDatos() {
        try {
            torneos = gestor.cargarTorneos();
        } catch (SQLException e) {
            torneos = new ArrayList<>();
            JOptionPane.showMessageDialog(this, "No se han podido cargar los torneos:\n" + e.getMessage(),
                    "Error de base de datos", JOptionPane.ERROR_MESSAGE);
        }
        // Un día puede tener varios partidos: se juntan en el mismo texto
        diasPartido.clear();
        for (Torneo torneo : torneos) {
            for (Partido partido : torneo.getPartidos()) {
                diasPartido.merge(partido.getFecha(), partido + " (" + torneo + ")", (a, b) -> a + "<br>" + b);
            }
        }
        mostrarTorneos();
        mostrarMes();
    }

    // Torneos destacados que coinciden con el buscador
    private void mostrarTorneos() {
        String filtro = buscador.getText().equals(PISTA) ? "" : buscador.getText().trim().toLowerCase();
        List<Torneo> visibles = new ArrayList<>();
        for (Torneo torneo : torneos) {
            if (torneo.getDeporte().toLowerCase().contains(filtro)) {
                visibles.add(torneo);
            }
        }

        panelTorneos.removeAll();
        for (Torneo torneo : visibles) {
            JButton btnVer = new JButton("Ver");
            btnVer.addActionListener(e -> abrirTorneos());

            JLabel nombre = new JLabel(torneo.getDeporte() + "   (" + torneo.getFechasTexto() + ")");
            JPanel fila = new JPanel(new BorderLayout());
            fila.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Color.GRAY),
                    BorderFactory.createEmptyBorder(8, 12, 8, 12)));
            fila.add(nombre, BorderLayout.CENTER);
            fila.add(btnVer, BorderLayout.EAST);
            panelTorneos.add(fila);
        }
        if (visibles.isEmpty()) {
            JLabel vacio = new JLabel("No hay torneos que coincidan con la búsqueda.");
            vacio.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
            panelTorneos.add(vacio);
        }
        panelTorneos.revalidate();
        panelTorneos.repaint();
        mostrarClasificacion(visibles.isEmpty() ? null : visibles.get(0));
    }

    // Tabla resumen con la clasificación de un torneo (vacía si no hay ninguno)
    private void mostrarClasificacion(Torneo torneo) {
        if (torneo == null) {
            tablaClasificacion.setModel(new ModeloTablaClasificacion(new ArrayList<>()));
            scrollClasificacion.setBorder(BorderFactory.createTitledBorder("Clasificación"));
        } else {
            tablaClasificacion.setModel(new ModeloTablaClasificacion(torneo.getClasificacion()));
            scrollClasificacion.setBorder(BorderFactory.createTitledBorder("Clasificación " + torneo.getDeporte()));
        }
        // Al cambiar de modelo se crean columnas nuevas: se vuelven a ajustar los anchos
        tablaClasificacion.getColumnModel().getColumn(0).setMaxWidth(70);
        tablaClasificacion.getColumnModel().getColumn(2).setMaxWidth(90);
    }

    // Flechas calendario
    private void mostrarMes() {
        rejilla.removeAll();
        for (String dia : DIAS) {
            rejilla.add(new JLabel(dia, SwingConstants.CENTER));
        }
        //Huecos vacíos hasta el día de la semana en que empieza el mes
        for (int i = 1; i < mes.atDay(1).getDayOfWeek().getValue(); i++) {
            rejilla.add(new JLabel());
        }
        for (int dia = 1; dia <= mes.lengthOfMonth(); dia++) {
            JLabel celda = new JLabel(String.valueOf(dia), SwingConstants.CENTER);
            celda.setOpaque(true);
            celda.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY));
            String partidos = diasPartido.get(mes.atDay(dia));
            if (partidos == null) {
                celda.setBackground(Color.WHITE);
            } else {
                celda.setBackground(COLOR_PARTIDO);
                celda.setToolTipText("<html>" + partidos + "</html>"); // qué partidos hay ese día
            }
            rejilla.add(celda);
        }
        lblMes.setText(MESES[mes.getMonthValue() - 1] + " " + mes.getYear());

        //Desactivar flechas calendario
        btnAnterior.setEnabled(mes.isAfter(MES_MIN));
        btnSiguiente.setEnabled(mes.isBefore(MES_MAX));
        rejilla.revalidate();
        rejilla.repaint();
    }

    // El calendario empieza en el mes actual (si está dentro de los límites)
    private static YearMonth mesInicial() {
        YearMonth hoy = YearMonth.now();
        if (hoy.isBefore(MES_MIN)) {
            return MES_MIN;
        }
        if (hoy.isAfter(MES_MAX)) {
            return MES_MAX;
        }
        return hoy;
    }

    // Abre la lista de torneos y, al cerrarla, vuelve a leer la BD (puede haberse borrado alguno)
    private void abrirTorneos() {
        new VentanaTorneos(this, gestor, torneos).setVisible(true);
        cargarDatos();
    }

    // Abre el perfil y actualiza el saludo por si ha cambiado el nombre
    private void abrirPerfil() {
        VentanaPerfil perfil = new VentanaPerfil(this, gestor, usuario);
        perfil.setVisible(true);
        usuario = perfil.getUsuario();
        lblSaludo.setText("Hola, " + usuario.getNombre());
    }
}
