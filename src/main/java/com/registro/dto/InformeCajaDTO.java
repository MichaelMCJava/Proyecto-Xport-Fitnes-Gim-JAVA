package com.registro.dto;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Datos del Informe de Caja e Ingresos Diario (InformeCajaDiario.xhtml).
 * Cada clase interna es una fila de una de las tablas del informe.
 */
public final class InformeCajaDTO {

    private InformeCajaDTO() {}

    /** Detalle vendido agrupado: una membresía (plan) o una categoría de productos. */
    public static class Grupo implements Serializable {
        private static final long serialVersionUID = 1L;
        private boolean membresia;
        private String nombre;
        private double cantidad;
        private double monto;

        public boolean isMembresia() { return membresia; }
        public void setMembresia(boolean membresia) { this.membresia = membresia; }
        public String getNombre() { return nombre; }
        public void setNombre(String nombre) { this.nombre = nombre; }
        public double getCantidad() { return cantidad; }
        public void setCantidad(double cantidad) { this.cantidad = cantidad; }
        public double getMonto() { return monto; }
        public void setMonto(double monto) { this.monto = monto; }
    }

    /** Comprobante emitido en el día (Cabecera_Ventas) con el saldo que quedó por cobrar. */
    public static class Comprobante implements Serializable {
        private static final long serialVersionUID = 1L;
        private String pedidoId;
        private String tipoDocumento;
        private String serie;
        private String numero;
        private String cliente;
        private LocalDateTime fechaHora;
        private String condPago;
        private String formaPago;
        private String turno;
        private String estado;
        private double total;
        private double saldo;

        public boolean isAnulado() { return estado != null && estado.trim().toUpperCase().startsWith("ANUL"); }
        public boolean isPendiente() { return !isAnulado() && saldo > 0.004; }
        public String getComprobanteTexto() {
            String s = serie == null ? "" : serie.trim();
            String n = numero == null ? "" : numero.trim();
            return s.isEmpty() ? n : s + "-" + n;
        }

        public String getPedidoId() { return pedidoId; }
        public void setPedidoId(String pedidoId) { this.pedidoId = pedidoId; }
        public String getTipoDocumento() { return tipoDocumento; }
        public void setTipoDocumento(String tipoDocumento) { this.tipoDocumento = tipoDocumento; }
        public String getSerie() { return serie; }
        public void setSerie(String serie) { this.serie = serie; }
        public String getNumero() { return numero; }
        public void setNumero(String numero) { this.numero = numero; }
        public String getCliente() { return cliente; }
        public void setCliente(String cliente) { this.cliente = cliente; }
        public LocalDateTime getFechaHora() { return fechaHora; }
        public void setFechaHora(LocalDateTime fechaHora) { this.fechaHora = fechaHora; }
        public String getCondPago() { return condPago; }
        public void setCondPago(String condPago) { this.condPago = condPago; }
        public String getFormaPago() { return formaPago; }
        public void setFormaPago(String formaPago) { this.formaPago = formaPago; }
        public String getTurno() { return turno; }
        public void setTurno(String turno) { this.turno = turno; }
        public String getEstado() { return estado; }
        public void setEstado(String estado) { this.estado = estado; }
        public double getTotal() { return total; }
        public void setTotal(double total) { this.total = total; }
        public double getSaldo() { return saldo; }
        public void setSaldo(double saldo) { this.saldo = saldo; }
    }

    /**
     * Turno de caja (AperturaCierreCaja), una fila de la grilla "Consulta de turnos por días".
     * Los montos por forma de pago (efectivo, virtual, depósito, tarjeta, crédito, otros) se calculan de las
     * ventas del turno (DetalleFormasPago), así también tienen valor los turnos que siguen abiertos.
     */
    public static class Turno implements Serializable {
        private static final long serialVersionUID = 1L;
        private int idAperturaCierre;
        private java.time.LocalDate fecha;
        private String turno;
        private double efectivo, virtual, deposito, tarjeta, credito, otros;
        private double efectivoActual;

        public java.time.LocalDate getFecha() { return fecha; }
        public void setFecha(java.time.LocalDate fecha) { this.fecha = fecha; }
        public double getEfectivo() { return efectivo; }
        public double getVirtual() { return virtual; }
        public double getDeposito() { return deposito; }
        public double getTarjeta() { return tarjeta; }
        public double getCredito() { return credito; }
        public double getOtros() { return otros; }
        /** Venta del día del turno = suma de todas sus formas de pago. */
        public double getVentaDia() { return efectivo + virtual + deposito + tarjeta + credito + otros; }
        public double getEfectivoActual() { return efectivoActual; }
        public void setEfectivoActual(double efectivoActual) { this.efectivoActual = efectivoActual; }

        /** Suma un pago del turno en su columna (tipo de FormasPagoVentaBean.tipo). */
        public void sumarPago(String tipo, double monto) {
            switch (tipo) {
                case "efectivo" -> efectivo += monto;
                case "virtual" -> virtual += monto;
                case "deposito" -> deposito += monto;
                case "tarjeta" -> tarjeta += monto;
                case "credito" -> credito += monto;
                default -> otros += monto;   // nota de crédito u otra forma de pago
            }
        }
        private String responsable;
        private String horaIni;
        private String horaCierre;
        private String estadoCaja;
        private double montoInicial;
        private double gastos;
        private double efectivoCierre;

        public boolean isAbierta() { return "A".equalsIgnoreCase(estadoCaja == null ? "" : estadoCaja.trim()); }

        public int getIdAperturaCierre() { return idAperturaCierre; }
        public void setIdAperturaCierre(int idAperturaCierre) { this.idAperturaCierre = idAperturaCierre; }
        public String getTurno() { return turno; }
        public void setTurno(String turno) { this.turno = turno; }
        public String getResponsable() { return responsable; }
        public void setResponsable(String responsable) { this.responsable = responsable; }
        public String getHoraIni() { return horaIni; }
        public void setHoraIni(String horaIni) { this.horaIni = horaIni; }
        public String getHoraCierre() { return horaCierre; }
        public void setHoraCierre(String horaCierre) { this.horaCierre = horaCierre; }
        public String getEstadoCaja() { return estadoCaja; }
        public void setEstadoCaja(String estadoCaja) { this.estadoCaja = estadoCaja; }
        public double getMontoInicial() { return montoInicial; }
        public void setMontoInicial(double montoInicial) { this.montoInicial = montoInicial; }
        public double getGastos() { return gastos; }
        public void setGastos(double gastos) { this.gastos = gastos; }
        public double getEfectivoCierre() { return efectivoCierre; }
        public void setEfectivoCierre(double efectivoCierre) { this.efectivoCierre = efectivoCierre; }
    }

    /** Monto por forma de pago (DetalleFormasPago). En PagosXTurno trae además la fecha, el turno y el ID. */
    public static class FormaPago implements Serializable {
        private static final long serialVersionUID = 1L;
        private String nombre;
        private double monto;
        private java.time.LocalDate fecha;
        private String turno;
        private String idFormaPago;

        public java.time.LocalDate getFecha() { return fecha; }
        public void setFecha(java.time.LocalDate fecha) { this.fecha = fecha; }
        public String getTurno() { return turno; }
        public void setTurno(String turno) { this.turno = turno; }
        public String getIdFormaPago() { return idFormaPago; }
        public void setIdFormaPago(String idFormaPago) { this.idFormaPago = idFormaPago; }

        public String getNombre() { return nombre; }
        public void setNombre(String nombre) { this.nombre = nombre; }
        public double getMonto() { return monto; }
        public void setMonto(double monto) { this.monto = monto; }
    }
}
