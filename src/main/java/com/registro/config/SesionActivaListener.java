package com.registro.config;

import com.registro.dto.UsuarioDTO;
import jakarta.servlet.ServletRequestEvent;
import jakarta.servlet.ServletRequestListener;
import jakarta.servlet.annotation.WebListener;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpSessionEvent;
import jakarta.servlet.http.HttpSessionListener;

/**
 * Usuarios conectados (SesionesActivas):
 *  - requestInitialized: en cada página o ajax (*.xhtml) de un usuario que inició sesión registra o
 *    actualiza su conexión (usuario, IP, origen local/internet, navegador, página, última actividad).
 *    Es un listener y no un filtro para que se ejecute antes que todos los filtros (los que redirigen,
 *    como CajaAbiertaFilter, también cuentan como actividad).
 *  - sessionDestroyed: al cerrar sesión o vencer la sesión el usuario deja de aparecer.
 * Los archivos de JSF (jakarta.faces.resource: css/js de las librerías) no cuentan como actividad.
 */
@WebListener
public class SesionActivaListener implements HttpSessionListener, ServletRequestListener {

    @Override
    public void requestInitialized(ServletRequestEvent sre) {
        if (!(sre.getServletRequest() instanceof HttpServletRequest req)) return;
        try {
            String path = req.getServletPath();
            if (path == null || !path.endsWith(".xhtml")) return;
            HttpSession session = req.getSession(false);
            Object u = session == null ? null : session.getAttribute("usuarioAutenticado");
            if (!(u instanceof UsuarioDTO usuario)) return;
            boolean recurso = path.startsWith("/jakarta.faces.resource");
            String nombre = ((usuario.getNombres() == null ? "" : usuario.getNombres()) + " "
                    + (usuario.getApellidoPaterno() == null ? "" : usuario.getApellidoPaterno())).trim();
            String login = texto(usuario.getUsuario(), session.getAttribute("usuario"));
            SesionesActivas.actividad(req, session.getId(), login, nombre.isEmpty() ? login : nombre,
                    texto(usuario.getArea(), null), texto(usuario.getRol(), null), !recurso);
        } catch (RuntimeException ex) {
            // El registro de conectados nunca debe impedir usar la aplicación
        }
    }

    @Override
    public void sessionDestroyed(HttpSessionEvent se) {
        SesionesActivas.quitar(se.getSession().getId());
    }

    private static String texto(String v, Object alterno) {
        if (v != null && !v.isBlank()) return v.trim();
        return alterno == null ? "" : alterno.toString().trim();
    }
}
