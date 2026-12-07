package com.registro.controller;

import com.registro.dto.AlmacenDTO;
import com.registro.dto.NegocioDTO;
import com.registro.dto.UsuarioDTO;
import com.registro.facade.AlmacenFACADE;
import com.registro.facade.NegocioFACADE;
import com.registro.facade.UsuarioFACADE;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.concurrent.ConcurrentHashMap;
import jakarta.inject.Named;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Controlador de vista JSF para inicio y cierre de sesión. */
@Named("loginBean")
@RequestScoped
public class LoginBean implements Serializable {
    private static final long serialVersionUID = 1L;

    private String usuario;
    private String contrasena;
    private String error;
    private String nombreNegocio = "Xport Fitness Gym";

    @PostConstruct
    public void init() {
        try {
            List<NegocioDTO> negocios = new NegocioFACADE().obtenerListadoNegocio();
            if (negocios != null && !negocios.isEmpty()
                    && negocios.get(0).getRazonComercial() != null
                    && !negocios.get(0).getRazonComercial().isBlank()) {
                nombreNegocio = negocios.get(0).getRazonComercial();
            }
        } catch (RuntimeException ex) {
            // La pantalla de inicio debe seguir apareciendo aunque la BD no esté disponible.
        }
    }

    public String autenticar() {
        error = null;
        if (usuario == null || usuario.isBlank() || contrasena == null || contrasena.isBlank()) {
            error = "Ingrese su usuario y contraseña.";
            return null;
        }

        UsuarioDTO dto = new UsuarioFACADE().login(usuario.trim(), contrasena);
        if (dto == null) {
            error = "Usuario o contraseña incorrectos, o no fue posible validar el acceso.";
            return null;
        }

        ExternalContext external = FacesContext.getCurrentInstance().getExternalContext();
        Map<String, Object> session = external.getSessionMap();
        session.put("usuarioAutenticado", dto);
        session.put("usuario", usuario.trim());
        String rol = dto.getRol() == null ? "" : dto.getRol().trim();
        session.put("rol", rol);
        session.put("area", dto.getArea() == null ? "" : dto.getArea().trim());
        session.put("esAdmin", tieneAccesoTotal(dto));
        GeneraMovimientoDiaStockB(dto);
        return "/dashboard.xhtml?faces-redirect=true";
    }

    /**
     * Al iniciar sesión genera el movimiento de stock del día (sp_GeneraMovimientoDiaStock) para la
     * empresa del usuario. El procedimiento no duplica: si el movimiento de hoy ya existe, no hace nada.
     * Si falla, el usuario igual entra; el error queda en el log de Tomcat.
     */
    private void GeneraMovimientoDiaStockB(UsuarioDTO usuario) {
        String codEmp = usuario.getCodEmp() == null || usuario.getCodEmp().isBlank()
                ? "01" : usuario.getCodEmp().trim();
        try {
            AlmacenDTO almacen = new AlmacenDTO();
            almacen.setCodEmp(codEmp);
            almacen.setFechaMovimiento(LocalDate.now().atStartOfDay());
            if (!new AlmacenFACADE().GeneraMovimientoDiaStockF(almacen)) {
                System.err.println("[LoginBean] sp_GeneraMovimientoDiaStock no se completó para CodEmp " + codEmp);
            }
        } catch (RuntimeException ex) {
            System.err.println("[LoginBean] Error al generar el movimiento de stock del día: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    /**
     * Acceso a todos los formularios (menús Personal y Catálogo, cambiar clave de otros, etc.):
     * rol Administrador o Sistemas (Rol.nombre_rol, que devuelve sp_IngresoUsuarioSistema como "Rol")
     * o personal del área de Sistemas.
     */
    public static boolean tieneAccesoTotal(UsuarioDTO dto) {
        if (dto == null) return false;
        return esRolAccesoTotal(dto.getRol()) || esAreaSistemas(dto.getArea());
    }

    /** Área "Sistemas" sin importar mayúsculas ni espacios (Sistemas, SISTEMAS, Área de Sistemas...). */
    public static boolean esAreaSistemas(String area) {
        if (area == null) return false;
        return area.trim().toUpperCase(java.util.Locale.ROOT).contains("SISTEMA");
    }

    /**
     * Roles de la tabla Rol con acceso total: Administrador y Sistemas, sin importar mayúsculas,
     * tildes ni espacios (ADMIN, Administrador, ADMINISTRADOR, Sistemas, SISTEMA...).
     */
    public static boolean esRolAccesoTotal(String rol) {
        if (rol == null) return false;
        String r = java.text.Normalizer.normalize(rol.trim(), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toUpperCase(java.util.Locale.ROOT);
        return r.equals("ADMIN") || r.startsWith("ADMINISTRADOR") || r.startsWith("SISTEMA");
    }

    public String cerrarSesion() {
        ExternalContext external = FacesContext.getCurrentInstance().getExternalContext();
        external.invalidateSession();
        return "/login.xhtml?faces-redirect=true";
    }

    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario; }
    public String getContrasena() { return contrasena; }
    public void setContrasena(String contrasena) { this.contrasena = contrasena; }
    public String getError() { return error; }
    public void setError(String error) { this.error = error; }
    public String getNombreNegocio() { return nombreNegocio; }
}
