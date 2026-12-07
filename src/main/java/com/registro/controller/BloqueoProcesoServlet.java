package com.registro.controller;

import com.registro.config.BloqueoProcesos;
import com.registro.dto.UsuarioDTO;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

/**
 * POST /bloqueo-proceso  pagina=/RegistrarCierreCaja.xhtml & tab=<id de la pestaña> & accion=tomar|latido|liberar
 * (lo llama js/bloqueo-proceso.js desde la página abierta).
 *  - tomar:   al cargar la pestaña. 204 si queda para ella; 409 si lo tiene otro usuario u otra pestaña
 *             (deja el aviso en la sesión y el script regresa al Dashboard).
 *  - latido:  cada 30 s, con inactivo=<segundos sin actividad del usuario>. 204 si sigue siendo de esta
 *             pestaña; 409 si otro lo tomó, o 409 con X-Bloqueo-Motivo: inactividad si pasó el límite.
 *  - liberar: al salir de la página (navigator.sendBeacon). 204.
 * Todas las respuestas llevan X-Bloqueo-Inactividad: <segundos> (límite de inactividad, para la página).
 */
@WebServlet("/bloqueo-proceso")
public class BloqueoProcesoServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        HttpSession session = req.getSession(false);
        Object u = session == null ? null : session.getAttribute("usuarioAutenticado");
        String[] proceso = BloqueoProcesoFilter.PROCESOS.get(req.getParameter("pagina"));
        String tab = req.getParameter("tab");
        if (!(u instanceof UsuarioDTO usuario)) { res.sendError(HttpServletResponse.SC_UNAUTHORIZED); return; }
        if (proceso == null || tab == null || tab.isBlank() || tab.length() > 64) {
            res.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        res.setHeader("X-Bloqueo-Inactividad", String.valueOf(BloqueoProcesos.INACTIVIDAD_MS / 1000));
        String clave = BloqueoProcesos.clave(proceso[0], BloqueoProcesoFilter.codEmp(usuario));
        if ("liberar".equals(req.getParameter("accion"))) {
            BloqueoProcesos.liberar(clave, session.getId(), tab);
            res.setStatus(HttpServletResponse.SC_NO_CONTENT);
            return;
        }
        long inactivoMs = 0;
        try {
            inactivoMs = Math.min(86_400, Math.max(0, Long.parseLong(req.getParameter("inactivo")))) * 1000;
        } catch (RuntimeException ex) { /* sin dato: 0 */ }
        BloqueoProcesos.Dueno dueno = BloqueoProcesos.tomar(clave, session.getId(), tab,
                BloqueoProcesoFilter.nombre(usuario), inactivoMs);
        if (dueno == null) {
            res.setStatus(HttpServletResponse.SC_NO_CONTENT);
            return;
        }
        if (dueno == BloqueoProcesos.POR_INACTIVIDAD) {
            res.setHeader("X-Bloqueo-Motivo", "inactividad");
            res.setStatus(HttpServletResponse.SC_CONFLICT);
            return;
        }
        if ("tomar".equals(req.getParameter("accion"))) {
            session.setAttribute(BloqueoProcesoFilter.AVISO, BloqueoProcesoFilter.aviso(proceso[1], dueno, session.getId()));
        }
        res.setStatus(HttpServletResponse.SC_CONFLICT);
    }
}
