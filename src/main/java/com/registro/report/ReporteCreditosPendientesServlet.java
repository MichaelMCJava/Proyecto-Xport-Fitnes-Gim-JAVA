package com.registro.report;

import com.registro.controller.CreditosPendientesBean;
import com.registro.dto.CreditosPendientesDTO;
import com.registro.facade.CreditosPendientesFACADE;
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
 * Reporte PDF de Ver Créditos Pendientes (botón Reporte [F4] de CreditosPendientes.xhtml):
 *   ?estado=ADEUDA|CANCELADO|(vacío = todas)&porFecha=0|1&desde=yyyy-MM-dd&hasta=yyyy-MM-dd&filtro=texto
 * Datos: CreditosPendientesFACADE.Lista_CtasXCobrarF (sp_CtasXCobrar_Lista), la misma grilla de la página.
 * Diseño: /reportes/creditos-pendientes.jrxml. Totales con CreditosPendientesBean.totales (sin anuladas).
 */
@WebServlet("/reportes/creditos-pendientes.pdf")
public class ReporteCreditosPendientesServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String estado = request.getParameter("estado") == null ? "" : request.getParameter("estado").trim();
        if (!CreditosPendientesDTO.ADEUDA.equals(estado) && !CreditosPendientesDTO.CANCELADO.equals(estado)) estado = "";
        boolean porFecha = "1".equals(request.getParameter("porFecha"));
        LocalDate desde = ReportePdf.fecha(request, "desde", LocalDate.now().withDayOfMonth(1));
        LocalDate hasta = ReportePdf.fecha(request, "hasta", LocalDate.now());
        String error = CreditosPendientesBean.validar(porFecha, desde, hasta);
        if (error != null) { response.sendError(HttpServletResponse.SC_BAD_REQUEST, error); return; }
        String filtro = request.getParameter("filtro") == null ? "" : request.getParameter("filtro").trim();
        if (filtro.length() > 100) filtro = filtro.substring(0, 100);

        List<CreditosPendientesDTO> cuentas = new CreditosPendientesFACADE()
                .Lista_CtasXCobrarF(ReportePdf.codEmp(request), estado, filtro, porFecha, desde, hasta);
        double[] t = CreditosPendientesBean.totales(cuentas);

        DateTimeFormatter f = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        StringBuilder criterio = new StringBuilder("Estado: ").append(CreditosPendientesBean.nombreEstado(estado));
        criterio.append(porFecha ? "  ·  Emitidas del " + desde.format(f) + " al " + hasta.format(f) : "  ·  Todas las fechas");
        if (!filtro.isEmpty()) criterio.append("  ·  Búsqueda: \"").append(filtro).append('"');

        Map<String, Object> p = ReportePdf.parametros(request);
        p.put("CRITERIO", criterio.toString());
        p.put("TOTAL", t[0]);
        p.put("COBRADO", t[1]);
        p.put("SALDO", t[2]);
        p.put("CON_SALDO", (int) t[3]);
        ReportePdf.enviar(this, response, "/reportes/creditos-pendientes.jrxml", "creditos_pendientes.pdf", p, cuentas);
    }
}
