package com.registro.controller;

import com.registro.config.SesionesActivas;
import com.registro.config.SesionesActivas.Conexion;
import com.registro.dto.UsuarioDTO;
import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * UsuariosConectados.xhtml (Configuraciones > Usuarios conectados): quién está usando la aplicación web
 * ahora, desde la red local del gimnasio o desde internet (SesionesActivas, en memoria).
 * Solo lo ven las áreas Administración y Sistemas, o usuarios con acceso total (igual que los
 * "Registros del sistema del día" del Dashboard).
 * Filtro por origen con ?origen=local | internet (vacío = todos).
 */
@Named("usuariosConectadosBean")
@RequestScoped
public class UsuariosConectadosBean {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private List<Conexion> todos;

    /** Administración, Sistemas o acceso total. */
    public boolean isPermitido() {
        UsuarioDTO u = MembresiaBean.usuarioEnSesion();
        return u != null && (DashboardBean.esAreaAdministracionOSistemas(u.getArea()) || LoginBean.tieneAccesoTotal(u));
    }

    private List<Conexion> todos() {
        if (todos == null) todos = SesionesActivas.lista();
        return todos;
    }

    public String getOrigen() {
        String o = FacesContext.getCurrentInstance().getExternalContext().getRequestParameterMap().get("origen");
        return "local".equals(o) || "internet".equals(o) ? o : "";
    }

    /** Lista de la grilla según el filtro de origen (vacía si no tiene permiso). */
    public List<Conexion> getConexiones() {
        if (!isPermitido()) return List.of();
        String o = getOrigen();
        if (o.isEmpty()) return todos();
        boolean internet = "internet".equals(o);
        return todos().stream().filter(c -> c.isExterno() == internet).toList();
    }

    public int getTotal() { return isPermitido() ? todos().size() : 0; }
    public long getLocales() { return isPermitido() ? todos().stream().filter(c -> !c.isExterno()).count() : 0; }
    public long getExternos() { return isPermitido() ? todos().stream().filter(Conexion::isExterno).count() : 0; }
    public long getActivos() { return isPermitido() ? todos().stream().filter(Conexion::isActivo).count() : 0; }
    /** Usuarios distintos (un usuario puede estar en dos navegadores o PCs). */
    public long getUsuariosDistintos() {
        return isPermitido() ? todos().stream().map(c -> c.getUsuario().toLowerCase()).distinct().count() : 0;
    }
    public long getMinutosInactivo() { return SesionesActivas.INACTIVO_MIN; }

    /** La fila de quien está mirando la página. */
    public boolean esMiSesion(Conexion c) {
        return c.getSessionId().equals(FacesContext.getCurrentInstance().getExternalContext().getSessionId(false));
    }

    /** Cuántas sesiones tiene abiertas ese mismo usuario (para marcar "en 2 lugares"). */
    public long sesionesDe(Conexion c) {
        return todos().stream().filter(x -> x.getUsuario().equalsIgnoreCase(c.getUsuario())).count();
    }

    public String hora(LocalDateTime t) {
        if (t == null) return "";
        return t.toLocalDate().equals(LocalDate.now()) ? t.format(HORA) : t.format(FECHA_HORA);
    }

    /** "ahora", "hace 3 min", "hace 1 h 05 min". */
    public String hace(LocalDateTime t) {
        if (t == null) return "";
        long seg = Duration.between(t, LocalDateTime.now()).getSeconds();
        if (seg < 60) return "ahora";
        long min = seg / 60;
        if (min < 60) return "hace " + min + " min";
        return "hace " + (min / 60) + " h " + String.format("%02d", min % 60) + " min";
    }

    /** Tiempo conectado: "25 min", "2 h 10 min". */
    public String duracion(LocalDateTime inicio) {
        long min = Duration.between(inicio, LocalDateTime.now()).toMinutes();
        return min < 60 ? min + " min" : (min / 60) + " h " + String.format("%02d", min % 60) + " min";
    }

    public String getActualizado() { return LocalDateTime.now().format(HORA); }

    // ---------------------------------------------------------------- tarjeta del Dashboard

    /** Usuarios distintos conectados (lo ve cualquier usuario en el Dashboard; sin nombres ni IP). */
    public long getUsuariosConectados() {
        return todos().stream().map(c -> c.getUsuario().toLowerCase()).distinct().count();
    }

    /**
     * Dashboard (solo con permiso): una fila por usuario, la conexión más reciente primero, máximo 5.
     * Si el usuario está en varios lugares se marca con sesionesDe(c) > 1.
     */
    public List<Conexion> getResumenDashboard() {
        if (!isPermitido()) return List.of();
        java.util.Set<String> vistos = new java.util.HashSet<>();
        return todos().stream().filter(c -> vistos.add(c.getUsuario().toLowerCase())).limit(5).toList();
    }

    /** Cuántos usuarios no entran en la tarjeta (más de 5). */
    public long getRestoDashboard() { return Math.max(0, getUsuariosConectados() - 5); }
}
