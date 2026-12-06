package com.registro.report;

import com.registro.dto.UsuarioDTO;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;

/**
 * Lo común de los reportes PDF con JasperReports, para que cada servlet quede en pocas líneas:
 *  - compila cada plantilla .jrxml una sola vez y la guarda en memoria;
 *  - llena el reporte con la lista de DTO tal cual (JRBeanCollectionDataSource: cada field del
 *    JRXML es una propiedad del DTO, sin copiar datos campo por campo);
 *  - devuelve el PDF al navegador (se abre en la pestaña) o un error 500 con el detalle en el log.
 *
 * Uso en un servlet:
 *   Map<String, Object> p = ReportePdf.parametros(request);   // EMPRESA, FECHA, USUARIO
 *   ReportePdf.enviar(this, response, "/reportes/mi-reporte.jrxml", "mi_reporte.pdf", p, lista);
 */
public final class ReportePdf {

    private static final Map<String, JasperReport> PLANTILLAS = new ConcurrentHashMap<>();

    private ReportePdf() { }

    public static void enviar(HttpServlet servlet, HttpServletResponse response, String plantilla,
                              String archivo, Map<String, Object> parametros, Collection<?> datos) throws IOException {
        enviar(servlet, response, plantilla, archivo, parametros, datos, false);
    }

    /**
     * Igual que {@link #enviar(HttpServlet, HttpServletResponse, String, String, Map, Collection)}; con
     * descargar = true el navegador guarda el PDF (attachment) en vez de abrirlo en la pestaña.
     * Para que el reporte salga en una sola hoja del largo justo (ticket de 80 mm), el servlet pone
     * JRParameter.IS_IGNORE_PAGINATION = true en los parámetros.
     */
    public static void enviar(HttpServlet servlet, HttpServletResponse response, String plantilla, String archivo,
                              Map<String, Object> parametros, Collection<?> datos, boolean descargar) throws IOException {
        try {
            byte[] pdf = JasperExportManager.exportReportToPdf(
                    JasperFillManager.fillReport(compilada(plantilla), parametros, new JRBeanCollectionDataSource(datos)));
            response.setContentType("application/pdf");
            response.setHeader("Content-Disposition", (descargar ? "attachment" : "inline") + "; filename=\"" + archivo + "\"");
            response.setContentLength(pdf.length);
            response.getOutputStream().write(pdf);
        } catch (Exception e) {
            servlet.log("Error al generar el reporte " + plantilla, e);
            if (!response.isCommitted()) {
                response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                        "No se pudo generar el reporte. Revisa el registro de Tomcat.");
            }
        }
    }

    /** Plantilla compilada (compilar el JRXML es costoso: se hace la primera vez). */
    private static JasperReport compilada(String plantilla) throws Exception {
        JasperReport r = PLANTILLAS.get(plantilla);
        if (r == null) {
            try (InputStream in = ReportePdf.class.getResourceAsStream(plantilla)) {
                if (in == null) throw new IllegalStateException("No se encontró " + plantilla);
                r = JasperCompileManager.compileReport(in);
            }
            PLANTILLAS.put(plantilla, r);
        }
        return r;
    }

    /** Parámetros comunes de los reportes: EMPRESA, FECHA (de emisión) y USUARIO. */
    public static Map<String, Object> parametros(HttpServletRequest request) {
        Map<String, Object> p = new HashMap<>();
        p.put("EMPRESA", "Xport Fitness Gym");
        p.put("FECHA", LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
        p.put("USUARIO", usuario(request));
        // Formato de números igual en todos los reportes y servidores: 1,234.56 (como en las páginas)
        p.put(net.sf.jasperreports.engine.JRParameter.REPORT_LOCALE, java.util.Locale.US);
        return p;
    }

    /** Fecha yyyy-MM-dd del parámetro de la URL, o el valor por defecto si no viene o no es válida. */
    public static java.time.LocalDate fecha(HttpServletRequest request, String parametro, java.time.LocalDate defecto) {
        try {
            String v = request.getParameter(parametro);
            return v == null || v.isBlank() ? defecto : java.time.LocalDate.parse(v.trim());
        } catch (java.time.format.DateTimeParseException ex) {
            return defecto;
        }
    }

    /** Empresa del usuario que inició sesión; "01" si no tiene (igual que los beans). */
    public static String codEmp(HttpServletRequest request) {
        UsuarioDTO dto = usuarioDto(request);
        return dto != null && dto.getCodEmp() != null && !dto.getCodEmp().isBlank() ? dto.getCodEmp().trim() : "01";
    }

    private static String usuario(HttpServletRequest request) {
        UsuarioDTO dto = usuarioDto(request);
        if (dto != null && dto.getNombres() != null) {
            return (dto.getNombres() + " " + (dto.getApellidoPaterno() == null ? "" : dto.getApellidoPaterno())).trim();
        }
        HttpSession session = request.getSession(false);
        Object usuario = session == null ? null : session.getAttribute("usuario");
        return usuario != null ? usuario.toString() : null;
    }

    private static UsuarioDTO usuarioDto(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object u = session == null ? null : session.getAttribute("usuarioAutenticado");
        return u instanceof UsuarioDTO dto ? dto : null;
    }
}
