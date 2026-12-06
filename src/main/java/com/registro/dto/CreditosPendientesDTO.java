package com.registro.dto;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * Ver Créditos Pendientes (CreditosPendientes.xhtml): una fila de la grilla = una cuenta por cobrar (CtasXCobrar).
 * Mismas columnas que la grilla del WinForm frm_CuentasPorCobrar (sp_CtasXCobrar_Lista):
 * Numero, Codigo, Nombre, Documento, Registro, FechaEmi, FechaVenc, Monto, Pagado, Saldo, DiasMora, Estado.
 *
 * Pago     = una fila de la pestaña "Cobros realizados" (sp_CtasXCobrar_Pagos).
 * Producto = una fila de la pestaña "Productos de la venta" (sp_ListaDetalleCtasXCobrarXNro).
 */
public class CreditosPendientesDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    /** Valores de CtasXCobrar.CondicionCredito (Fin_CuentasN del WinForm). */
    public static final String ADEUDA = "ADEUDA";
    public static final String CANCELADO = "CANCELADO";
    public static final String ANULADO = "ANULADO";

    private String numero;      // Cobro_ID
    private String codigo;      // Cliente_ID
    private String nombre;      // Cliente.RazonSocial
    private String documento;   // "NOTA DE VENTA 00000004"
    private String registro;    // NroRegistro = Pedido_ID de la venta
    private LocalDate fechaEmi;
    private LocalDate fechaVenc;
    private double monto;
    private double pagado;
    private double saldo;
    private int diasMora;
    private String estado;      // ADEUDA / CANCELADO / ANULADO

    /** Vencida: tiene saldo y pasó la fecha de vencimiento (en el WinForm se pinta en rojo). */
    public boolean isVencida() { return saldo > 0 && diasMora > 0 && !isAnulada(); }
    /** Cancelada o anulada (en el WinForm se pinta en gris). */
    public boolean isCerrada() { return isAnulada() || CANCELADO.equalsIgnoreCase(estado == null ? "" : estado.trim()); }
    public boolean isAnulada() { return ANULADO.equalsIgnoreCase(estado == null ? "" : estado.trim()); }

    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDocumento() { return documento; }
    public void setDocumento(String documento) { this.documento = documento; }
    public String getRegistro() { return registro; }
    public void setRegistro(String registro) { this.registro = registro; }
    public LocalDate getFechaEmi() { return fechaEmi; }
    public void setFechaEmi(LocalDate fechaEmi) { this.fechaEmi = fechaEmi; }
    public LocalDate getFechaVenc() { return fechaVenc; }
    public void setFechaVenc(LocalDate fechaVenc) { this.fechaVenc = fechaVenc; }
    public double getMonto() { return monto; }
    public void setMonto(double monto) { this.monto = monto; }
    public double getPagado() { return pagado; }
    public void setPagado(double pagado) { this.pagado = pagado; }
    public double getSaldo() { return saldo; }
    public void setSaldo(double saldo) { this.saldo = saldo; }
    public int getDiasMora() { return diasMora; }
    public void setDiasMora(int diasMora) { this.diasMora = diasMora; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    /** Cobro (amortización) de una cuenta: pestaña "Cobros realizados". */
    public static class Pago implements Serializable {
        private static final long serialVersionUID = 1L;
        private int codigo;
        private LocalDate fecha;
        private double pagado;
        private double saldo;
        private String usuario;

        public int getCodigo() { return codigo; }
        public void setCodigo(int codigo) { this.codigo = codigo; }
        public LocalDate getFecha() { return fecha; }
        public void setFecha(LocalDate fecha) { this.fecha = fecha; }
        public double getPagado() { return pagado; }
        public void setPagado(double pagado) { this.pagado = pagado; }
        public double getSaldo() { return saldo; }
        public void setSaldo(double saldo) { this.saldo = saldo; }
        public String getUsuario() { return usuario; }
        public void setUsuario(String usuario) { this.usuario = usuario; }
    }

    /** Producto de la venta que originó el crédito: pestaña "Productos de la venta". */
    public static class Producto implements Serializable {
        private static final long serialVersionUID = 1L;
        private String productoId;
        private String descripcion;
        private double precioUnitario;
        private double cantidad;
        private double importe;

        public String getProductoId() { return productoId; }
        public void setProductoId(String productoId) { this.productoId = productoId; }
        public String getDescripcion() { return descripcion; }
        public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
        public double getPrecioUnitario() { return precioUnitario; }
        public void setPrecioUnitario(double precioUnitario) { this.precioUnitario = precioUnitario; }
        public double getCantidad() { return cantidad; }
        public void setCantidad(double cantidad) { this.cantidad = cantidad; }
        public double getImporte() { return importe; }
        public void setImporte(double importe) { this.importe = importe; }
    }
}
