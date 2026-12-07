package com.registro.controller;

import com.registro.dto.CajaDTO;
import com.registro.dto.UsuarioDTO;
import com.registro.facade.CajaFACADE;
import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Registrar Cierre de Caja: igual que frm_RegistrarCierreCaja de SisdataGimnasio.
 * Carga la caja abierta, trae los montos del turno (cada casilla), calcula caja parcial y efectivo
 * actual, y cierra el turno (EstadoCaja = 'C') con sp_UpdateAperturaCierreCaja. Luego muestra el ticket.
 */
@Named("cierreCajaBean")
@ViewScoped
public class CierreCajaBean implements Serializable {
    private static final long serialVersionUID = 1L;

    private transient CajaFACADE facade;

    private CajaDTO caja;          // caja abierta (dtot.Rows[0])
    private int codResp;
    private String nombreResp = "";

    private LocalDate fechaTurno;                // dateFechaReg
    private boolean historialCierres;            // checkCierres
    private LocalDate fechaTurno2;               // dateFechaReg2

    // Casillas
    private boolean chkVentaDia, chkContado, chkCredito, chkEfectivo, chkDeposito, chkGastos, chkCobros;

    // Montos
    private double cajaInicial, ventaDia, ventaContado, ventaCredito, ventaEfectivo, ventaDeposito, gastos, cobros;
    private double cajaParcial, efectivoActual;

    // Campos nuevos de AperturaCierreCaja (informativos: no cambian el cálculo de caja parcial)
    private boolean chkVirtual, chkTarjeta, chkTarjetaCom, chkNotaCred, chkAnulada;
    private double pagoVirtual, ventaTarjeta, ventaTarjetaCom, ventaNotaCred, ventaAnulada;
    private int totDctosAnul;

    private boolean calculado;                   // btnCerrarCaja.Enabled
    private boolean cerrado;
    /** Proceso al que se quería entrar cuando se pidió cerrar el turno del día anterior (o null). */
    private String destino;
    private int idCierreImpreso = -1;
    private CajaDTO ticket;

    private CajaFACADE facade() {
        if (facade == null) facade = new CajaFACADE();
        return facade;
    }

    private static String codEmp() { return MembresiaBean.codEmpSesion(); }

    /** frm_RegistarCierreCaja_Load -> ListaDetalleTurno */
    @PostConstruct
    public void init() {
        UsuarioDTO u = MembresiaBean.usuarioEnSesion();
        if (u != null) {
            codResp = u.getPersonal_ID();
            nombreResp = CajaBean.nombreCompleto(u);
        }
        try {
            caja = facade().CajaAbiertaF(codEmp());
            if (caja == null) {
                CajaBean.mensaje(FacesMessage.SEVERITY_WARN, "No hay una caja abierta. Genere primero la apertura de caja.");
                return;
            }
            fechaTurno = caja.getFechaTurno() != null ? caja.getFechaTurno().toLocalDate() : LocalDate.now();
            fechaTurno2 = fechaTurno;
            cajaInicial = caja.getMontoInicial();

            // Llegó desde CajaAbiertaFilter: la caja abierta es de un día anterior y hay que cerrarla
            // antes de entrar al proceso (?destino=...). El destino se guarda para continuar al cerrar.
            destino = CajaBean.destinoValido(FacesContext.getCurrentInstance().getExternalContext()
                    .getRequestParameterMap().get("destino"));
            if (destino != null && fechaTurno.isBefore(LocalDate.now())) {
                CajaBean.mensaje(FacesMessage.SEVERITY_WARN, "Hay un turno de caja abierto del "
                        + fechaTurno.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                        + " (turno " + nombreTurno(caja.getTurno()) + "). Ciérrelo para poder ingresar a "
                        + CajaBean.nombreProceso(destino) + ".");
            }
        } catch (RuntimeException ex) {
            CajaBean.mensaje(FacesMessage.SEVERITY_ERROR, ex.getMessage());
        }
    }

    /** checkCierres ? dateFechaReg2 : dateFechaReg */
    private LocalDateTime fechaConsulta() {
        LocalDate f = historialCierres && fechaTurno2 != null ? fechaTurno2 : fechaTurno;
        return (f != null ? f : LocalDate.now()).atStartOfDay();
    }

    private String turno() { return caja == null ? "" : caja.getTurno(); }
    private int idApertura() { return caja == null ? 0 : caja.getidAperturaCierre(); }

    // ---------------------------------------------------------
    // Casillas: al marcar trae el monto, al desmarcar 0.00 (checkXxx_CheckedChanged)
    // ---------------------------------------------------------

    // Venta global, contado (pagado), crédito (CtasXCobrar, NroRegistro = Pedido_ID), efectivo y depósito:
    // CajaDAO.MontosVentaTurno. Así una venta mixta (parte pagada + parte a crédito) cuadra en caja.
    public void cambioVentaDia()  { ventaDia      = chkVentaDia  ? montosVenta().getVentaDia() : 0; invalidar(); }
    public void cambioContado()   { ventaContado  = chkContado   ? montosVenta().getVentaContado() : 0; invalidar(); }
    public void cambioCredito()   { ventaCredito  = chkCredito   ? montosVenta().getVentaCredito() : 0; invalidar(); }
    public void cambioEfectivo()  { ventaEfectivo = chkEfectivo  ? montosVenta().getVentaEfectivo() : 0; invalidar(); }
    public void cambioDeposito()  { ventaDeposito = chkDeposito  ? montosVenta().getVentaDeposito() : 0; invalidar(); }

    private CajaDTO montosVenta() {
        return facade().MontosVentaTurnoF(codEmp(), fechaConsulta(), turno());
    }
    public void cambioGastos()    { gastos        = chkGastos    ? facade().ListaGastosDiaXTurnoF(codEmp(), fechaConsulta(), idApertura()).getMonto() : 0; invalidar(); }
    public void cambioCobros()    { cobros        = chkCobros    ? facade().ListaCobrosDiaXTurnoF(codEmp(), fechaConsulta(), idApertura()).getMonto() : 0; invalidar(); }

    /** Al cambiar "Historial de cierres" o su fecha: vuelve a traer los montos marcados. */
    public void refrescar() {
        if (caja == null || cerrado) return;
        try {
            cambioVentaDia(); cambioContado(); cambioCredito(); cambioEfectivo();
            cambioDeposito(); cambioGastos(); cambioCobros();
            cargarComplementarios();
        } catch (RuntimeException ex) {
            CajaBean.mensaje(FacesMessage.SEVERITY_ERROR, ex.getMessage());
        }
    }

    // Casillas de los campos nuevos (cuadro Forma de pago): al marcar trae el monto, al desmarcar 0.00
    public void cambioVirtual()    { cargarComplementarios(); invalidar(); }
    public void cambioTarjeta()    { cargarComplementarios(); invalidar(); }
    public void cambioTarjetaCom() { cargarComplementarios(); invalidar(); }
    public void cambioNotaCred()   { cargarComplementarios(); invalidar(); }
    public void cambioAnulada()    { cargarComplementarios(); invalidar(); }

    /**
     * Virtual, tarjeta (con y sin comisión), nota de crédito y anulados del turno
     * (CajaDAO.MontosComplementariosXTurno). Solo toma los montos de las casillas marcadas.
     */
    private void cargarComplementarios() {
        boolean alguna = chkVirtual || chkTarjeta || chkTarjetaCom || chkNotaCred || chkAnulada;
        CajaDTO m = alguna ? facade().MontosComplementariosXTurnoF(codEmp(), fechaConsulta(), turno()) : new CajaDTO();
        pagoVirtual     = chkVirtual    ? m.getPagoVirtual()     : 0;
        ventaTarjeta    = chkTarjeta    ? m.getVentaTarjeta()    : 0;
        ventaTarjetaCom = chkTarjetaCom ? m.getVentaTarjetaCom() : 0;
        ventaNotaCred   = chkNotaCred   ? m.getVentaNotaCred()   : 0;
        ventaAnulada    = chkAnulada    ? m.getVentaAnulada()    : 0;
        totDctosAnul    = chkAnulada    ? m.getTotDctosAnul()    : 0;
    }

    /** Si cambian los montos hay que volver a calcular antes de cerrar. */
    private void invalidar() { calculado = false; }

    /** btnactivar_Click */
    public void activarTodos() {
        if (caja == null || cerrado) return;
        chkVentaDia = chkContado = chkCredito = chkEfectivo = chkDeposito = chkGastos = chkCobros = true;
        chkVirtual = chkTarjeta = chkTarjetaCom = chkNotaCred = chkAnulada = true;
        refrescar();
    }

    /** btndesactivar_Click */
    public void desactivarTodos() {
        if (cerrado) return;
        chkVentaDia = chkContado = chkCredito = chkEfectivo = chkDeposito = chkGastos = chkCobros = false;
        ventaDia = ventaContado = ventaCredito = ventaEfectivo = ventaDeposito = gastos = cobros = 0;
        chkVirtual = chkTarjeta = chkTarjetaCom = chkNotaCred = chkAnulada = false;
        pagoVirtual = ventaTarjeta = ventaTarjetaCom = ventaNotaCred = ventaAnulada = 0;
        totDctosAnul = 0;
        cajaParcial = efectivoActual = 0;
        calculado = false;
    }

    /** CALCULAR habilitado cuando al menos una casilla está marcada (btncalcular.Enabled). */
    public boolean isPuedeCalcular() {
        return caja != null && !cerrado && (chkVentaDia || chkContado || chkCredito || chkEfectivo || chkDeposito || chkGastos || chkCobros
                || chkVirtual || chkTarjeta || chkTarjetaCom || chkNotaCred || chkAnulada);
    }

    /** btncalcular_Click */
    public void calcular() {
        if (!isPuedeCalcular()) return;
        double result1 = cajaInicial + ventaDia + cobros;
        cajaParcial = result1 - ventaCredito - ventaDeposito - gastos;
        efectivoActual = cajaParcial - cajaInicial;
        calculado = true;
    }

    /** btnCerrarCaja_Click (la confirmación se pide en la página). */
    public void cerrarCaja() {
        if (caja == null || cerrado || !calculado) return;
        // Un solo usuario a la vez (BloqueoProcesoFilter): si mientras tanto otra sesión tomó el
        // proceso, no se graba para no cerrar el turno dos veces.
        if (!tieneElProceso()) {
            CajaBean.mensaje(FacesMessage.SEVERITY_ERROR, "Otro usuario está registrando el cierre de caja en este momento."
                    + " No se grabó nada para evitar un cierre duplicado.");
            return;
        }
        try {
            CajaDTO a = new CajaDTO();
            a.setidAperturaCierre(caja.getidAperturaCierre());
            a.setFechaTurno(fechaConsulta());
            a.setFechaCaja(LocalDate.now().atStartOfDay());
            a.setCodResp(codResp);
            a.setMontoInicial(cajaInicial);
            a.setVentaDia(ventaDia);
            a.setVentaContado(ventaContado);
            a.setVentaCredito(ventaCredito);
            a.setVentaEfectivo(ventaEfectivo);
            a.setVentaDeposito(ventaDeposito);
            a.setTotalPagos(cobros);
            a.setTotalGastos(gastos);
            a.setTotalIngEfectivo(cajaParcial);
            a.setHoraCierre(LocalDateTime.now().format(CajaBean.HORA));
            a.setEstadoCaja("C");
            a.setEfectivoActual(efectivoActual);
            a.setTurno(turno());
            a.setCodEmp(codEmp());
            a.setUsuarioMod(codResp);
            a.setVentaNotaCred(ventaNotaCred);
            a.setVentaAnulada(ventaAnulada);
            a.setTotDctosAnul(totDctosAnul);
            a.setPagoVirtual(pagoVirtual);
            a.setVentaTarjeta(ventaTarjeta);
            a.setVentaTarjetaCom(ventaTarjetaCom);

            if (!facade().UpdateAperturaCierreCajaF(a)) {
                CajaBean.mensaje(FacesMessage.SEVERITY_ERROR, "No se pudo cerrar la caja.");
                return;
            }
            cerrado = true;
            idCierreImpreso = caja.getidAperturaCierre();
            CajaBean.mensaje(FacesMessage.SEVERITY_INFO, "Se cerró la Caja y Turno correctamente.");
            reporte();
        } catch (RuntimeException ex) {
            CajaBean.mensaje(FacesMessage.SEVERITY_ERROR, ex.getMessage());
        }
    }

    /**
     * Renueva (o recupera si quedó libre) el bloqueo de "cierre-caja" para esta sesión y esta pestaña.
     * La pestaña llega en el campo oculto "bloqueoTab" que llena js/bloqueo-proceso.js.
     */
    private boolean tieneElProceso() {
        UsuarioDTO u = MembresiaBean.usuarioEnSesion();
        jakarta.faces.context.ExternalContext ec = FacesContext.getCurrentInstance().getExternalContext();
        String sesion = ec.getSessionId(false);
        if (u == null || sesion == null) return false;
        String tab = ec.getRequestParameterMap().get("bloqueoTab");
        return com.registro.config.BloqueoProcesos.tomar(com.registro.config.BloqueoProcesos.clave("cierre-caja", codEmp()),
                sesion, tab, BloqueoProcesoFilter.nombre(u)) == null;
    }

    /** btnReporte_Click: ticket de cierre (sp_Reporte_TicketCierreCaja). */
    public void reporte() {
        if (idCierreImpreso < 0) return;
        try {
            List<CajaDTO> datos = facade().Reporte_TicketCierreCajaF(codEmp(), idCierreImpreso);
            ticket = datos.isEmpty() ? null : datos.get(0);
            if (ticket == null) {
                CajaBean.mensaje(FacesMessage.SEVERITY_WARN,
                        "La caja se cerró, pero no se pudo obtener el ticket de cierre.");
            }
        } catch (RuntimeException ex) {
            CajaBean.mensaje(FacesMessage.SEVERITY_WARN,
                    "La caja se cerró, pero no se pudo mostrar el ticket de cierre. " + ex.getMessage());
        }
    }

    public void cerrarTicket() { ticket = null; }

    /** "1" -> "1er", "2" -> "2do", ... (lblTurno) */
    static String nombreTurno(String turno) {
        if (turno == null) return "";
        switch (turno.trim()) {
            case "1": return "1er";
            case "2": return "2do";
            case "3": return "3er";
            case "4": return "4to";
            case "5": return "5to";
            case "6": return "6to";
            case "7": return "7mo";
            case "8": return "8vo";
            case "9": return "9no";
            default: return turno.trim();
        }
    }

    // ---------------------------------------------------------
    // Getters / setters
    // ---------------------------------------------------------

    public CajaDTO getCaja() { return caja; }
    public boolean isHayCaja() { return caja != null; }
    public String getTurnoTexto() { return caja == null ? "--" : nombreTurno(caja.getTurno()); }
    public int getIdAperturaCierre() { return idApertura(); }
    public int getCodResp() { return codResp; }
    public String getNombreResp() { return nombreResp; }

    public LocalDate getFechaTurno() { return fechaTurno; }
    public boolean isHistorialCierres() { return historialCierres; }
    public void setHistorialCierres(boolean v) { this.historialCierres = v; }
    public LocalDate getFechaTurno2() { return fechaTurno2; }
    public void setFechaTurno2(LocalDate v) { this.fechaTurno2 = v; }

    public boolean isChkVentaDia() { return chkVentaDia; }
    public void setChkVentaDia(boolean v) { chkVentaDia = v; }
    public boolean isChkContado() { return chkContado; }
    public void setChkContado(boolean v) { chkContado = v; }
    public boolean isChkCredito() { return chkCredito; }
    public void setChkCredito(boolean v) { chkCredito = v; }
    public boolean isChkEfectivo() { return chkEfectivo; }
    public void setChkEfectivo(boolean v) { chkEfectivo = v; }
    public boolean isChkDeposito() { return chkDeposito; }
    public void setChkDeposito(boolean v) { chkDeposito = v; }
    public boolean isChkGastos() { return chkGastos; }
    public void setChkGastos(boolean v) { chkGastos = v; }
    public boolean isChkCobros() { return chkCobros; }
    public void setChkCobros(boolean v) { chkCobros = v; }

    public double getCajaInicial() { return cajaInicial; }
    public double getVentaDia() { return ventaDia; }
    public double getVentaContado() { return ventaContado; }
    public double getVentaCredito() { return ventaCredito; }
    public double getVentaEfectivo() { return ventaEfectivo; }
    public double getVentaDeposito() { return ventaDeposito; }
    public double getGastos() { return gastos; }
    public double getCobros() { return cobros; }
    public double getCajaParcial() { return cajaParcial; }
    public double getEfectivoActual() { return efectivoActual; }
    public boolean isChkVirtual() { return chkVirtual; }
    public void setChkVirtual(boolean v) { chkVirtual = v; }
    public boolean isChkTarjeta() { return chkTarjeta; }
    public void setChkTarjeta(boolean v) { chkTarjeta = v; }
    public boolean isChkTarjetaCom() { return chkTarjetaCom; }
    public void setChkTarjetaCom(boolean v) { chkTarjetaCom = v; }
    public boolean isChkNotaCred() { return chkNotaCred; }
    public void setChkNotaCred(boolean v) { chkNotaCred = v; }
    public boolean isChkAnulada() { return chkAnulada; }
    public void setChkAnulada(boolean v) { chkAnulada = v; }

    public double getPagoVirtual() { return pagoVirtual; }
    public double getVentaTarjeta() { return ventaTarjeta; }
    public double getVentaTarjetaCom() { return ventaTarjetaCom; }
    public double getVentaNotaCred() { return ventaNotaCred; }
    public double getVentaAnulada() { return ventaAnulada; }
    public int getTotDctosAnul() { return totDctosAnul; }

    public boolean isCalculado() { return calculado; }
    public boolean isCerrado() { return cerrado; }
    /** Hay un proceso pendiente (Punto de Venta, Membresías, Asistencia...) al que continuar tras cerrar. */
    public boolean isConDestino() { return destino != null; }
    public String getNombreDestino() { return destino == null ? "" : CajaBean.nombreProceso(destino); }
    /** Apertura de la caja de hoy; al aperturar, CajaBean continúa al proceso pedido. */
    public String getUrlContinuar() {
        return FacesContext.getCurrentInstance().getExternalContext().getRequestContextPath()
                + "/AperturaCaja.xhtml?destino=" + java.net.URLEncoder.encode(destino == null ? "" : destino,
                        java.nio.charset.StandardCharsets.UTF_8);
    }
    public boolean isPuedeReporte() { return idCierreImpreso >= 0; }
    public CajaDTO getTicket() { return ticket; }
    public String getTicketTurno() { return ticket == null ? "" : nombreTurno(ticket.getTurno()); }
}
