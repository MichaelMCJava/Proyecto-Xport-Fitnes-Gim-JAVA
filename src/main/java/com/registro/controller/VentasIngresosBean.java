package com.registro.controller;

import com.registro.dto.ConsultasVentasDTO;
import com.registro.facade.ConsultasVentasFACADE;
import jakarta.annotation.PostConstruct;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.time.LocalDate;
import java.util.List;

/**
 * VentasIngresos.xhtml: ventas por rango de fechas (ConsultasVentasFACADE.Consulta_VentasXDiasF ->
 * sp_Consulta_VentasXDias), con totales SubTotal / IGV / Total abajo. Los anulados no se suman.
 * Reporte PDF: ReporteVentasIngresosServlet.
 */
@Named("ventasIngresosBean")
@ViewScoped
public class VentasIngresosBean extends ConsultaRangoBean {
    private static final long serialVersionUID = 1L;

    @PostConstruct
    public void init() { consultar(); }

    @Override
    protected List<ConsultasVentasDTO> buscar(String codEmp, LocalDate desde, LocalDate hasta, String filtro) {
        return new ConsultasVentasFACADE().Consulta_VentasXDiasF(codEmp, desde, hasta, filtro);
    }

    @Override
    protected String reporte() { return "/reportes/ventas-ingresos.pdf"; }

    // Totales sin anulados
    public double getSubTotal() { return lista.stream().filter(d -> !esAnulado(d)).mapToDouble(ConsultasVentasDTO::getSubTotal).sum(); }
    public double getIgv() { return lista.stream().filter(d -> !esAnulado(d)).mapToDouble(ConsultasVentasDTO::getIGV).sum(); }
    public double getTotal() { return lista.stream().filter(d -> !esAnulado(d)).mapToDouble(ConsultasVentasDTO::getTotal).sum(); }
    public long getAnulados() { return lista.stream().filter(ConsultaRangoBean::esAnulado).count(); }
}
