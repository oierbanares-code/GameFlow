# GameFlow

Gestor de torneos deportivos (ligas y eliminatorias) en Java Swing con base de datos SQLite.
Proyecto en equipo de Programación III, Universidad de Deusto, curso 2026-2027.

**Equipo:** Oier Bañares, Manex Moreno, Borja Arroyo y Alex Martínez.

## Cómo abrirlo en Eclipse

1. Java 21.
2. File → Import… → Git → Projects from Git (with smart import) → Clone URI.
3. Si no sale como proyecto Java: Configure → Convert to Java Project y, en `src`, Build Path → Use as Source Folder.
4. Clic derecho en `lib/sqlite-jdbc-3.54.1.0.jar` → Build Path → Add to Build Path.
5. Ejecutar `main.Main`.

La base de datos (`resources/db/gameflow.db`) no está en el repositorio: se crea sola la primera vez con los datos
de `resources/data`.

**Usuario de prueba:** `admin` / `admin`

## Paquetes

| Paquete | Contenido |
|---|---|
| `main` | Programa principal |
| `gui` | Ventanas, modelos de tabla, renderers y tareas de los hilos |
| `domain` | Clases de dominio |
| `db` | Acceso a la base de datos |

