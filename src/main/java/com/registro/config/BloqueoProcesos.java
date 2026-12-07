package com.registro.config;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Evita que dos usuarios, o el mismo usuario en dos pestañas/ventanas, trabajen a la vez en el mismo
 * formulario de proceso (p. ej. Registrar Cierre de Caja), para no grabar dos veces la misma operación.
 * Basado en "Validar Usuario Repetido.txt" (FormularioLockBean), con estos cambios:
 *  - La clave es proceso + empresa ("cierre-caja|01"): bloquea a cualquier otro usuario o PC.
 *  - El dueño es la sesión + la pestaña: cada vez que se abre la página, js/bloqueo-proceso.js genera un
 *    identificador propio (tab). Dos pestañas del mismo navegador comparten sesión, pero no el tab.
 *  - Guarda quién lo tiene y desde cuándo, para el aviso ("Lo está usando JUAN PEREZ desde las 10:15").
 *  - Caduca solo: la página envía un latido cada 30 s (BloqueoProcesoServlet); si pasan 90 s sin
 *    latido (PC apagada, navegador cerrado, sin internet), otro ya puede entrar.
 *  - Caduca por inactividad: si en la página no hay actividad (mouse, teclado, clic, desplazamiento)
 *    durante INACTIVIDAD_MS (15 min), se libera. El latido informa cuánto lleva inactiva la pestaña.
 *  - Se libera al salir de la página, al cerrar sesión o al vencer la sesión (BloqueoSesionListener).
 * Está en memoria del Tomcat: vale para un solo servidor (el VPS) y se limpia al reiniciarlo.
 */
public final class BloqueoProcesos {

    /** Sin latido durante este tiempo, el bloqueo se considera abandonado. */
    static final long CADUCA_MS = 90_000;

    /**
     * Sin actividad del usuario en la página durante este tiempo, el proceso se libera. 15 min por defecto;
     * se puede cambiar sin recompilar con -Dgym.bloqueo.inactividad.seg=1200 en las opciones de Java de Tomcat.
     */
    public static final long INACTIVIDAD_MS = Math.max(60, Integer.getInteger("gym.bloqueo.inactividad.seg", 900)) * 1000L;

    /** Respuesta de {@link #tomar} cuando la propia pestaña perdió el proceso por inactividad. */
    public static final Dueno POR_INACTIVIDAD = new Dueno("", "", "inactividad");

    /** Quién tiene abierto el proceso: sesión + pestaña ("" mientras la página termina de cargar). */
    public static final class Dueno {
        final String sessionId;
        volatile String tab;
        final String usuario;
        final LocalDateTime desde = LocalDateTime.now();
        volatile long ultimoLatido = System.currentTimeMillis();
        volatile long ultimaActividad = System.currentTimeMillis();

        Dueno(String sessionId, String tab, String usuario) {
            this.sessionId = sessionId;
            this.tab = tab == null ? "" : tab;
            this.usuario = usuario == null || usuario.isBlank() ? "otro usuario" : usuario.trim();
        }

        boolean vencido() {
            long ahora = System.currentTimeMillis();
            return ahora - ultimoLatido > CADUCA_MS || ahora - ultimaActividad > INACTIVIDAD_MS;
        }
        public String getUsuario() { return usuario; }
        public String getDesdeTexto() { return desde.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")); }
        /** true si lo tiene la misma sesión (el mismo navegador) en otra pestaña o ventana. */
        public boolean esMismaSesion(String sessionId) { return this.sessionId.equals(sessionId); }
    }

    private static final ConcurrentHashMap<String, Dueno> BLOQUEOS = new ConcurrentHashMap<>();

    private BloqueoProcesos() { }

    /**
     * Registro en el log de Tomcat (catalina / stdout) de cada decisión, para revisar en el VPS por qué
     * alguien pudo o no pudo entrar. Ej.: [Bloqueo] cierre-caja|01 ENTRAR ses=1A2B3C4D tab=- -> OK (libre)
     */
    private static void log(String clave, String accion, String sessionId, String tab, String resultado) {
        System.out.println("[Bloqueo] " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM HH:mm:ss"))
                + " " + clave + " " + accion + " ses=" + corto(sessionId) + " tab=" + corto(tab) + " -> " + resultado
                + " (pid " + ProcessHandle.current().pid() + ")");
    }

    private static String corto(String v) { return v == null || v.isEmpty() ? "-" : v.length() > 8 ? v.substring(0, 8) : v; }

    private static String de(Dueno d) {
        return "ses=" + corto(d.sessionId) + " tab=" + corto(d.tab) + " " + d.usuario + " desde " + d.getDesdeTexto()
                + " ultimo latido hace " + (System.currentTimeMillis() - d.ultimoLatido) / 1000 + "s"
                + " inactivo " + (System.currentTimeMillis() - d.ultimaActividad) / 1000 + "s";
    }

    public static String clave(String proceso, String codEmp) { return proceso + "|" + (codEmp == null ? "" : codEmp.trim()); }

    /**
     * Al abrir la página (GET, BloqueoProcesoFilter): si está libre lo reserva para esta sesión, a la
     * espera de que la pestaña confirme con {@link #tomar}. Si ya es de esta sesión, deja pasar: la
     * pestaña se valida al cargar (puede ser una recarga de la misma pestaña).
     * @return null si puede entrar; si no, el dueño actual (otra sesión).
     */
    public static synchronized Dueno entrarPagina(String clave, String sessionId, String usuario) {
        Dueno actual = BLOQUEOS.get(clave);
        if (actual == null || actual.vencido()) {
            log(clave, "ENTRAR", sessionId, null, "OK (" + (actual == null ? "libre" : "vencido: " + de(actual)) + ")");
            BLOQUEOS.put(clave, new Dueno(sessionId, "", usuario));
            return null;
        }
        if (actual.esMismaSesion(sessionId)) {
            log(clave, "ENTRAR", sessionId, null, "OK misma sesion, valida la pestana");
            return null;
        }
        log(clave, "ENTRAR", sessionId, null, "BLOQUEADO, lo tiene " + de(actual));
        return actual;
    }

    /** Al grabar (CierreCajaBean): el clic del usuario cuenta como actividad. */
    public static Dueno tomar(String clave, String sessionId, String tab, String usuario) {
        return tomar(clave, sessionId, tab, usuario, 0);
    }

    /**
     * La pestaña toma el proceso (al cargar) o lo renueva (latido cada 30 s).
     * @param inactivoMs cuánto lleva la pestaña sin actividad del usuario (lo mide la página).
     * @return null si es (o queda) de esta pestaña; {@link #POR_INACTIVIDAD} si esta pestaña lo perdió por
     *         inactividad; si no, el dueño actual (otra sesión u otra pestaña).
     */
    public static synchronized Dueno tomar(String clave, String sessionId, String tab, String usuario, long inactivoMs) {
        String t = tab == null ? "" : tab;
        long inactivo = Math.max(0, inactivoMs);
        long ahora = System.currentTimeMillis();
        Dueno actual = BLOQUEOS.get(clave);
        boolean esMia = actual != null && actual.esMismaSesion(sessionId) && (actual.tab.isEmpty() || actual.tab.equals(t));

        if (inactivo > INACTIVIDAD_MS) {
            // Esta pestaña lleva demasiado sin uso: suelta el proceso (si lo tenía) y no lo vuelve a tomar.
            if (esMia) {
                BLOQUEOS.remove(clave);
                log(clave, "CADUCO", sessionId, t, "liberado por inactividad (" + inactivo / 1000 + "s)");
            }
            return esMia || actual == null || actual.vencido() ? POR_INACTIVIDAD : actual;
        }
        if (esMia) {
            // Es de esta pestaña y reporta actividad dentro del límite: se renueva (aunque el dato anterior
            // del servidor ya lo diera por vencido, el que vale es el que informa ahora la pestaña).
            if (actual.tab.isEmpty()) log(clave, "TOMAR", sessionId, t, "OK pestana confirmada");
            actual.tab = t;
            actual.ultimoLatido = ahora;
            actual.ultimaActividad = ahora - inactivo;
            return null;
        }
        if (actual == null || actual.vencido()) {
            log(clave, "TOMAR", sessionId, t, "OK (" + (actual == null ? "libre" : "vencido: " + de(actual)) + ")");
            Dueno nuevo = new Dueno(sessionId, t, usuario);
            nuevo.ultimaActividad = ahora - inactivo;
            BLOQUEOS.put(clave, nuevo);
            return null;
        }
        log(clave, "TOMAR", sessionId, t, "BLOQUEADO, lo tiene " + de(actual));
        return actual;
    }

    /** Al salir de la página: solo la pestaña dueña lo suelta. */
    public static synchronized void liberar(String clave, String sessionId, String tab) {
        Dueno actual = BLOQUEOS.get(clave);
        if (actual != null && actual.esMismaSesion(sessionId) && actual.tab.equals(tab == null ? "" : tab)) {
            BLOQUEOS.remove(clave);
            log(clave, "LIBERAR", sessionId, tab, "OK");
        }
    }

    /** Al cerrar o vencer la sesión: suelta todo lo que tenía. */
    public static synchronized void liberarPorSesion(String sessionId) {
        if (sessionId != null && BLOQUEOS.values().removeIf(d -> d.sessionId.equals(sessionId))) {
            log("*", "FIN SESION", sessionId, null, "liberado");
        }
    }
}
