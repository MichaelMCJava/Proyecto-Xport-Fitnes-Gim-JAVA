package com.registro.report;

import com.registro.controller.AlmacenBean;
import com.registro.dto.AlmacenDTO;
import com.registro.facade.AlmacenFACADE;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Reporte PDF de existencias (botón Reporte de Almacen.xhtml), mismo diseño que el de Productos.
 * Datos: AlmacenFACADE.ReporteExistenciasProductosF (sp_ReporteExistenciasProductos) con el mismo filtro
 * de la pantalla (AlmacenBean.filtrar): ?criterio=NOMBRE|CATEGORIA|MARCA &texto= &categoria= &marca= &estado=
 * y ?desc= (texto del filtro que se imprime). Diseño: /reportes/existencias-almacen.jrxml.
 */
@WebServlet("/reportes/existencias-almacen.pdf")
public class ReporteExistenciasServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        List<AlmacenDTO> datos = new AlmacenFACADE().ReporteExistenciasProductosF(ReportePdf.codEmp(request), "");
        List<AlmacenDTO> lista = AlmacenBean.filtrar(datos == null ? new ArrayList<>() : datos,
                request.getParameter("criterio"), request.getParameter("texto"),
                numero(request.getParameter("categoria")), numero(request.getParameter("marca")),
                request.getParameter("estado"));
        // Agrupado por categoría: ordenar por categoría y producto
        lista.sort(Comparator.comparing((AlmacenDTO a) -> texto(a.getCategoria()).toUpperCase())
                             .thenComparing(a -> texto(a.getProductos()).toUpperCase()));

        Map<String, Object> p = ReportePdf.parametros(request);
        String desc = texto(request.getParameter("desc"));
        p.put("FILTRO", desc.isEmpty() ? "Todos los productos" : desc);
        ReportePdf.enviar(this, response, "/reportes/existencias-almacen.jrxml", "existencias_almacen.pdf", p, lista);
    }

    private static int numero(String s) {
        try { return Integer.parseInt(texto(s)); } catch (NumberFormatException e) { return 0; }
    }

    private static String texto(String s) {
        return s == null ? "" : s.trim();
    }
}
