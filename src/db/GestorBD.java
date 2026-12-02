package db;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import domain.Equipo;
import domain.Partido;
import domain.Torneo;
import domain.Usuario;

public class GestorBD {

    private final Path rutaBD;
    private final String url;
    public GestorBD(String rutaBD) {
        this.rutaBD = Path.of(rutaBD);
        this.url = "jdbc:sqlite:" + rutaBD;
    }


    // Crear la base de datos
    
    public void crearBD(String carpetaDatos) throws SQLException {
        try {
            // SQLite crea el fichero .db, pero no la carpeta: la creamos nosotros
            Path carpeta = rutaBD.toAbsolutePath().getParent();
            Files.createDirectories(carpeta);
        } catch (IOException e) {
            throw new SQLException("No se pudo crear la carpeta de la base de datos", e);
        }
        
      //IAG (herramienta: Claude)
      //CON-CAMBIOS (se realiza una primera tabla a mano, y para evitar falta de información necesaria, se usa la IA)

        String[] sqlTablas = {
            "CREATE TABLE IF NOT EXISTS usuario ("
                + " nombre_usuario TEXT    PRIMARY KEY,"
                + " contrasena     TEXT    NOT NULL,"
                + " nombre         TEXT    NOT NULL,"
                + " edad           INTEGER NOT NULL,"
                + " dni            TEXT    NOT NULL)",
            "CREATE TABLE IF NOT EXISTS torneo ("
                + " id           INTEGER PRIMARY KEY AUTOINCREMENT,"
                + " deporte      TEXT    NOT NULL,"
                + " fecha_inicio TEXT    NOT NULL,"
                + " fecha_fin    TEXT    NOT NULL)",
            "CREATE TABLE IF NOT EXISTS ubicacion ("
                + " id_torneo INTEGER NOT NULL REFERENCES torneo(id),"
                + " nombre    TEXT    NOT NULL)",
            "CREATE TABLE IF NOT EXISTS equipo ("
                + " id        INTEGER PRIMARY KEY AUTOINCREMENT,"
                + " id_torneo INTEGER NOT NULL REFERENCES torneo(id),"
                + " nombre    TEXT    NOT NULL,"
                + " puntos    INTEGER NOT NULL DEFAULT 0)",
            "CREATE TABLE IF NOT EXISTS partido ("
                + " id              INTEGER PRIMARY KEY AUTOINCREMENT,"
                + " id_torneo       INTEGER NOT NULL REFERENCES torneo(id),"
                + " id_local        INTEGER NOT NULL REFERENCES equipo(id),"
                + " id_visitante    INTEGER NOT NULL REFERENCES equipo(id),"
                + " fecha           TEXT    NOT NULL,"
                + " ubicacion       TEXT    NOT NULL,"
                + " goles_local     INTEGER,"          // NULL si aun no se ha jugado
                + " goles_visitante INTEGER)"
        };

        try (Connection conn = conectar();
             Statement stmt = conn.createStatement()) {

            for (String sqlTabla : sqlTablas) {
                stmt.executeUpdate(sqlTabla);
            }
            
            //IAG (herramienta: Claude)
            //SIN-CAMBIOS 
            // Solo la primera vez: si no hay usuarios, se rellena con los CSV
            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM usuario")) {
                if (rs.next() && rs.getInt(1) == 0) {
                    insertarDatosIniciales(conn, Path.of(carpetaDatos));
                }
            }
        }
    }


    // Usuarios

    // Devuelve el usuario con ese nombre de usuario o null si no existe
    public Usuario buscarUsuario(String nombreUsuario) throws SQLException {
        String sql = "SELECT nombre_usuario, contrasena, nombre, edad, dni FROM usuario "
                   + "WHERE nombre_usuario = ?";

        try (Connection conn = conectar();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, nombreUsuario);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return crearUsuario(rs);
                }
            }
        }
        return null;
    }

    // Inserta un usuario nuevo (registro)
    public void insertarUsuario(Usuario usuario) throws SQLException {
        String sql = "INSERT INTO usuario (nombre_usuario, contrasena, nombre, edad, dni) "
                   + "VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = conectar();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, usuario.getNombreUsuario());
            pstmt.setString(2, usuario.getContrasena());
            pstmt.setString(3, usuario.getNombre());
            pstmt.setInt(4, usuario.getEdad());
            pstmt.setString(5, usuario.getDni());
            pstmt.executeUpdate();
        }
    }
    
    //IAG (herramienta: Claude)
    //SIN-CAMBIOS 
    // Modifica los datos del perfil. Devuelve true si el usuario existía
    public boolean actualizarUsuario(Usuario usuario) throws SQLException {
        String sql = "UPDATE usuario SET contrasena = ?, nombre = ?, edad = ?, dni = ? "
                   + "WHERE nombre_usuario = ?";

        try (Connection conn = conectar();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, usuario.getContrasena());
            pstmt.setString(2, usuario.getNombre());
            pstmt.setInt(3, usuario.getEdad());
            pstmt.setString(4, usuario.getDni());
            pstmt.setString(5, usuario.getNombreUsuario());
            return pstmt.executeUpdate() == 1;
        }
    }


    // Torneos y partidos

    //Devuelve todos los torneos, con sus ubicaciones, equipos y partidos
    public List<Torneo> cargarTorneos() throws SQLException {
        String sql = "SELECT id, deporte, fecha_inicio, fecha_fin FROM torneo ORDER BY id";
        List<Torneo> torneos = new ArrayList<>();

        try (Connection conn = conectar();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                torneos.add(crearTorneo(conn, rs));
            }
        }
        return torneos;
    }
    
    
  //IAG (herramienta: Claude)
  //SIN-CAMBIOS
    /**
     * Inserta un torneo nuevo con sus ubicaciones y equipos.
     * Va en una transacción: si algo falla a mitad, no se guarda nada.
     */
    public void insertarTorneo(Torneo torneo) throws SQLException {
        try (Connection conn = conectar()) {
            conn.setAutoCommit(false);                // empieza la transacción
            try {
                insertarFilasTorneo(conn, torneo);
                conn.commit();                        // todo ha ido bien: se guarda
            } catch (SQLException e) {
                conn.rollback();                      // algo ha fallado: se deshace todo
                throw e;
            }
        }
    }

    //Inserta los partidos de un torneo que ya está en la BD y devuelve los partidos guardados, ya con el id que les ha dado la BD
     
    public List<Partido> insertarPartidos(Torneo torneo, List<Partido> partidos) throws SQLException {
        List<Partido> guardados = new ArrayList<>();
        try (Connection conn = conectar()) {
            conn.setAutoCommit(false);
            try {
                for (Partido partido : partidos) {
                    int id = insertarFilaPartido(conn, torneo.getId(), partido.getLocal().getId(),
                            partido.getVisitante().getId(), partido);
                    guardados.add(new Partido(id, partido.getFecha(), partido.getUbicacion(), partido.getLocal(),
                            partido.getVisitante(), partido.getGolesLocal(), partido.getGolesVisitante()));
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
        return guardados;
    }

    //Guarda el resultado de un partido y los puntos de sus dos equipos. Devuelve true si el partido existía
    public boolean guardarResultado(Partido partido) throws SQLException {
        String sqlPartido = "UPDATE partido SET goles_local = ?, goles_visitante = ? WHERE id = ?";
        String sqlEquipo = "UPDATE equipo SET puntos = ? WHERE id = ?";

        try (Connection conn = conectar();
             PreparedStatement pstmtPartido = conn.prepareStatement(sqlPartido);
             PreparedStatement pstmtEquipo = conn.prepareStatement(sqlEquipo)) {

            pstmtPartido.setInt(1, partido.getGolesLocal());
            pstmtPartido.setInt(2, partido.getGolesVisitante());
            pstmtPartido.setInt(3, partido.getId());
            if (pstmtPartido.executeUpdate() != 1) {
                return false;
            }
            for (Equipo equipo : new Equipo[] { partido.getLocal(), partido.getVisitante() }) {
                pstmtEquipo.setInt(1, equipo.getPuntos());
                pstmtEquipo.setInt(2, equipo.getId());
                pstmtEquipo.executeUpdate();          // el mismo PreparedStatement se reutiliza
            }
            return true;
        }
    }

    // Borra un torneo con sus partidos, equipos y ubicaciones. Devuelve true si el torneo existía
    public boolean borrarTorneo(int id) throws SQLException {
        // Primero se borra lo que depende del torneo y al final el propio torneo, para evitar problemos en un futuro
        String[] sqlHijos = {
            "DELETE FROM partido WHERE id_torneo = ?",
            "DELETE FROM equipo WHERE id_torneo = ?",
            "DELETE FROM ubicacion WHERE id_torneo = ?"
        };

        try (Connection conn = conectar()) {
            for (String sql : sqlHijos) {
                try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    pstmt.setInt(1, id);
                    pstmt.executeUpdate();
                }
            }
            try (PreparedStatement pstmt = conn.prepareStatement("DELETE FROM torneo WHERE id = ?")) {
                pstmt.setInt(1, id);
                return pstmt.executeUpdate() == 1;
            }
        }
    }


    // Métodos privados de ayuda

    private Connection conectar() throws SQLException {
        return DriverManager.getConnection(url);
    }

    private Usuario crearUsuario(ResultSet rs) throws SQLException {
        return new Usuario(
                rs.getString("nombre_usuario"),
                rs.getString("contrasena"),
                rs.getString("nombre"),
                rs.getInt("edad"),
                rs.getString("dni"));
    }
    

    //convierte la fila actual en un Torneo
    private Torneo crearTorneo(Connection conn, ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        Torneo torneo = new Torneo(
                id,
                rs.getString("deporte"),
                LocalDate.parse(rs.getString("fecha_inicio")),   // en la BD están como aaaa-mm-dd
                LocalDate.parse(rs.getString("fecha_fin")),
                cargarUbicaciones(conn, id));
        cargarEquipos(conn, torneo);
        cargarPartidos(conn, torneo);
        return torneo;
    }
    
    //IAG (herramienta: Claude)
    //CON-CAMBIOS (añade excepciones a posibles errores)
    private List<String> cargarUbicaciones(Connection conn, int idTorneo) throws SQLException {
        String sql = "SELECT nombre FROM ubicacion WHERE id_torneo = ?";
        List<String> ubicaciones = new ArrayList<>();

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, idTorneo);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    ubicaciones.add(rs.getString("nombre"));
                }
            }
        }
        return ubicaciones;
    }

    private void cargarEquipos(Connection conn, Torneo torneo) throws SQLException {
        String sql = "SELECT id, nombre, puntos FROM equipo WHERE id_torneo = ? ORDER BY id";

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, torneo.getId());
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    torneo.addEquipo(new Equipo(rs.getInt("id"), rs.getString("nombre"), rs.getInt("puntos")));
                }
            }
        }
    }

    // Los partidos apuntan a los mismos objetos Equipo del torneo: así los puntos cuadran
    private void cargarPartidos(Connection conn, Torneo torneo) throws SQLException {
        Map<Integer, Equipo> equiposPorId = new HashMap<>();
        for (Equipo equipo : torneo.getEquipos()) {
            equiposPorId.put(equipo.getId(), equipo);
        }
        String sql = "SELECT id, id_local, id_visitante, fecha, ubicacion, goles_local, goles_visitante "
                   + "FROM partido WHERE id_torneo = ?";

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, torneo.getId());
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    torneo.addPartido(new Partido(
                            rs.getInt("id"),
                            LocalDate.parse(rs.getString("fecha")),
                            rs.getString("ubicacion"),
                            equiposPorId.get(rs.getInt("id_local")),
                            equiposPorId.get(rs.getInt("id_visitante")),
                            leerEntero(rs, "goles_local"),
                            leerEntero(rs, "goles_visitante")));
                }
            }
        }
    }
    

    //Inserta el torneo, sus ubicaciones, sus equipos y sus partidos 
    private void insertarFilasTorneo(Connection conn, Torneo torneo) throws SQLException {
        String sqlTorneo = "INSERT INTO torneo (deporte, fecha_inicio, fecha_fin) VALUES (?, ?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sqlTorneo)) {
            pstmt.setString(1, torneo.getDeporte());
            pstmt.setString(2, torneo.getFechaInicio().toString());   // se guarda como aaaa-mm-dd
            pstmt.setString(3, torneo.getFechaFin().toString());
            pstmt.executeUpdate();
        }
        int idTorneo = ultimoId(conn);                // id que la BD le ha dado al torneo

        String sqlUbicacion = "INSERT INTO ubicacion (id_torneo, nombre) VALUES (?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sqlUbicacion)) {
            for (String ubicacion : torneo.getUbicaciones()) {
                pstmt.setInt(1, idTorneo);
                pstmt.setString(2, ubicacion);
                pstmt.executeUpdate();                // el mismo PreparedStatement se reutiliza
            }
        }
        
        //IAG (herramienta: Claude)
        //SIN-CAMBIOS
        // Se apunta el id de cada equipo porque los partidos lo necesitan (el Map usa equals/hashCode de Equipo)
        Map<Equipo, Integer> idsEquipos = new HashMap<>();
        String sqlEquipo = "INSERT INTO equipo (id_torneo, nombre, puntos) VALUES (?, ?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sqlEquipo)) {
            for (Equipo equipo : torneo.getEquipos()) {
                pstmt.setInt(1, idTorneo);
                pstmt.setString(2, equipo.getNombre());
                pstmt.setInt(3, equipo.getPuntos());
                pstmt.executeUpdate();
                idsEquipos.put(equipo, ultimoId(conn));
            }
        }

        for (Partido partido : torneo.getPartidos()) {
            insertarFilaPartido(conn, idTorneo, idsEquipos.get(partido.getLocal()),
                    idsEquipos.get(partido.getVisitante()), partido);
        }
    }

    // Inserta un partido y devuelve el id que le ha dado la BD
    private int insertarFilaPartido(Connection conn, int idTorneo, int idLocal, int idVisitante, Partido partido)
            throws SQLException {
        String sql = "INSERT INTO partido (id_torneo, id_local, id_visitante, fecha, ubicacion, "
                   + "goles_local, goles_visitante) VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, idTorneo);
            pstmt.setInt(2, idLocal);
            pstmt.setInt(3, idVisitante);
            pstmt.setString(4, partido.getFecha().toString());
            pstmt.setString(5, partido.getUbicacion());
            ponerEntero(pstmt, 6, partido.getGolesLocal());
            ponerEntero(pstmt, 7, partido.getGolesVisitante());
            pstmt.executeUpdate();
        }
        return ultimoId(conn);
    }

    // Id que SQLite ha dado a la última fila insertada con esta conexión
    private int ultimoId(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT last_insert_rowid()")) {
            return rs.getInt(1);
        }
    }

    //Lee una columna entera que puede ser NULL
    private Integer leerEntero(ResultSet rs, String columna) throws SQLException {
        int valor = rs.getInt(columna);
        return rs.wasNull() ? null : valor;           // getInt devuelve 0 si era NULL: wasNull lo distingue
    }

    // Pone un parámetro entero que puede ser NULL
    private void ponerEntero(PreparedStatement pstmt, int indice, Integer valor) throws SQLException {
        if (valor == null) {
            pstmt.setNull(indice, Types.INTEGER);
        } else {
            pstmt.setInt(indice, valor);
        }
    }


    // Datos iniciales (ficheros CSV) 

    private void insertarDatosIniciales(Connection conn, Path carpeta) throws SQLException {
        //usuarios 
        Path rutaUsuarios = carpeta.resolve("usuarios.csv");
        String sqlUsuario = "INSERT INTO usuario (nombre_usuario, contrasena, nombre, edad, dni) "
                          + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sqlUsuario)) {
            for (String[] campos : leerCSV(rutaUsuarios)) {
                pstmt.setString(1, campos[0]);
                pstmt.setString(2, campos[1]);
                pstmt.setString(3, campos[2]);
                pstmt.setInt(4, Integer.parseInt(campos[3]));
                pstmt.setString(5, campos[4]);
                pstmt.executeUpdate();
            }
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            throw new SQLException("Datos incorrectos en " + rutaUsuarios + ": " + e.getMessage(), e);
        }

        // torneos
        Path rutaTorneos = carpeta.resolve("torneos.csv");
        Map<String, Torneo> torneos = new LinkedHashMap<>();  
        try {
            for (String[] campos : leerCSV(rutaTorneos)) {
                Torneo torneo = new Torneo(campos[0], leerFecha(campos[1]), leerFecha(campos[2]),
                        separarLista(campos[3]));
                for (String nombre : separarLista(campos[4])) {
                    torneo.addEquipo(new Equipo(nombre));
                }
                torneos.put(torneo.getDeporte(), torneo);
            }
        } catch (IllegalArgumentException | DateTimeParseException | IndexOutOfBoundsException e) {
            throw new SQLException("Datos incorrectos en " + rutaTorneos + ": " + e.getMessage(), e);
        }

        //Partidos
        Path rutaPartidos = carpeta.resolve("partidos.csv");
        try {
            for (String[] campos : leerCSV(rutaPartidos)) {
                Torneo torneo = torneos.get(campos[0]);
                if (torneo == null) {
                    throw new IllegalArgumentException("el torneo " + campos[0] + " no está en torneos.csv");
                }
                Equipo local = torneo.buscarEquipo(campos[3]);
                Equipo visitante = torneo.buscarEquipo(campos[4]);
                if (local == null || visitante == null) {
                    throw new IllegalArgumentException("el partido " + campos[3] + " - " + campos[4]
                            + " tiene equipos que no son del torneo de " + campos[0]);
                }
                Partido partido = new Partido(leerFecha(campos[1]), campos[2], local, visitante);
                torneo.addPartido(partido);
                if (!campos[5].isEmpty()) {
                    partido.registrarResultado(Integer.parseInt(campos[5]), Integer.parseInt(campos[6]));
                }
            }
        } catch (IllegalArgumentException | IllegalStateException | DateTimeParseException
                | IndexOutOfBoundsException e) {
            throw new SQLException("Datos incorrectos en " + rutaPartidos + ": " + e.getMessage(), e);
        }

        //see guardan los torneos ya hechos
        for (Torneo torneo : torneos.values()) {
            insertarFilasTorneo(conn, torneo);
        }
    }

    
    private List<String[]> leerCSV(Path rutaCSV) throws SQLException {
        List<String> lineas;
        try {
            lineas = Files.readAllLines(rutaCSV, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new SQLException("No se pudo leer el fichero " + rutaCSV.toAbsolutePath(), e);
        }

        List<String[]> filas = new ArrayList<>();
        for (int i = 1; i < lineas.size(); i++) {             // i = 1 para q no lea la cabecera
            String linea = lineas.get(i).trim();
            if (linea.isEmpty()) {
                continue;                                     
            }
            String[] campos = linea.split(";", -1);           
            for (int j = 0; j < campos.length; j++) {
                campos[j] = campos[j].trim();
            }
            filas.add(campos);
        }
        return filas;
    }

    //IAG (herramienta: Claude)
    //SIN-CAMBIOS ()
    private List<String> separarLista(String texto) {
        List<String> lista = new ArrayList<>();
        for (String parte : texto.split(",")) {
            lista.add(parte.trim());
        }
        return lista;
    }


    private LocalDate leerFecha(String texto) {
        return LocalDate.parse(texto, Torneo.FORMATO_FECHA);
    }
}
