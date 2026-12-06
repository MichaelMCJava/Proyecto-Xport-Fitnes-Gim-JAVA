package com.registro.report;

import com.registro.dto.ComprobanteVentaDTO;
import com.registro.facade.PuntoVentaFACADE;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import net.sf.jasperreports.engine.JRParameter;

/**
 * Comprobante de una venta en PDF (cuadro "Imprimir" del Punto de Venta, modelo ModeloImpresion.jpg):
 *   /reportes/comprobante.pdf?pedido=0000000025&amp;formato=ticket    -> ticket de 80 mm (una tira del largo justo)
 *   /reportes/comprobante.pdf?pedido=0000000025&amp;formato=a4        -> hoja A4
 *   ... &amp;descargar=1                                              -> se descarga en vez de abrirse
 * Datos: PuntoVentaFACADE.Reporte_TicketVentaF (sp_Reporte_TicketVenta, el mismo del ticket del WinForm),
 * solo de la empresa del usuario en sesión. La ruta /reportes/* exige sesión (AutenticacionFilter).
 */
@WebServlet("/reportes/comprobante.pdf")
public class ComprobanteVentaServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String pedido = request.getParameter("pedido");
        pedido = pedido == null ? "" : pedido.trim();
        if (!pedido.matches("[0-9A-Za-z-]{1,10}")) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Indique el número de pedido de la venta.");
            return;
        }
        boolean ticket = !"a4".equalsIgnoreCase(request.getParameter("formato"));
        boolean descargar = "1".equals(request.getParameter("descargar"));

        List<ComprobanteVentaDTO> datos;
        try {
            datos = new PuntoVentaFACADE().Reporte_TicketVentaF(ReportePdf.codEmp(request), pedido);
        } catch (RuntimeException ex) {
            log("Comprobante de la venta " + pedido, ex);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "No se pudo leer la venta. Revisa el registro de Tomcat.");
            return;
        }
        if (datos.isEmpty()) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "No se encontró la venta N° " + pedido + ".");
            return;
        }

        Map<String, Object> p = ReportePdf.parametros(request);
        if (ticket) p.put(JRParameter.IS_IGNORE_PAGINATION, Boolean.TRUE);   // una sola tira, sin cortes de hoja
        ComprobanteVentaDTO c = datos.get(0);
        String archivo = (c.getTipoDocumento() + " " + c.getComprobante() + (ticket ? " ticket" : ""))
                .trim().replaceAll("[^0-9A-Za-z._ -]", "").replaceAll("\\s+", "_") + ".pdf";
        response.setHeader("Cache-Control", "no-store");
        ReportePdf.enviar(this, response, ticket ? "/reportes/comprobante-ticket.jrxml" : "/reportes/comprobante-a4.jrxml",
                archivo, p, datos, descargar);
    }
}
