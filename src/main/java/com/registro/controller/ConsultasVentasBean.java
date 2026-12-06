package com.registro.controller;

import com.registro.dto.ConsultasVentasDTO;
import com.registro.facade.ConsultasVentasFACADE;
import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Ventas.xhtml (Ver Ventas e Ingresos): consultas de ventas, caja e ingresos.
 * Controlador -> ConsultasVentasFACADE -> ConsultasVentasDAO (sp_Consulta_*).
 * Cada consulta define sus columnas; la vista dibuja una sola tabla con las columnas de la consulta elegida.
 */
@Named("consultasVentasBean")
@ViewScoped
public class ConsultasVentasBean implements Serializable {
    private static final long serialVersionUID = 1L;

    // ------------------------------------------------------------------ consultas disponibles

    public enum Consulta {
        VENTAS_DIAS("Ventas por días",
                new String[]{"Fecha", "Hora", "Pedido", "Documento", "Comprobante", "Cliente", "Condición", "Forma de pago",
                    "Turno", "Vendedor", "SubTotal", "IGV", "Total", "Estado"},
                d -> new String[]{f(d.getFecha()), f(d.getHora()), s(d.getPedido()), s(d.getDocumento()), s(d.getComprobante()),
                    s(d.getCliente()), s(d.getCondicion()), s(d.getFormaPago()), s(d.getTurno()), s(d.getVendedor()),
                    m(d.getSubTotal()), m(d.getIGV()), m(d.getTotal()), s(d.getEstado())},
                ConsultasVentasDTO::getTotal, "Total vendido"),
        VENTAS_CAJERO("Ventas por cajero",
                new String[]{"Fecha", "Hora", "Pedido", "Documento", "Comprobante", "Cliente", "Condición", "Forma de pago",
                    "Turno", "Total", "Estado"},
                d -> new String[]{f(d.getFecha()), f(d.getHora()), s(d.getPedido()), s(d.getDocumento()), s(d.getComprobante()),
                    s(d.getCliente()), s(d.getCondicion()), s(d.getFormaPago()), s(d.getTurno()), m(d.getTotal()), s(d.getEstado())},
                ConsultasVentasDTO::getTotal, "Total vendido"),
        TURNOS("Turnos de caja por días",
                new String[]{"Nro", "Fecha", "Turno", "Apertura", "Cierre", "Responsable", "Monto inicial", "Venta del día",
                    "Contado", "Crédito", "Efectivo", "Depósito", "Cobros", "Gastos", "Efectivo actual", "Estado"},
                d -> new String[]{s(d.getPedido()), f(d.getFecha()), s(d.getTurno()), s(d.getApertura()), s(d.getCierre()),
                    s(d.getResponsable()), m(d.getMontoInicial()), m(d.getVentaDia()), s(d.getContado()), s(d.getCredito()),
                    m(d.getEfectivo()), m(d.getDeposito()), m(d.getCobros()), m(d.getGastos()), m(d.getEfectivoActual()),
                    s(d.getEstado())},
                ConsultasVentasDTO::getVentaDia, "Venta de los turnos"),
        MEMBRESIAS("Historial de membresías",
                new String[]{"Registro", "Pedido", "Documento", "Cliente", "Membresía", "Inicio", "Fin", "Estado"},
                d -> new String[]{s(d.getRegistro()), s(d.getPedido()), s(d.getDocumento()), s(d.getCliente()),
                    s(d.getMembresia()), f(d.getFechaInicio()), f(d.getFechaFin()), s(d.getEstado())},
                null, null),
        ASISTENCIAS("Historial de asistencias",
                // El DAO guarda estas columnas desplazadas en el DTO (Documento->pedido, Cliente->documento, ...).
                new String[]{"Fecha", "Hora", "Asistencia", "Documento", "Cliente", "Membresía", "Registro", "Inicio", "Fin"},
                d -> new String[]{f(d.getFecha()), f(d.getHora()), s(d.getRegistro()), s(d.getPedido()), s(d.getDocumento()),
                    s(d.getCliente()), s(d.getMembresia()), f(d.getFechaInicio()), f(d.getFechaFin())},
                null, null),
        VENTA_PRODUCTOS("Historial de venta de productos",
                new String[]{"Fecha", "Comprobante", "Cliente", "Código", "Producto", "Cantidad", "Precio", "Importe", "Estado"},
                d -> new String[]{f(d.getFecha()), s(d.getComprobante()), s(d.getCliente()), s(d.getCodigo()), s(d.getProducto()),
                    m(d.getCantidad()), m(d.getPrecio()), m(d.getImporte()), s(d.getEstado())},
                ConsultasVentasDTO::getImporte, "Importe vendido"),
        COMPRAS("Historial de compras de mercadería",
                new String[]{"Fecha", "Registro", "Proveedor", "Documento", "Código", "Producto", "Cantidad", "Precio costo", "Importe"},
                d -> new String[]{f(d.getFecha()), s(d.getRegistro()), s(d.getProveedor()), s(d.getDocumento()), s(d.getCodigo()),
                    s(d.getProducto()), m(d.getCantidad()), m(d.getPrecioCosto()), m(d.getImporte())},
                ConsultasVentasDTO::getImporte, "Importe comprado"),
        COBRANZAS("Historial de cobranzas a clientes",
                new String[]{"Fecha", "Cuenta", "Pago", "Documento", "Cliente", "Venta", "Deuda", "Cobrado", "Saldo", "Usuario", "Estado"},
                d -> new String[]{f(d.getFecha()), s(d.getCuenta()), s(d.getPago()), s(d.getDocumento()), s(d.getCliente()),
                    s(d.getComprobante()), m(d.getDeuda()), m(d.getCobrado()), m(d.getSaldo()), s(d.getUsuario()), s(d.getEstado())},
                ConsultasVentasDTO::getCobrado, "Total cobrado"),
        PAGOS("Historial de pagos a proveedores",
                new String[]{"Fecha", "Cuenta", "Pago", "RUC", "Proveedor", "Documento", "Deuda", "Pagado", "Saldo", "Usuario", "Estado"},
                d -> new String[]{f(d.getFecha()), s(d.getCuenta()), s(d.getPago()), s(d.getRuc()), s(d.getProveedor()),
                    s(d.getDocumento()), m(d.getDeuda()), m(d.getPagado()), m(d.getSaldo()), s(d.getUsuario()), s(d.getEstado())},
                ConsultasVentasDTO::getPagado, "Total pagado"),
        GASTOS("Historial de gastos diversos",
                new String[]{"Fecha", "Código", "Concepto", "Referencia", "Documento", "Detalle", "Importe", "Usuario"},
                d -> new String[]{f(d.getFecha()), s(d.getCodigo()), s(d.getConcepto()), s(d.getReferencia()), s(d.getDocumento()),
                    s(d.getDetalle()), m(d.getImporte()), s(d.getUsuario())},
                ConsultasVentasDTO::getImporte, "Total gastos");

        private final String etiqueta;
        private final String[] columnas;
        private final Function<ConsultasVentasDTO, String[]> celdas;
        private final Function<ConsultasVentasDTO, Double> monto;
        private final String etiquetaMonto;

        Consulta(String etiqueta, String[] columnas, Function<ConsultasVentasDTO, String[]> celdas,
                 Function<ConsultasVentasDTO, Double> monto, String etiquetaMonto) {
            this.etiqueta = etiqueta;
            this.columnas = columnas;
            this.celdas = celdas;
            this.monto = monto;
            this.etiquetaMonto = etiquetaMonto;
        }

        public String getCodigo() { return name(); }
        public String getEtiqueta() { return etiqueta; }
    }

    private static String s(String v) { return v == null || v.isBlank() ? "—" : v.trim(); }
    private static String f(Object v) { return v == null ? "—" : v.toString(); }
    private static String m(double v) { return String.format(java.util.Locale.US, "%,.2f", v); }

    // ------------------------------------------------------------------ estado

    private Consulta consulta = Consulta.VENTAS_DIAS;
    private LocalDate desde;
    private LocalDate hasta;
    private String filtro;

    private List<String> columnas = new ArrayList<>();
    private List<List<String>> filas = new ArrayList<>();
    private double totalMonto;
    private boolean consultado;

    @PostConstruct
    public void init() {
        hasta = LocalDate.now();
        desde = hasta.withDayOfMonth(1);
    }

    /**
     * viewAction de Ventas.xhtml: consulta al abrir la página (no en el postback). Se hace aquí y no en
     * @PostConstruct para que un error se vea en h:messages, que se dibuja antes que el resto del contenido.
     */
    public void cargar() {
        if (FacesContext.getCurrentInstance().isPostback()) return;
        consultar();
    }

    // ------------------------------------------------------------------ acciones

    public String consultar() {
        if (desde == null) desde = LocalDate.now().withDayOfMonth(1);
        if (hasta == null) hasta = LocalDate.now();
        if (desde.isAfter(hasta)) {
            mensaje(FacesMessage.SEVERITY_ERROR, "La fecha inicial no puede ser mayor que la fecha final.");
            return null;
        }
        String f = filtro == null ? "" : filtro.trim();
        List<ConsultasVentasDTO> datos;
        try {
            datos = ejecutar(f);
        } catch (RuntimeException ex) {
            ex.printStackTrace();
            filas = new ArrayList<>();
            totalMonto = 0;
            consultado = false;
            mensaje(FacesMessage.SEVERITY_ERROR, "No se pudo consultar \"" + consulta.etiqueta + "\".");
            return null;
        }

        columnas = List.of(consulta.columnas);
        filas = new ArrayList<>();
        totalMonto = 0;
        for (ConsultasVentasDTO d : datos) {
            filas.add(List.of(consulta.celdas.apply(d)));
            if (consulta.monto != null) totalMonto += consulta.monto.apply(d);
        }
        consultado = true;
        return null;
    }

    /** Limpiar: vuelve al rango del mes actual, borra el filtro y consulta de nuevo (la consulta elegida se conserva). */
    public String limpiar() {
        hasta = LocalDate.now();
        desde = hasta.withDayOfMonth(1);
        filtro = null;
        return consultar();
    }

    private List<ConsultasVentasDTO> ejecutar(String f) {
        ConsultasVentasFACADE fa = new ConsultasVentasFACADE();
        String emp = MembresiaBean.codEmpSesion();
        switch (consulta) {
            case VENTAS_CAJERO: return fa.Consulta_VentasXCajeroF(emp, desde, hasta, f);
            case TURNOS: return fa.Consulta_TurnosXDiasF(emp, desde, hasta, f);
            case MEMBRESIAS: return fa.Consulta_HistorialMembresiasF(emp, desde, hasta, f);
            case ASISTENCIAS: return fa.Consulta_HistorialAsistenciasF(emp, desde, hasta, f);
            case VENTA_PRODUCTOS: return fa.Consulta_HistorialVentaProductosF(emp, desde, hasta, f);
            case COMPRAS: return fa.Consulta_HistorialComprasMercaderiaF(emp, desde, hasta, f);
            case COBRANZAS: return fa.Consulta_HistorialCobranzasClientesF(emp, desde, hasta, f);
            case PAGOS: return fa.Consulta_HistorialPagosProveedoresF(emp, desde, hasta, f);
            case GASTOS: return fa.Consulta_HistorialGastosDiversosF(emp, desde, hasta, f);
            default: return fa.Consulta_VentasXDiasF(emp, desde, hasta, f);
        }
    }

    private static void mensaje(FacesMessage.Severity sev, String texto) {
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(sev, texto, null));
    }

    // ------------------------------------------------------------------ getters / setters

    public Consulta[] getOpciones() { return Consulta.values(); }
    public String getConsulta() { return consulta.name(); }
    public void setConsulta(String codigo) {
        try { consulta = Consulta.valueOf(codigo); } catch (RuntimeException ex) { consulta = Consulta.VENTAS_DIAS; }
    }
    public String getTituloConsulta() { return consulta.etiqueta; }

    /**
     * Reporte PDF de la consulta elegida, con el mismo rango y búsqueda (null si la consulta no tiene reporte):
     * Ventas por días -> ReporteVentasIngresosServlet; Historial de cobranzas -> ReporteCobranzasServlet.
     */
    public String getUrlReporte() {
        String ruta = switch (consulta) {
            case VENTAS_DIAS -> "/reportes/ventas-ingresos.pdf";
            case COBRANZAS -> "/reportes/cuentas-cobrar.pdf";
            default -> null;
        };
        if (ruta == null || desde == null || hasta == null) return null;
        return FacesContext.getCurrentInstance().getExternalContext().getRequestContextPath() + ruta
                + "?desde=" + desde + "&hasta=" + hasta + "&filtro="
                + java.net.URLEncoder.encode(filtro == null ? "" : filtro.trim(), java.nio.charset.StandardCharsets.UTF_8);
    }

    public LocalDate getDesde() { return desde; }
    public void setDesde(LocalDate desde) { this.desde = desde; }
    public LocalDate getHasta() { return hasta; }
    public void setHasta(LocalDate hasta) { this.hasta = hasta; }
    public String getHoy() { return LocalDate.now().toString(); }
    public String getFiltro() { return filtro; }
    public void setFiltro(String filtro) { this.filtro = filtro; }

    public List<String> getColumnas() { return columnas; }
    public List<List<String>> getFilas() { return filas; }
    public int getTotalFilas() { return filas.size(); }
    public boolean isConsultado() { return consultado; }
    public boolean isConMonto() { return consulta.monto != null; }
    public String getEtiquetaMonto() { return consulta.etiquetaMonto; }
    public String getTotalMonto() { return m(totalMonto); }
}
