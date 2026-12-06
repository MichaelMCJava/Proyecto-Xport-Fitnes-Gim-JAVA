package com.registro.controller;

import com.registro.dto.ConsultasVentasDTO;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import java.io.Serializable;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Base de las consultas por rango de fechas (VentasIngresos.xhtml, CuentasXCobrar.xhtml), igual que los
 * formularios frm_Consulta* del WinForm: Desde (1 del mes), Hasta (hoy), Buscar (texto) y Buscar [F5].
 * Cada página solo define qué consulta ejecutar (buscar) y la dirección de su reporte PDF (reporte).
 */
public abstract class ConsultaRangoBean implements Serializable {
    private static final long serialVersionUID = 1L;

    static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private LocalDate desde = LocalDate.now().withDayOfMonth(1);
    private LocalDate hasta = LocalDate.now();
    private String filtro = "";
    protected List<ConsultasVentasDTO> lista = new ArrayList<>();

    /** Consulta de la página (ConsultasVentasFACADE). */
    protected abstract List<ConsultasVentasDTO> buscar(String codEmp, LocalDate desde, LocalDate hasta, String filtro);

    /** Ruta del servlet del reporte PDF, por ejemplo "/reportes/ventas-ingresos.pdf". */
    protected abstract String reporte();

    /** Buscar [F5] (y al abrir la página). */
    public void consultar() {
        String error = validarRango(desde, hasta);
        if (error != null) {
            FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_WARN, error, null));
            return;
        }
        try {
            List<ConsultasVentasDTO> datos = buscar(MembresiaBean.codEmpSesion(), desde, hasta, filtro);
            lista = datos == null ? new ArrayList<>() : datos;
        } catch (RuntimeException ex) {
            lista = new ArrayList<>();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "No se pudo consultar. " + ex.getMessage(), null));
        }
    }

    /** Mismas reglas que Con_ConsultasN.ValidarRango del WinForm (también las usa el servlet del reporte). */
    public static String validarRango(LocalDate desde, LocalDate hasta) {
        if (desde == null || hasta == null) return "Indique las fechas Desde y Hasta.";
        if (desde.isAfter(hasta)) return "La fecha inicial no puede ser mayor que la final.";
        if (ChronoUnit.DAYS.between(desde, hasta) > 3660) return "El rango no puede pasar de 10 años.";
        return null;
    }

    /** Los comprobantes anulados se muestran en rojo y no se suman (Con_ConsultasN.EsAnulado). */
    public static boolean esAnulado(ConsultasVentasDTO d) {
        return d.getEstado() != null && d.getEstado().trim().toUpperCase().startsWith("ANUL");
    }

    /** "Del 01/11/2026 al 30/11/2026". */
    public String getPeriodo() { return "Del " + desde.format(FECHA) + " al " + hasta.format(FECHA); }

    /** Reporte PDF con el mismo rango y búsqueda de la grilla (se abre en otra pestaña). */
    public String getUrlReporte() {
        return FacesContext.getCurrentInstance().getExternalContext().getRequestContextPath() + reporte()
                + "?desde=" + desde + "&hasta=" + hasta
                + "&filtro=" + URLEncoder.encode(filtro == null ? "" : filtro, StandardCharsets.UTF_8);
    }

    public LocalDate getDesde() { return desde; }
    public void setDesde(LocalDate desde) { this.desde = desde; }
    public LocalDate getHasta() { return hasta; }
    public void setHasta(LocalDate hasta) { this.hasta = hasta; }
    public String getFiltro() { return filtro; }
    public void setFiltro(String filtro) { this.filtro = filtro == null ? "" : filtro.trim(); }
    public String getHoy() { return LocalDate.now().toString(); }
    public List<ConsultasVentasDTO> getLista() { return lista; }
    public int getTotalRegistros() { return lista.size(); }
    public String fecha(LocalDate f) { return f == null ? "" : f.format(FECHA); }
    public boolean anulado(ConsultasVentasDTO d) { return esAnulado(d); }
}
