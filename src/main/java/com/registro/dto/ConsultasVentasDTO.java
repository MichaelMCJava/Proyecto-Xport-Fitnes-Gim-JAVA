/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.registro.dto;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 *
 * @author Ing
 */
public class ConsultasVentasDTO {
    
    public ConsultasVentasDTO(){
        
    }
    
    private String Filtro;
    private LocalDate Fecha;
    private LocalTime Hora;
    private String Pedido;
    private String Documento;
    private String Comprobante;
    private String Cliente;
    private String Condicion;
    private String FormaPago;
    private String Turno;
    private String Vendedor;
    private double SubTotal;
    private double IGV;
    private double Total;
    private String Estado;
    
    private LocalDate FechaTurno;
    private String Apertura;
    private String Cierre;
    private String Responsable;
    private String Usuario;
    private double VentaDia;
    private String Contado;
    private String Credito;
    private double Efectivo;
    private double Deposito;
    private double Cobros;
    private double Gastos;
    private double EfectivoActual;
    private double MontoInicial;

    private String Membresia;
    private LocalDate FechaInicio;
    private LocalDate FechaFin;
    private int Dias;
    private LocalDate Vigente;
           
    private String Asistencia;
    private String Registro;
    
    private String Codigo;
    private String Producto;
    private double Cantidad;
    private double Precio;
    private double Importe;
           
    private String Proveedor;
    private String Ruc;
    private double PrecioCosto;
    
    private String Cuenta;
    private String Pago;
    private double Venta;
    private double Deuda;
    private double Cobrado;
    private double Saldo;

    private double Pagado;
    private String Concepto;
    private String Referencia;
    private String Detalle;
           
     
    public String getFiltro(){return Filtro;}
    public void setFiltro(String Filtro){this.Filtro = Filtro;}
    
    public LocalDate getFecha(){return Fecha;}
    public void setFecha(LocalDate Fecha){this.Fecha = Fecha;}
    
    public LocalTime getHora(){return Hora;}
    public void setHora(LocalTime Hora){this.Hora = Hora;}
    
    public String getPedido(){return Pedido;}
    public void setPedido(String Pedido){this.Pedido = Pedido;}
    
    public String getDocumento(){return Documento;}
    public void setDocumento(String Documento){this.Documento = Documento;}
    
    public String getComprobante(){return Comprobante;}
    public void setComprobante(String Comprobante){this.Comprobante = Comprobante;}
    
    public String getCliente(){return Cliente;}
    public void setCliente(String Cliente){this.Cliente = Cliente;}
    
    public String getCondicion(){return Condicion;}
    public void setCondicion(String Condicion){this.Condicion = Condicion;}
    
    public String getFormaPago(){return FormaPago;}
    public void setFormaPago(String FormaPago){this.FormaPago = FormaPago;}
    
    public String getTurno(){return Turno;}
    public void setTurno(String Turno){this.Turno = Turno;}
    
    public String getVendedor(){return Vendedor;}
    public void setVendedor(String Vendedor){this.Vendedor = Vendedor;}
    
    public double getSubTotal(){return SubTotal;}
    public void setSubTotal(double SubTotal){this.SubTotal = SubTotal;}
    
    public double getIGV(){return IGV;}
    public void setIGV(double IGV){this.IGV = IGV;}
    
    public double getTotal(){return Total;}
    public void setTotal(double Total){this.Total = Total;}
    
    public String getEstado(){return Estado;}
    public void setEstado(String Estado){this.Estado = Estado;}
    
    
    
    public LocalDate getFechaTurno(){return FechaTurno;}
    public void setFechaTurno(LocalDate FechaTurno){this.FechaTurno = FechaTurno;}
    
    public String getApertura(){return Apertura;}
    public void setApertura(String Apertura){this.Apertura = Apertura;}

    public String getCierre(){return Cierre;}
    public void setCierre(String Cierre){this.Cierre = Cierre;}
    
    public String getResponsable(){return Responsable;}
    public void setResponsable(String Responsable){this.Responsable = Responsable;}
    
    public double getMontoInicial(){return MontoInicial;}
    public void setMontoInicial(double MontoInicial){this.MontoInicial = MontoInicial;}
    
    public double getVentaDia(){return VentaDia;}
    public void setVentaDia(double VentaDia){this.VentaDia = VentaDia;}

    public String getContado(){return Contado;}
    public void setContado(String Contado){this.Contado = Contado;}

    public String getCredito(){return Credito;}
    public void setCredito(String Credito){this.Credito = Credito;}
    
    public double getEfectivo(){return Efectivo;}
    public void setEfectivo(double Efectivo){this.Efectivo = Efectivo;}
    
    public double getDeposito(){return Deposito;}
    public void setDeposito(double Deposito){this.Deposito = Deposito;}
    
    public double getCobros(){return Cobros;}
    public void setCobros(double Cobros){this.Cobros = Cobros;}
    
    public double getGastos(){return Gastos;}
    public void setGastos(double Gastos){this.Cobros = Gastos;}

    public double getEfectivoActual(){return EfectivoActual;}
    public void setEfectivoActual(double EfectivoActual){this.EfectivoActual = EfectivoActual;}
    

    
    public String getMembresia(){return Membresia;}
    public void setMembresia(String Membresia){this.Membresia = Membresia;}

    public LocalDate getFechaInicio(){return FechaInicio;}
    public void setFechaInicio(LocalDate FechaInicio){this.FechaInicio = FechaInicio;}
    
    public LocalDate getFechaFin(){return FechaFin;}
    public void setFechaFin(LocalDate FechaFin){this.Fecha = FechaFin;}
    
    public int getDias(){return Dias;}
    public void setDias(int Dias){this.Dias = Dias;}
    
    public LocalDate getVigente(){return Vigente;}
    public void setVigente(LocalDate Vigente){this.Vigente = Vigente;}
    

    
    public String getAsistencia(){return Asistencia;}
    public void setAsistencia(String Asistencia){this.Asistencia = Asistencia;}
    
    public String getRegistro(){return Registro;}
    public void setRegistro(String Registro){this.Registro = Registro;}
    
    
    public String getCodigo(){return Codigo;}
    public void setCodigo(String Codigo){this.Codigo = Codigo;}
    
    public String getProducto(){return Producto;}
    public void setProducto(String Producto){this.Producto = Producto;}

    public double getCantidad(){return Cantidad;}
    public void setCantidad(double Cantidad){this.Cantidad = Cantidad;}
    
    public double getPrecio(){return Precio;}
    public void setPrecio(double Precio){this.Precio = Precio;}

    public double getImporte(){return Importe;}
    public void setImporte(double Importe){this.Importe = Importe;}
    

    
    public String getProveedor(){return Proveedor;}
    public void setProveedor(String Proveedor){this.Proveedor = Proveedor;}
    
    public String getRuc(){return Ruc;}
    public void setRuc(String Ruc){this.Ruc = Ruc;}
    
    public double getPrecioCosto(){return PrecioCosto;}
    public void setPrecioCosto(double PrecioCosto){this.PrecioCosto = PrecioCosto;}
    
    
    public String getUsuario(){return Usuario;}
    public void setUsuario(String Usuario){this.Usuario = Usuario;}
    
    public String getCuenta(){return Cuenta;}
    public void setCuenta(String Cuenta){this.Cuenta = Cuenta;}
    
    public String getPago(){return Pago;}
    public void setPago(String Pago){this.Pago = Pago;}
    
    public double getVenta(){return Venta;}
    public void setVenta(double Venta){this.Venta = Venta;}
    
    public double getDeuda(){return Deuda;}
    public void setDeuda(double Deuda){this.Deuda = Deuda;}
    
    public double getCobrado(){return Cobrado;}
    public void setCobrado(double Cobrado){this.Cobrado = Cobrado;}
    
    public double getSaldo(){return Saldo;}
    public void setSaldo(double Saldo){this.Saldo = Saldo;}
    
    public double getPagado(){return Pagado;}
    public void setPagado(double Pagado){this.Pagado = Pagado;}
    
    public String getConcepto(){return Concepto;}
    public void setConcepto(String Concepto){this.Concepto = Concepto;}
    
    public String getReferencia(){return Referencia;}
    public void setReferencia(String Referencia){this.Referencia = Referencia;}

    public String getDetalle(){return Detalle;}
    public void setDetalle(String Detalle){this.Detalle = Detalle;}
}
