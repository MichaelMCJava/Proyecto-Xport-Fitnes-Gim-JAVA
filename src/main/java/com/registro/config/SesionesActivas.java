package com.registro.config;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Usuarios conectados a la aplicación web, en memoria (página UsuariosConectados.xhtml).
 *  - SesionActivaListener registra la sesión en la primera página después de iniciar sesión y, en cada
 *    página o ajax, actualiza la última actividad, la página y la IP; la quita al cerrar sesión o al
 *    vencer la sesión (30 min sin uso).
 *  - Origen: "Red local" si la IP es privada (192.168.x, 10.x, 172.16-31.x), del mismo servidor, o una
 *    de las IP públicas del gimnasio (gym.ips.locales en gimnasio-bd.properties: como la aplicación está
 *    en un VPS, las PCs del gimnasio llegan con la IP pública de su router); "Internet" en otro caso.
 *    Detrás de IIS se toma la IP real del encabezado X-Forwarded-For.
 * Se borra al reiniciar Tomcat (los usuarios vuelven a aparecer al usar la aplicación).
 */
public final class SesionesActivas {

    /** Sin actividad durante este tiempo se muestra como "Inactivo" (la sesión sigue viva hasta vencer). */
    public static final long INACTIVO_MIN = 5;

    /** Una sesión conectada. */
    public static final class Conexion {
        final String sessionId;
        final LocalDateTime inicio = LocalDateTime.now();
        volatile String usuario, nombre, area, rol, ip, origen, navegador, pagina;
        volatile LocalDateTime ultimaActividad = LocalDateTime.now();

        Conexion(String sessionId) { this.sessionId = sessionId; }

        public String getSessionId() { return sessionId; }
        public String getSesionCorta() { return sessionId.length() > 8 ? sessionId.substring(0, 8) : sessionId; }
        public LocalDateTime getInicio() { return inicio; }
        public LocalDateTime getUltimaActividad() { return ultimaActividad; }
        public String getUsuario() { return usuario; }
        public String getNombre() { return nombre; }
        public String getArea() { return area; }
        public String getRol() { return rol; }
        public String getIp() { return ip; }
        public String getOrigen() { return origen; }
        public boolean isExterno() { return ORIGEN_INTERNET.equals(origen); }
        public String getNavegador() { return navegador; }
        public String getPagina() { return pagina; }
        public long getMinutosInactivo() { return Duration.between(ultimaActividad, LocalDateTime.now()).toMinutes(); }
        public boolean isActivo() { return getMinutosInactivo() < INACTIVO_MIN; }
    }

    public static final String ORIGEN_LOCAL = "Red local";
    public static final String ORIGEN_INTERNET = "Internet";

    private static final ConcurrentHashMap<String, Conexion> SESIONES = new ConcurrentHashMap<>();

    private SesionesActivas() { }

    /** Registra (si es nueva) o actualiza la sesión del usuario que hace esta petición. */
    public static void actividad(HttpServletRequest req, String sessionId, String usuario, String nombre,
                                 String area, String rol, boolean contarActividad) {
        Conexion c = SESIONES.computeIfAbsent(sessionId, Conexion::new);
        c.usuario = usuario;
        c.nombre = nombre;
        c.area = area;
        c.rol = rol;
        c.ip = ipCliente(req);
        c.origen = origen(c.ip);
        if (c.navegador == null) c.navegador = navegador(req.getHeader("User-Agent"));
        if (contarActividad || c.pagina == null) {
            c.pagina = pagina(req.getServletPath());
            c.ultimaActividad = LocalDateTime.now();
        }
    }

    public static void quitar(String sessionId) {
        if (sessionId != null) SESIONES.remove(sessionId);
    }

    /** Conectados, los más recientes primero. */
    public static List<Conexion> lista() {
        List<Conexion> l = new ArrayList<>(SESIONES.values());
        l.sort(Comparator.comparing(Conexion::getUltimaActividad).reversed());
        return l;
    }

    // ------------------------------------------------------------------ IP y origen

    /**
     * IP del cliente. Si la petición llega desde un proxy de la misma red (IIS en el VPS), la IP real
     * viene en X-Forwarded-For (la primera de la lista); si no, se usa la dirección de la conexión.
     */
    static String ipCliente(HttpServletRequest req) {
        String remota = req.getRemoteAddr();
        String xff = req.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank() && esPrivada(remota)) {
            String primera = xff.split(",")[0].trim();
            if (!primera.isEmpty() && primera.length() <= 45) return quitarPuerto(primera);
        }
        return "0:0:0:0:0:0:0:1".equals(remota) || "::1".equals(remota) ? "127.0.0.1" : remota;
    }

    /** IIS (ARR) puede enviar "201.1.2.3:51234": se quita el puerto (no en IPv6). */
    private static String quitarPuerto(String ip) {
        int dos = ip.indexOf(':');
        return dos > 0 && dos == ip.lastIndexOf(':') ? ip.substring(0, dos) : ip;
    }

    static String origen(String ip) { return esPrivada(ip) || esDelGimnasio(ip) ? ORIGEN_LOCAL : ORIGEN_INTERNET; }

    /**
     * IP públicas del gimnasio: gym.ips.locales=181.65.10.20, 190.12.34.   (separadas por coma; si termina
     * en punto es un rango, p. ej. "190.12.34." = 190.12.34.0 a 190.12.34.255). También por la variable
     * de entorno GYM_IPS_LOCALES o -Dgym.ips.locales.
     */
    static boolean esDelGimnasio(String ip) {
        if (ip == null) return false;
        String lista;
        try {
            lista = ConexionBD.valor("GYM_IPS_LOCALES", "gym.ips.locales");
        } catch (RuntimeException ex) {
            return false;
        }
        if (lista == null || lista.isBlank()) return false;
        String i = ip.trim();
        for (String parte : lista.split(",")) {
            String x = parte.trim();
            if (x.isEmpty()) continue;
            if (x.endsWith(".") ? i.startsWith(x) : i.equals(x)) return true;
        }
        return false;
    }

    /** IP de la red local o del mismo equipo (IPv4 privadas, loopback, IPv6 local). */
    static boolean esPrivada(String ip) {
        if (ip == null || ip.isBlank()) return true;
        String i = ip.trim().toLowerCase();
        if (i.startsWith("::ffff:")) i = i.substring(7);
        if (i.equals("::1") || i.equals("0:0:0:0:0:0:0:1") || i.startsWith("127.") || i.startsWith("10.")
                || i.startsWith("192.168.") || i.startsWith("169.254.") || i.startsWith("fe80:")
                || i.startsWith("fc") || i.startsWith("fd")) return true;
        if (i.startsWith("172.")) {
            String[] p = i.split("\\.");
            try {
                int b = Integer.parseInt(p[1]);
                return b >= 16 && b <= 31;
            } catch (RuntimeException ex) {
                return false;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ textos

    /** "/RegistrarCierreCaja.xhtml" -> "RegistrarCierreCaja". */
    static String pagina(String servletPath) {
        if (servletPath == null) return "";
        String p = servletPath.startsWith("/") ? servletPath.substring(1) : servletPath;
        return p.endsWith(".xhtml") ? p.substring(0, p.length() - 6) : p;
    }

    /** Navegador y sistema a partir del User-Agent: "Edge · Windows", "Chrome · Android"... */
    static String navegador(String ua) {
        if (ua == null) return "";
        String n = ua.contains("Edg/") ? "Edge" : ua.contains("OPR/") ? "Opera" : ua.contains("Firefox/") ? "Firefox"
                : ua.contains("Chrome/") ? "Chrome" : ua.contains("Safari/") ? "Safari" : "Otro";
        String s = ua.contains("Android") ? "Android" : ua.contains("iPhone") || ua.contains("iPad") ? "iOS"
                : ua.contains("Windows") ? "Windows" : ua.contains("Mac OS") ? "macOS" : ua.contains("Linux") ? "Linux" : "";
        return s.isEmpty() ? n : n + " · " + s;
    }
}
