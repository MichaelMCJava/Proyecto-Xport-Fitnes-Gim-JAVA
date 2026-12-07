package com.registro.controller;

import com.registro.config.BloqueoProcesos;
import com.registro.dto.UsuarioDTO;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Map;

/**
 * Un solo usuario a la vez en los formularios de proceso (BloqueoProcesos).
 * Al abrir la página (GET) lo reserva para esta sesión; si otra sesión lo está usando, regresa al
 * Dashboard con el aviso "Registrar Cierre de Caja está siendo usado por ... desde ...".
 * Dentro del mismo navegador (misma sesión) la pestaña se valida al cargar con js/bloqueo-proceso.js.
 * Para proteger otro formulario: agregarlo a PROCESOS y a urlPatterns, e incluir en la página
 * js/bloqueo-proceso.js (latido y liberación al salir).
 */
@WebFilter(urlPatterns = {"/RegistrarCierreCaja.xhtml"})
public class BloqueoProcesoFilter implements Filter {

    /** Página -> {clave del proceso, nombre para el aviso}. */
    static final Map<String, String[]> PROCESOS = Map.of(
            "/RegistrarCierreCaja.xhtml", new String[] {"cierre-caja", "Registrar Cierre de Caja"});

    /** Atributo de sesión con el texto del aviso que muestra el Dashboard (?aviso=proceso-ocupado). */
    static final String AVISO = "avisoProcesoOcupado";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;
        String[] proceso = PROCESOS.get(req.getServletPath());
        HttpSession session = req.getSession(false);
        Object u = session == null ? null : session.getAttribute("usuarioAutenticado");

        // Sin sesión: AutenticacionFilter se encarga. Postbacks/ajax: se valida al grabar (CierreCajaBean).
        if (proceso == null || !(u instanceof UsuarioDTO usuario) || !"GET".equalsIgnoreCase(req.getMethod())) {
            chain.doFilter(request, response);
            return;
        }

        String clave = BloqueoProcesos.clave(proceso[0], codEmp(usuario));
        BloqueoProcesos.Dueno dueno = BloqueoProcesos.entrarPagina(clave, session.getId(), nombre(usuario));
        if (dueno == null) {
            // La pestaña confirma al cargar (js/bloqueo-proceso.js); si el mismo navegador ya lo tiene
            // abierto en otra pestaña o ventana, el script la regresa al Dashboard.
            chain.doFilter(request, response);
            return;
        }
        session.setAttribute(AVISO, aviso(proceso[1], dueno, session.getId()));
        res.sendRedirect(req.getContextPath() + "/dashboard.xhtml?aviso=proceso-ocupado");
    }

    /** Texto del aviso del Dashboard: otro usuario/PC, o el mismo navegador en otra pestaña o ventana. */
    static String aviso(String nombreProceso, BloqueoProcesos.Dueno dueno, String sessionId) {
        if (dueno.esMismaSesion(sessionId)) {
            return nombreProceso + " ya está abierto en otra pestaña o ventana de este navegador (desde el "
                    + dueno.getDesdeTexto() + "). Para evitar registros duplicados trabaje en esa pestaña,"
                    + " o ciérrela y vuelva a entrar.";
        }
        return nombreProceso + " está siendo usado por " + dueno.getUsuario() + " desde el " + dueno.getDesdeTexto()
                + ". Para evitar registros duplicados solo un usuario puede trabajar en este proceso a la vez;"
                + " intente cuando lo haya cerrado.";
    }

    static String codEmp(UsuarioDTO u) {
        return u.getCodEmp() == null || u.getCodEmp().isBlank() ? "01" : u.getCodEmp().trim();
    }

    static String nombre(UsuarioDTO u) {
        String n = ((u.getNombres() == null ? "" : u.getNombres()) + " "
                + (u.getApellidoPaterno() == null ? "" : u.getApellidoPaterno())).trim();
        return n.isEmpty() ? u.getUsuario() : n;
    }
}
