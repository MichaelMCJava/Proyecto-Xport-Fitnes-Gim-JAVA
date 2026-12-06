package com.registro.report;

import com.registro.controller.ConsultaRangoBean;
import com.registro.controller.CuentasXCobrarBean;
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
 * Reporte PDF de Cuentas por Cobrar - cobranzas (botón Reporte de CuentasXCobrar.xhtml): ?desde=&hasta=&filtro=
 * Datos: ConsultasVentasFACADE.Consulta_HistorialCobranzasClientesF. Diseño: /reportes/cuentas-cobrar.jrxml.
 * TOTAL y SALDO se calculan con CuentasXCobrarBean.totales (la misma regla de la página).
 */
@WebServlet("/reportes/cuentas-cobrar.pdf")
public class ReporteCobranzasServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        LocalDate desde = ReportePdf.fecha(request, "desde", LocalDate.now().withDayOfMonth(1));
        LocalDate hasta = ReportePdf.fecha(request, "hasta", LocalDate.now());
        String error = ConsultaRangoBean.validarRango(desde, hasta);
        if (error != null) { response.sendError(HttpServletResponse.SC_BAD_REQUEST, error); return; }
        String filtro = request.getParameter("filtro") == null ? "" : request.getParameter("filtro").trim();

        List<ConsultasVentasDTO> pagos = new ConsultasVentasFACADE()
                .Consulta_HistorialCobranzasClientesF(ReportePdf.codEmp(request), desde, hasta, filtro);
        double[] t = CuentasXCobrarBean.totales(pagos);

        Map<String, Object> p = ReportePdf.parametros(request);
        DateTimeFormatter f = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        p.put("PERIODO", "Del " + desde.format(f) + " al " + hasta.format(f));
        p.put("FILTRO", filtro);
        p.put("TOTAL_DEUDA", t[0]);
        p.put("TOTAL_SALDO", t[2]);
        p.put("CUENTAS", (int) t[3]);
        ReportePdf.enviar(this, response, "/reportes/cuentas-cobrar.jrxml", "cuentas_por_cobrar.pdf", p, pagos);
    }
}
