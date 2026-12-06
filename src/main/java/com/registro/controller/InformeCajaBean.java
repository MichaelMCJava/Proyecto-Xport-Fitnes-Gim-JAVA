package com.registro.controller;

import com.registro.dao.NegocioDAO;
import com.registro.dto.InformeCajaDTO;
import com.registro.dto.NegocioDTO;
import com.registro.dto.UsuarioDTO;
import com.registro.facade.InformeCajaFACADE;
import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Informe de Caja e Ingresos (Administración > Reportes e Informes), por rango de fechas.
 * Usa el diseño de "Plantilla Informe/informe-gym.html" con los datos reales del período elegido.
 *
 * Arriba, la grilla "Consulta de turnos por días" (como frm_ConsultaTurnosXDias de SisdataGimnasio):
 * todos los turnos de caja del rango (filtro por responsable o turno) y debajo los totales
 * Total Efectivo, Total Pago Virtual, Total Depósito y Total Tarjeta (suma de la grilla).
 *
 * Cálculos:
 *  - Vendido = membresías + productos (Detalle_Ventas de los comprobantes no anulados).
 *  - Cuentas por cobrar del día = saldo que quedó pendiente de las ventas al crédito de ese día.
 *  - Cobranzas = pagos recibidos ese día de deudas de días anteriores.
 *  - Total ingresos del día (recaudado) = vendido - cuentas por cobrar + cobranzas.
 *  - Efectividad de cobro = (vendido - cuentas por cobrar) / vendido.
 */
@Named("informeCajaBean")
@ViewScoped
public class InformeCajaBean implements Serializable {
    private static final long serialVersionUID = 1L;

    private static final Locale PE = Locale.forLanguageTag("es-PE");
    private static final DateTimeFormatter FECHA_LARGA = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", PE);
    private static final DateTimeFormatter FECHA_CORTA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private transient InformeCajaFACADE facade;

    /** Rango de la consulta: por defecto del 1 del mes a hoy (igual que frm_ConsultaTurnosXDias). */
    private LocalDate desde = LocalDate.now().withDayOfMonth(1);
    private LocalDate hasta = LocalDate.now();
    /** Buscar: responsable o turno (vacío = todos los turnos). */
    private String filtro = "";
    private LocalDateTime generado;
    private String generadoPor = "";
    private String sede = "Xport Fitness Gym";

    private List<InformeCajaDTO.Grupo> grupos = Collections.emptyList();
    private List<InformeCajaDTO.Comprobante> comprobantes = Collections.emptyList();
    private List<InformeCajaDTO.Turno> turnos = Collections.emptyList();
    private List<InformeCajaDTO.FormaPago> formasPago = Collections.emptyList();
    private List<Fila> movimientos = Collections.emptyList();

    private double membresias, productos, cuentasPorCobrar, cobranzas, gastos;
    private int ventasCredito, pagosCobranza, comprobantesValidos;
    private boolean consultado;

    /** Fila de "Desglose de movimientos del día". */
    public static class Fila implements Serializable {
        private static final long serialVersionUID = 1L;
        private final String codigo, concepto, categoria, estado;
        private final double monto;

        Fila(int n, String concepto, String categoria, double monto, String estado) {
            this.codigo = String.format("%02d", n);
            this.concepto = concepto;
            this.categoria = categoria;
            this.monto = monto;
            this.estado = estado;
        }

        public String getCodigo() { return codigo; }
        public String getConcepto() { return concepto; }
        public String getCategoria() { return categoria; }
        public double getMonto() { return monto; }
        public String getEstado() { return estado; }
        public boolean isPendiente() { return "PENDIENTE".equals(estado); }
    }

    private InformeCajaFACADE facade() {
        if (facade == null) facade = new InformeCajaFACADE();
        return facade;
    }

    @PostConstruct
    public void init() {
        UsuarioDTO u = MembresiaBean.usuarioEnSesion();
        if (u != null) generadoPor = CajaBean.nombreCompleto(u);
        try {
            String cod = MembresiaBean.codEmpSesion();
            for (NegocioDTO n : new NegocioDAO().listarNegocio()) {
                if (n.getCodigo_Emp() != null && n.getCodigo_Emp().trim().equals(cod)) {
                    String nombre = n.getRazonComercial() != null && !n.getRazonComercial().isBlank()
                            ? n.getRazonComercial() : n.getRazonSocial();
                    if (nombre != null && !nombre.isBlank()) sede = nombre.trim();
                    break;
                }
            }
        } catch (RuntimeException ex) {
            // el nombre de la sede es informativo
        }
        consultar();
    }

    /** Buscar [F5] (o al abrir la página: del 1 del mes a hoy). */
    public void consultar() {
        if (desde == null) desde = LocalDate.now().withDayOfMonth(1);
        if (hasta == null) hasta = LocalDate.now();
        // Mismas validaciones que Con_ConsultasN.ValidarRango del WinForm
        if (desde.isAfter(hasta)) {
            CajaBean.mensaje(FacesMessage.SEVERITY_WARN, "La fecha inicial no puede ser mayor que la final.");
            return;
        }
        if (java.time.temporal.ChronoUnit.DAYS.between(desde, hasta) > 3660) {
            CajaBean.mensaje(FacesMessage.SEVERITY_WARN, "El rango no puede pasar de 10 años.");
            return;
        }
        String codEmp = MembresiaBean.codEmpSesion();
        try {
            grupos = facade().VentasAgrupadasF(codEmp, desde, hasta);
            comprobantes = facade().ComprobantesF(codEmp, desde, hasta);
            turnos = facade().TurnosF(codEmp, desde, hasta, filtro);
            formasPago = facade().FormasPagoF(codEmp, desde, hasta);
            double[] cob = facade().CobrosDeudasAnterioresF(codEmp, desde, hasta);
            cobranzas = cob[0];
            pagosCobranza = (int) cob[1];
        } catch (RuntimeException ex) {
            CajaBean.mensaje(FacesMessage.SEVERITY_ERROR, ex.getMessage());
            grupos = Collections.emptyList();
            comprobantes = Collections.emptyList();
            turnos = Collections.emptyList();
            formasPago = Collections.emptyList();
            cobranzas = 0;
            pagosCobranza = 0;
        }
        calcular();
        generado = LocalDateTime.now();
        consultado = true;
    }

    private void calcular() {
        membresias = productos = cuentasPorCobrar = gastos = 0;
        ventasCredito = comprobantesValidos = 0;
        for (InformeCajaDTO.Grupo g : grupos) {
            if (g.isMembresia()) membresias += g.getMonto(); else productos += g.getMonto();
        }
        for (InformeCajaDTO.Comprobante c : comprobantes) {
            if (c.isAnulado()) continue;
            comprobantesValidos++;
            if (c.isPendiente()) {
                cuentasPorCobrar += c.getSaldo();
                ventasCredito++;
            }
        }
        for (InformeCajaDTO.Turno t : turnos) gastos += t.getGastos();

        List<Fila> filas = new ArrayList<>();
        int n = 1;
        for (InformeCajaDTO.Grupo g : grupos) {
            if (g.isMembresia()) {
                filas.add(new Fila(n++, g.getNombre() + " (" + cantidad(g.getCantidad()) + ")", "Membresías", g.getMonto(), "PAGADO"));
            }
        }
        for (InformeCajaDTO.Grupo g : grupos) {
            if (!g.isMembresia()) {
                filas.add(new Fila(n++, "VENTA DE PRODUCTOS: " + g.getNombre() + " (" + cantidad(g.getCantidad()) + " und.)",
                        "Ventas", g.getMonto(), "PAGADO"));
            }
        }
        if (cobranzas > 0) {
            filas.add(new Fila(n++, "COBRANZA DE DEUDAS ANTERIORES (" + pagosCobranza + (pagosCobranza == 1 ? " PAGO)" : " PAGOS)"),
                    "Cobranzas", cobranzas, "PAGADO"));
        }
        if (cuentasPorCobrar > 0) {
            filas.add(new Fila(n, "MENOS: SALDO PENDIENTE DE VENTAS AL CRÉDITO (" + ventasCredito
                    + (ventasCredito == 1 ? " VENTA)" : " VENTAS)"), "Cuentas x Cobrar", -cuentasPorCobrar, "PENDIENTE"));
        }
        movimientos = filas;
    }

    private static String cantidad(double c) {
        return c == Math.rint(c) ? String.valueOf((long) c) : String.format(Locale.US, "%.2f", c);
    }

    private static String soles(double v) {
        return "S/ " + String.format(Locale.US, "%,.2f", v);
    }

    // ---------------------------------------------------------
    // Valores calculados para la página
    // ---------------------------------------------------------

    // ---- Totales de la grilla de turnos (Total Efectivo, Pago Virtual, Depósito y Tarjeta) ----
    public double getTotalEfectivo() { return turnos.stream().mapToDouble(InformeCajaDTO.Turno::getEfectivo).sum(); }
    public double getTotalVirtual() { return turnos.stream().mapToDouble(InformeCajaDTO.Turno::getVirtual).sum(); }
    public double getTotalDeposito() { return turnos.stream().mapToDouble(InformeCajaDTO.Turno::getDeposito).sum(); }
    public double getTotalTarjeta() { return turnos.stream().mapToDouble(InformeCajaDTO.Turno::getTarjeta).sum(); }
    public double getTotalCredito() { return turnos.stream().mapToDouble(InformeCajaDTO.Turno::getCredito).sum(); }
    public double getTotalOtros() { return turnos.stream().mapToDouble(InformeCajaDTO.Turno::getOtros).sum(); }
    public double getTotalMontoInicial() { return turnos.stream().mapToDouble(InformeCajaDTO.Turno::getMontoInicial).sum(); }
    public double getTotalVentaTurnos() { return turnos.stream().mapToDouble(InformeCajaDTO.Turno::getVentaDia).sum(); }
    /** Cobrado en caja = efectivo + pago virtual + depósito + tarjeta (sin crédito). */
    public double getTotalCobradoTurnos() { return getTotalEfectivo() + getTotalVirtual() + getTotalDeposito() + getTotalTarjeta(); }

    /** Fecha de la fila de la grilla. */
    public String fechaTurno(InformeCajaDTO.Turno t) { return t.getFecha() == null ? "" : t.getFecha().format(FECHA_CORTA); }

    public double getVendido() { return membresias + productos; }
    public double getTotalIngresos() { return getVendido() - cuentasPorCobrar + cobranzas; }
    public double getIngresoNeto() { return getTotalIngresos() - gastos; }

    /** Cobrado / vendido, en %. */
    public double getEfectividad() {
        double v = getVendido();
        return v <= 0 ? 0 : Math.max(0, Math.min(100, (v - cuentasPorCobrar) * 100 / v));
    }

    public double getPorcMembresias() { return getVendido() <= 0 ? 0 : membresias * 100 / getVendido(); }
    public double getPorcProductos() { return getVendido() <= 0 ? 0 : productos * 100 / getVendido(); }

    public String getTendencia() {
        double e = getEfectividad();
        if (getVendido() <= 0) return "Sin ventas";
        return e >= 90 ? "Óptimo" : e >= 70 ? "Aceptable" : "Bajo";
    }

    /** SIN APERTURA / ABIERTA / CERRADA */
    public String getEstadoCaja() {
        if (turnos.isEmpty()) return "SIN APERTURA";
        for (InformeCajaDTO.Turno t : turnos) if (t.isAbierta()) return "ABIERTA";
        return "CERRADA";
    }

    public String getEstadoCajaDetalle() {
        switch (getEstadoCaja()) {
            case "SIN APERTURA": return "SIN APERTURA DE CAJA";
            case "ABIERTA": return "CAJA ABIERTA (TURNO EN CURSO)";
            default: return "CERRADA (" + turnos.size() + (turnos.size() == 1 ? " TURNO)" : " TURNOS)");
        }
    }

    public String getFormaPagoPredominante() {
        if (formasPago.isEmpty()) return "Sin pagos registrados";
        double total = 0;
        for (InformeCajaDTO.FormaPago f : formasPago) total += f.getMonto();
        InformeCajaDTO.FormaPago p = formasPago.get(0);
        String txt = p.getNombre() + (total > 0 ? String.format(Locale.US, " (%.1f%%)", p.getMonto() * 100 / total) : "");
        if (formasPago.size() > 1) txt += " y " + formasPago.get(1).getNombre();
        return txt;
    }

    /** "1 de noviembre de 2026 al 30 de noviembre de 2026" (o un solo día). */
    public String getFechaLarga() {
        return desde.equals(hasta) ? desde.format(FECHA_LARGA) : desde.format(FECHA_LARGA) + " al " + hasta.format(FECHA_LARGA);
    }
    /** "Del 01/11/2026 al 30/11/2026" (o "01/11/2026"). */
    public String getFechaCorta() {
        return desde.equals(hasta) ? desde.format(FECHA_CORTA) : "Del " + desde.format(FECHA_CORTA) + " al " + hasta.format(FECHA_CORTA);
    }
    public String getGeneradoTexto() {
        return generado == null ? "" : generado.format(DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mm a", Locale.US));
    }

    /** Observaciones y conclusiones generadas con los datos del día. */
    public List<String> getObservaciones() {
        List<String> obs = new ArrayList<>();
        if (getVendido() <= 0 && cobranzas <= 0) {
            obs.add("No se registraron ventas ni cobranzas en el período " + getFechaCorta() + ".");
        } else {
            obs.add("Se emitieron " + comprobantesValidos + (comprobantesValidos == 1 ? " comprobante" : " comprobantes")
                    + " por " + soles(getVendido()) + " (membresías " + soles(membresias) + ", productos " + soles(productos)
                    + "). La recaudación del período fue de " + soles(getTotalIngresos())
                    + String.format(Locale.US, ", con una efectividad de cobro del %.1f%%.", getEfectividad()));
        }
        if (cuentasPorCobrar > 0) {
            obs.add("Quedaron " + soles(cuentasPorCobrar) + " pendientes de cobro en " + ventasCredito
                    + (ventasCredito == 1 ? " venta al crédito." : " ventas al crédito."));
        }
        if (cobranzas > 0) {
            obs.add("Se cobraron " + soles(cobranzas) + " de deudas de ventas anteriores al período.");
        }
        if (gastos > 0) {
            obs.add("Los gastos del período suman " + soles(gastos) + "; el ingreso neto es de " + soles(getIngresoNeto()) + ".");
        }
        long anulados = comprobantes.stream().filter(InformeCajaDTO.Comprobante::isAnulado).count();
        if (anulados > 0) {
            obs.add(anulados + (anulados == 1 ? " comprobante anulado no se considera" : " comprobantes anulados no se consideran")
                    + " en los totales.");
        }
        if ("ABIERTA".equals(getEstadoCaja())) {
            obs.add("La caja sigue abierta: los montos pueden cambiar hasta el cierre del turno.");
        } else if ("SIN APERTURA".equals(getEstadoCaja()) && getVendido() > 0) {
            obs.add("Hay ventas registradas, pero no hay apertura de caja en el período.");
        }
        return obs;
    }

    // ---------------------------------------------------------
    // Getters / setters
    // ---------------------------------------------------------

    public LocalDate getDesde() { return desde; }
    public void setDesde(LocalDate desde) { this.desde = desde; }
    public LocalDate getHasta() { return hasta; }
    public void setHasta(LocalDate hasta) { this.hasta = hasta; }
    public String getFiltro() { return filtro; }
    public void setFiltro(String filtro) { this.filtro = filtro == null ? "" : filtro.trim(); }
    public String getHoy() { return LocalDate.now().toString(); }
    public String getGeneradoPor() { return generadoPor; }
    public String getSede() { return sede; }
    public boolean isConsultado() { return consultado; }

    public List<InformeCajaDTO.Comprobante> getComprobantes() { return comprobantes; }
    public List<InformeCajaDTO.Turno> getTurnos() { return turnos; }
    public List<InformeCajaDTO.FormaPago> getFormasPago() { return formasPago; }
    public List<Fila> getMovimientos() { return movimientos; }

    public double getMembresias() { return membresias; }
    public double getProductos() { return productos; }
    public double getCuentasPorCobrar() { return cuentasPorCobrar; }
    public double getCobranzas() { return cobranzas; }
    public double getGastos() { return gastos; }

    public String nombreTurno(String turno) { return CierreCajaBean.nombreTurno(turno) + " turno"; }
}
