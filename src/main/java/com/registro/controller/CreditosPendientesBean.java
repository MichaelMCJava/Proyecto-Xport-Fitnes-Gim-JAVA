package com.registro.controller;

import com.registro.dto.CreditosPendientesDTO;
import com.registro.facade.CreditosPendientesFACADE;
import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * CreditosPendientes.xhtml - Administración > Cuentas por Cobrar > Ver Créditos Pendientes.
 * Versión web (solo consulta) del WinForm frm_CuentasPorCobrar (lógica en CuentasPantalla.cs):
 *  - Búsqueda: Estado (Pendientes / Canceladas / Todas), Buscar (cliente, código, N° de cuenta, registro o
 *    documento), "Emitidas del ... al ..." (opcional) y Buscar [F5].
 *  - Grilla: N°, Cód. cliente, Cliente, Documento, N° registro, Emisión, Vence, Monto, Cobrado, Saldo, Mora, Estado.
 *    Vencidas en rojo; canceladas en gris.
 *  - Al elegir una cuenta: Cuenta / Vence / Mora / Saldo y las pestañas "Cobros realizados" y
 *    "Productos de la venta".
 *  - Abajo: TOTAL / COBRADO / SALDO y "N cuentas · M con saldo" (sin sumar anuladas, igual que CuentasPantalla.Totales).
 *  - Reporte [F4]: ReporteCreditosPendientesServlet (/reportes/creditos-pendientes.pdf) con los mismos filtros.
 * Registrar o eliminar cobros queda para "Actualizar Créditos".
 */
@Named("creditosPendientesBean")
@ViewScoped
public class CreditosPendientesBean implements Serializable {
    private static final long serialVersionUID = 1L;

    static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private transient CreditosPendientesFACADE facade;

    // Búsqueda (como frm_CuentasPorCobrar: Pendientes por defecto, fechas del 1 del mes a hoy, sin marcar)
    private String estado = CreditosPendientesDTO.ADEUDA;
    private String filtro = "";
    private boolean porFecha;
    private LocalDate desde = LocalDate.now().withDayOfMonth(1);
    private LocalDate hasta = LocalDate.now();

    private List<CreditosPendientesDTO> lista = new ArrayList<>();
    private String numeroSel;                       // cuenta elegida en la grilla
    private List<CreditosPendientesDTO.Pago> pagos = new ArrayList<>();
    private List<CreditosPendientesDTO.Producto> productos = new ArrayList<>();

    private CreditosPendientesFACADE facade() {
        if (facade == null) facade = new CreditosPendientesFACADE();
        return facade;
    }

    @PostConstruct
    public void init() { consultar(); }

    /** Buscar [F5], cambio de Estado y al abrir la página. Vuelve a elegir la misma cuenta si sigue en la lista. */
    public void consultar() {
        String error = validar(porFecha, desde, hasta);
        if (error != null) {
            mensaje(FacesMessage.SEVERITY_WARN, error);
            return;
        }
        try {
            List<CreditosPendientesDTO> datos = facade().Lista_CtasXCobrarF(MembresiaBean.codEmpSesion(),
                    estado, filtro, porFecha, desde, hasta);
            lista = datos == null ? new ArrayList<>() : datos;
        } catch (RuntimeException ex) {
            lista = new ArrayList<>();
            mensaje(FacesMessage.SEVERITY_ERROR, "No se pudo consultar. " + ex.getMessage());
        }
        if (getSeleccionada() == null) numeroSel = lista.isEmpty() ? null : lista.get(0).getNumero();
        seleccionar(numeroSel);
    }

    /** Clic en una fila de la grilla: carga sus cobros y los productos de la venta. */
    public void seleccionar(String numero) {
        numeroSel = numero;
        pagos = new ArrayList<>();
        productos = new ArrayList<>();
        CreditosPendientesDTO c = getSeleccionada();
        if (c == null) return;
        try {
            pagos = facade().Pagos_CtasXCobrarF(MembresiaBean.codEmpSesion(), c.getNumero());
            productos = facade().Productos_CtasXCobrarF(c.getRegistro());
        } catch (RuntimeException ex) {
            mensaje(FacesMessage.SEVERITY_ERROR, ex.getMessage());
        }
    }

    /** Mismas reglas que CuentasPantalla.Buscar del WinForm (también las usa el servlet del reporte). */
    public static String validar(boolean porFecha, LocalDate desde, LocalDate hasta) {
        if (!porFecha) return null;
        if (desde == null || hasta == null) return "Indique las fechas de emisión.";
        if (desde.isAfter(hasta)) return "La fecha inicial no puede ser mayor a la final.";
        return null;
    }

    /** Texto del estado para la pantalla y el reporte. */
    public static String nombreEstado(String estado) {
        if (CreditosPendientesDTO.ADEUDA.equals(estado)) return "Pendientes";
        if (CreditosPendientesDTO.CANCELADO.equals(estado)) return "Canceladas";
        return "Todas";
    }

    /** {total, cobrado, saldo, con saldo} sin anuladas (CuentasPantalla.Totales). La usa también el reporte. */
    public static double[] totales(List<CreditosPendientesDTO> cuentas) {
        double total = 0, cobrado = 0, saldo = 0;
        int pendientes = 0;
        for (CreditosPendientesDTO c : cuentas) {
            if (c.isAnulada()) continue;
            total += c.getMonto();
            cobrado += c.getPagado();
            saldo += c.getSaldo();
            if (c.getSaldo() > 0) pendientes++;
        }
        return new double[] { total, cobrado, saldo, pendientes };
    }

    private static void mensaje(FacesMessage.Severity tipo, String texto) {
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(tipo, texto, null));
    }

    // ---------------------------------------------------------------- vista

    public CreditosPendientesDTO getSeleccionada() {
        if (numeroSel == null) return null;
        for (CreditosPendientesDTO c : lista) if (numeroSel.equals(c.getNumero())) return c;
        return null;
    }

    public boolean seleccionada(CreditosPendientesDTO c) { return c != null && c.getNumero().equals(numeroSel); }

    /** "2 días", "1 día" o "-" (etiqueta Mora del WinForm). */
    public String mora(CreditosPendientesDTO c) {
        if (c == null || c.getDiasMora() <= 0) return "-";
        return c.getDiasMora() + (c.getDiasMora() == 1 ? " día" : " días");
    }

    /** "Sin cuentas" / "3 cuentas  ·  2 con saldo" (lblResumen del WinForm). */
    public String getResumen() {
        if (lista.isEmpty()) return "Sin cuentas";
        int con = (int) totales(lista)[3];
        return lista.size() + (lista.size() == 1 ? " cuenta" : " cuentas") + (con > 0 ? "  ·  " + con + " con saldo" : "");
    }

    /** Subtítulo de la grilla: estado, rango de emisión y búsqueda. */
    public String getDescripcionFiltro() {
        StringBuilder s = new StringBuilder(nombreEstado(estado));
        if (porFecha) s.append("  ·  Emitidas del ").append(desde.format(FECHA)).append(" al ").append(hasta.format(FECHA));
        if (filtro != null && !filtro.isEmpty()) s.append("  ·  \"").append(filtro).append('"');
        return s.toString();
    }

    /** Reporte PDF con los mismos filtros (otra pestaña). */
    public String getUrlReporte() {
        return FacesContext.getCurrentInstance().getExternalContext().getRequestContextPath()
                + "/reportes/creditos-pendientes.pdf?estado=" + estado
                + "&porFecha=" + (porFecha ? 1 : 0) + "&desde=" + desde + "&hasta=" + hasta
                + "&filtro=" + URLEncoder.encode(filtro == null ? "" : filtro, StandardCharsets.UTF_8);
    }

    public double getTotal() { return totales(lista)[0]; }
    public double getCobrado() { return totales(lista)[1]; }
    public double getSaldo() { return totales(lista)[2]; }
    public String fecha(LocalDate f) { return f == null ? "" : f.format(FECHA); }
    public String getHoy() { return LocalDate.now().toString(); }

    public String getEstado() { return estado; }
    public void setEstado(String estado) {
        this.estado = CreditosPendientesDTO.ADEUDA.equals(estado) || CreditosPendientesDTO.CANCELADO.equals(estado) ? estado : "";
    }
    public String getFiltro() { return filtro; }
    public void setFiltro(String filtro) { this.filtro = filtro == null ? "" : filtro.trim(); }
    public boolean isPorFecha() { return porFecha; }
    public void setPorFecha(boolean porFecha) { this.porFecha = porFecha; }
    public LocalDate getDesde() { return desde; }
    public void setDesde(LocalDate desde) { this.desde = desde; }
    public LocalDate getHasta() { return hasta; }
    public void setHasta(LocalDate hasta) { this.hasta = hasta; }
    public List<CreditosPendientesDTO> getLista() { return lista; }
    public List<CreditosPendientesDTO.Pago> getPagos() { return pagos; }
    public List<CreditosPendientesDTO.Producto> getProductos() { return productos; }
    public String getNumeroSel() { return numeroSel; }
    public void setNumeroSel(String numeroSel) { this.numeroSel = numeroSel; }
}
