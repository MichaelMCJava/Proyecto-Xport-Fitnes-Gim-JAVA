package com.registro.report;

import com.registro.controller.ConsultaRangoBean;
import com.registro.dto.ConsultasVentasDTO;
import com.registro.facade.ConsultasVentasFACADE;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Reporte PDF de Ventas e Ingresos (botón Reporte de VentasIngresos.xhtml): ?desde=&hasta=&filtro=
 * Datos: ConsultasVentasFACADE.Consulta_VentasXDiasF. Diseño: /reportes/ventas-ingresos.jrxml.
 */
@WebServlet("/reportes/ventas-ingresos.pdf")
public class ReporteVentasIngresosServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        LocalDate desde = ReportePdf.fecha(request, "desde", LocalDate.now().withDayOfMonth(1));
        LocalDate hasta = ReportePdf.fecha(request, "hasta", LocalDate.now());
        String error = ConsultaRangoBean.validarRango(desde, hasta);
        if (error != null) { response.sendError(HttpServletResponse.SC_BAD_REQUEST, error); return; }
        String filtro = request.getParameter("filtro") == null ? "" : request.getParameter("filtro").trim();

        List<ConsultasVentasDTO> ventas = new ConsultasVentasFACADE()
                .Consulta_VentasXDiasF(ReportePdf.codEmp(request), desde, hasta, filtro);

        Map<String, Object> p = ReportePdf.parametros(request);
        DateTimeFormatter f = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        p.put("PERIODO", "Del " + desde.format(f) + " al " + hasta.format(f));
        p.put("FILTRO", filtro);
        ReportePdf.enviar(this, response, "/reportes/ventas-ingresos.jrxml", "ventas_ingresos.pdf", p, ventas);
    }
}
