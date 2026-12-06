package com.registro.report;

import com.registro.dto.CatalogoDTO;
import com.registro.facade.CatalogoFACADE;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Comparator;
import java.util.List;

/**
 * Lista de precios PDF de productos activos (botón Reporte de Productos.xhtml): precios y estado, sin stock ni valorizado.
 * Datos: CatalogoFACADE.ListaProductosActivos. Diseño: /reportes/productos-activos.jrxml.
 * Cada field del JRXML es una propiedad de CatalogoDTO (nombreProducto -> getNombreProducto()...).
 */
@WebServlet("/reportes/productos-activos.pdf")
public class ReporteProductosServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        List<CatalogoDTO> productos = new CatalogoFACADE().ListaProductosActivos(ReportePdf.codEmp(request));
        // El reporte agrupa por categoría: la lista debe ir ordenada por ese campo.
        productos.sort(Comparator.comparing((CatalogoDTO p) -> texto(p.getCategoria()))
                                 .thenComparing(p -> texto(p.getNombreProducto())));
        ReportePdf.enviar(this, response, "/reportes/productos-activos.jrxml", "lista_precios.pdf",
                ReportePdf.parametros(request), productos);
    }

    private static String texto(String s) {
        return s == null ? "" : s.trim().toUpperCase();
    }
}
