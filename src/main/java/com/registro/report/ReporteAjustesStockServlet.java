package com.registro.report;

import com.registro.dto.AlmacenDTO;
import com.registro.facade.AlmacenFACADE;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Reporte PDF de ajustes de stock por inventario (botón Reporte de ActualizarStockInventario.xhtml).
 * Datos: AlmacenFACADE.ListaInventarioAjustesStockF (sp_ListaInventarioAjustesStock) de la fecha ?fecha=yyyy-MM-dd
 * (hoy si no viene). Diseño sencillo en blanco: /reportes/ajustes-stock.jrxml.
 */
@WebServlet("/reportes/ajustes-stock.pdf")
public class ReporteAjustesStockServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        LocalDate fecha;
        try {
            fecha = LocalDate.parse(request.getParameter("fecha"));
        } catch (DateTimeParseException | NullPointerException e) {
            fecha = LocalDate.now();
        }
        List<AlmacenDTO> datos = new AlmacenFACADE().ListaInventarioAjustesStockF(ReportePdf.codEmp(request), fecha.atStartOfDay());

        Map<String, Object> p = ReportePdf.parametros(request);
        p.put("FECHA_INV", fecha.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        ReportePdf.enviar(this, response, "/reportes/ajustes-stock.jrxml", "ajustes_stock_" + fecha + ".pdf", p,
                datos == null ? new ArrayList<>() : datos);
    }
}
