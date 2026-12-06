package com.registro.dto;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Datos del Portal del Cliente (CLIENTE.xhtml): lo que ve el socio al entrar con su correo y su código.
 * Lo arma ClienteFACADE.CargarPortalClienteF con las funciones ya existentes:
 *   ClienteDAO.lista_ClienteXCorreoCodigo                 -> datos del socio (inicio de sesión)
 *   AsistenciaDAO.ListaNroSuscripciones_MembresiaXAlumno  -> suscripciones ACTIVAS del socio
 *   AsistenciaDAO.Listasuscripciones_MembresiaXAlumnoXRegistro -> plan, frecuencia, inicio y fin
 *   MembresiaDAO.Listasuscripciones_MembresiaXRegistro    -> valor (Total) y estado de la suscripción
 *   MembresiaDAO.ListaCronogramaSuscripcion               -> cronograma de clases (Asistió Sí/No)
 *   AsistenciaDAO.ListaCantMaximaRegistroAsistenciasXAlumno -> clases permitidas / usadas
 *   AsistenciaDAO.ListaDetRegistroAsistenciasXRegistro    -> clases asistidas (fecha y hora)
 *   ClienteDAO.ListaDeudasXCliente                        -> deudas (CtasXCobrar con saldo)
 */
public class PortalClienteDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    // Socio
    private String clienteId = "";
    private String nombre = "";
    private String dni = "";
    private String telefono = "";
    private String correo = "";
    private String direccion = "";

    // Membresía actual
    private boolean tieneMembresia;
    private String nroSuscripcion = "";
    private String plan = "";
    private String frecuencia = "";
    private String estado = "";          // Efectiva / Pendiente
    private String condicion = "";       // ACTIVA
    private LocalDate fechaInicio;
    private LocalDate fechaFin;
    private double valorMembresia;       // Total de la suscripción ACTIVA

    // Clases
    private int clasesPermitidas;        // 0 = sin límite
    private int clasesAsistidas;
    private final List<Clase> cronograma = new ArrayList<>();
    private final List<Asistencia> asistencias = new ArrayList<>();

    // Deudas
    private final List<Deuda> deudas = new ArrayList<>();

    /* ======================= Cálculos para la vista ======================= */

    /** Días que faltan para el vencimiento (negativo si ya venció). */
    public long getDiasRestantes() {
        return fechaFin == null ? 0 : ChronoUnit.DAYS.between(LocalDate.now(), fechaFin);
    }

    /** Porcentaje del periodo ya transcurrido (barra de progreso). */
    public int getPorcentajeUsado() {
        if (fechaInicio == null || fechaFin == null) return 0;
        long total = Math.max(1, ChronoUnit.DAYS.between(fechaInicio, fechaFin));
        long usado = ChronoUnit.DAYS.between(fechaInicio, LocalDate.now());
        return (int) Math.max(0, Math.min(100, usado * 100 / total));
    }

    /** activa / por-vencer / vencida / pendiente (clase CSS del estado). */
    public String getClaseEstado() {
        if (!tieneMembresia) return "vencida";
        if (estado != null && estado.trim().equalsIgnoreCase("Pendiente")) return "pendiente";
        long d = getDiasRestantes();
        if (d < 0) return "vencida";
        if (d <= 7) return "por-vencer";
        return "activa";
    }

    public String getTextoEstado() {
        switch (getClaseEstado()) {
            case "pendiente": return "Pendiente de pago";
            case "vencida": return tieneMembresia ? "Membresía vencida" : "Sin membresía activa";
            case "por-vencer": return "Por vencer";
            default: return "Membresía activa";
        }
    }

    /** Clases que quedan (-1 = sin límite). */
    public int getClasesRestantes() {
        return clasesPermitidas <= 0 ? -1 : Math.max(0, clasesPermitidas - clasesAsistidas);
    }

    public double getTotalDeuda() {
        return deudas.stream().mapToDouble(Deuda::getSaldo).sum();
    }

    public boolean isConDeuda() { return getTotalDeuda() > 0.004; }

    public String getPrimerNombre() {
        String n = nombre == null ? "" : nombre.trim();
        int i = n.indexOf(' ');
        return i > 0 ? n.substring(0, i) : n;
    }

    /* ======================= Getters / setters ======================= */

    public String getClienteId() { return clienteId; }
    public void setClienteId(String v) { clienteId = v; }
    public String getNombre() { return nombre; }
    public void setNombre(String v) { nombre = v; }
    public String getDni() { return dni; }
    public void setDni(String v) { dni = v; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String v) { telefono = v; }
    public String getCorreo() { return correo; }
    public void setCorreo(String v) { correo = v; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String v) { direccion = v; }

    public boolean isTieneMembresia() { return tieneMembresia; }
    public void setTieneMembresia(boolean v) { tieneMembresia = v; }
    public String getNroSuscripcion() { return nroSuscripcion; }
    public void setNroSuscripcion(String v) { nroSuscripcion = v; }
    public String getPlan() { return plan; }
    public void setPlan(String v) { plan = v; }
    public String getFrecuencia() { return frecuencia; }
    public void setFrecuencia(String v) { frecuencia = v; }
    public String getEstado() { return estado; }
    public void setEstado(String v) { estado = v; }
    public String getCondicion() { return condicion; }
    public void setCondicion(String v) { condicion = v; }
    public LocalDate getFechaInicio() { return fechaInicio; }
    public void setFechaInicio(LocalDate v) { fechaInicio = v; }
    public LocalDate getFechaFin() { return fechaFin; }
    public void setFechaFin(LocalDate v) { fechaFin = v; }
    public double getValorMembresia() { return valorMembresia; }
    public void setValorMembresia(double v) { valorMembresia = v; }

    public int getClasesPermitidas() { return clasesPermitidas; }
    public void setClasesPermitidas(int v) { clasesPermitidas = v; }
    public int getClasesAsistidas() { return clasesAsistidas; }
    public void setClasesAsistidas(int v) { clasesAsistidas = v; }
    public List<Clase> getCronograma() { return cronograma; }
    public List<Asistencia> getAsistencias() { return asistencias; }
    public List<Deuda> getDeudas() { return deudas; }

    /* ======================= Filas de las tablas ======================= */

    /** Una clase del cronograma (DetSuscripcionPeriodoClases). */
    public static class Clase implements Serializable {
        private static final long serialVersionUID = 1L;
        private int secuencia;
        private String rutina = "";
        private boolean asistio;

        public Clase() {}
        public Clase(int secuencia, String rutina, boolean asistio) {
            this.secuencia = secuencia;
            this.rutina = rutina == null ? "" : rutina;
            this.asistio = asistio;
        }
        public int getSecuencia() { return secuencia; }
        public String getRutina() { return rutina; }
        public boolean isAsistio() { return asistio; }
    }

    /** Una clase asistida (DetRegistroAsistencias). */
    public static class Asistencia implements Serializable {
        private static final long serialVersionUID = 1L;
        private int dia;
        private LocalDate fecha;
        private LocalDateTime hora;

        public Asistencia() {}
        public Asistencia(int dia, LocalDate fecha, LocalDateTime hora) {
            this.dia = dia;
            this.fecha = fecha;
            this.hora = hora;
        }
        public int getDia() { return dia; }
        public LocalDate getFecha() { return fecha; }
        public LocalDateTime getHora() { return hora; }
    }

    /** Una deuda pendiente (CtasXCobrar con SaldoCredito > 0). */
    public static class Deuda implements Serializable {
        private static final long serialVersionUID = 1L;
        private String nroRegistro = "";
        private String documento = "";
        private LocalDate fechaEmision;
        private LocalDate fechaVencimiento;
        private double monto;
        private double saldo;

        public String getNroRegistro() { return nroRegistro; }
        public void setNroRegistro(String v) { nroRegistro = v; }
        public String getDocumento() { return documento; }
        public void setDocumento(String v) { documento = v; }
        public LocalDate getFechaEmision() { return fechaEmision; }
        public void setFechaEmision(LocalDate v) { fechaEmision = v; }
        public LocalDate getFechaVencimiento() { return fechaVencimiento; }
        public void setFechaVencimiento(LocalDate v) { fechaVencimiento = v; }
        public double getMonto() { return monto; }
        public void setMonto(double v) { monto = v; }
        public double getSaldo() { return saldo; }
        public void setSaldo(double v) { saldo = v; }
        public double getPagado() { return Math.max(0, monto - saldo); }
        public boolean isVencida() { return fechaVencimiento != null && fechaVencimiento.isBefore(LocalDate.now()); }
    }
}
