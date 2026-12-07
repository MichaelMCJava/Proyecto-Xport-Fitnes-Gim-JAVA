package com.registro.report;

import com.registro.controller.ClienteBean;
import com.registro.dto.ClienteDTO;
import com.registro.facade.ClienteFACADE;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Reporte PDF de socios (botón "Generar reporte PDF" de ListaClientes.xhtml):
 *   /reportes/clientes.pdf?q=texto&orden=nombre|codigo&dir=asc|desc
 * Datos: ClienteFACADE.ObtenerListadoCliente (socios activos), filtrados y ordenados con
 * ClienteBean.filtrarYOrdenar, es decir, exactamente lo que muestra la grilla.
 * Diseño: /reportes/clientes.jrxml (A4 horizontal, mismo estilo que los demás reportes).
 */
@WebServlet("/reportes/clientes.pdf")
public class ReporteClientesServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String buscar = ClienteBean.limpiarBusqueda(request.getParameter("q"));
        String orden = "codigo".equals(request.getParameter("orden")) ? "codigo" : "nombre";
        String dir = "desc".equals(request.getParameter("dir")) ? "desc" : "asc";

        List<ClienteDTO> todos;
        try {
            todos = new ClienteFACADE().ObtenerListadoCliente();
        } catch (RuntimeException ex) {
            log("Error al consultar los socios para el reporte", ex);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "No se pudo consultar los socios.");
            return;
        }
        List<ClienteDTO> socios = ClienteBean.filtrarYOrdenar(todos, buscar, orden, dir);

        int ruc = 0, dni = 0, correo = 0;
        for (ClienteDTO c : socios) {
            if (esRuc(c)) ruc++; else dni++;
            if (c.getCorreo() != null && c.getCorreo().contains("@")) correo++;
        }

        StringBuilder criterio = new StringBuilder("Socios activos");
        criterio.append(buscar.isEmpty() ? "  ·  Todos" : "  ·  Búsqueda: \"" + buscar + "\" (" + socios.size() + " de " + todos.size() + ")");
        criterio.append("  ·  Ordenado por ").append("codigo".equals(orden) ? "código" : "nombre")
                .append("asc".equals(dir) ? " (ascendente)" : " (descendente)");

        Map<String, Object> p = ReportePdf.parametros(request);
        p.put("CRITERIO", criterio.toString());
        p.put("CON_DNI", dni);
        p.put("CON_RUC", ruc);
        p.put("CON_CORREO", correo);
        ReportePdf.enviar(this, response, "/reportes/clientes.jrxml", "reporte_socios.pdf", p, socios);
    }

    /** RUC si el tipo de documento lo dice o si el número tiene 11 dígitos. */
    private static boolean esRuc(ClienteDTO c) {
        String tipo = c.getTipoId() == null ? "" : c.getTipoId().trim();
        if (!tipo.isEmpty()) return tipo.equalsIgnoreCase("RUC");
        return c.getRucDNI() != null && c.getRucDNI().trim().length() == 11;
    }
}
