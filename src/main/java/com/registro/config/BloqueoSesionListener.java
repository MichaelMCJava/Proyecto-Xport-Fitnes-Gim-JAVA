package com.registro.config;

import jakarta.servlet.annotation.WebListener;
import jakarta.servlet.http.HttpSessionEvent;
import jakarta.servlet.http.HttpSessionListener;

/** Al cerrar sesión o vencer la sesión, libera los procesos que tenía abiertos (BloqueoProcesos). */
@WebListener
public class BloqueoSesionListener implements HttpSessionListener {

    @Override
    public void sessionDestroyed(HttpSessionEvent se) {
        BloqueoProcesos.liberarPorSesion(se.getSession().getId());
    }
}
