package com.registro.dto;

import java.io.Serializable;

/**
 * Una línea del comprobante de venta impreso (ticket de 80 mm o A4): datos de la empresa, de la venta y del
 * cliente (repetidos en cada fila) más el producto de esa fila. Sale de sp_Reporte_TicketVenta, el mismo
 * procedimiento que usa el ticket del WinForm (frm_TicketVenta). Cada propiedad es un field de
 * /reportes/comprobante-ticket.jrxml y /reportes/comprobante-a4.jrxml (JRBeanCollectionDataSource).
 */
public class ComprobanteVentaDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String empresaRazon;
    private String empresaComercial;
    private String empresaRuc;
    private String empresaDireccion;
    private String empresaTelefono;
    private String tipoDocumento;
    private String comprobante;
    private String pedidoId;
    private String fechaHora;
    private String clienteDoc;
    private String cliente;
    private String clienteDireccion;
    private String condPago;
    private String formaPago;
    private Double subTotal;
    private Double igv;
    private Double total;
    private String montoLetras;
    private String cajero;
    private String productoId;
    private String descripcion;
    private Double cantidad;
    private Double precioUnitario;
    private Double importe;

    public String getEmpresaRazon() { return empresaRazon; }
    public void setEmpresaRazon(String v) { empresaRazon = v; }
    public String getEmpresaComercial() { return empresaComercial; }
    public void setEmpresaComercial(String v) { empresaComercial = v; }
    public String getEmpresaRuc() { return empresaRuc; }
    public void setEmpresaRuc(String v) { empresaRuc = v; }
    public String getEmpresaDireccion() { return empresaDireccion; }
    public void setEmpresaDireccion(String v) { empresaDireccion = v; }
    public String getEmpresaTelefono() { return empresaTelefono; }
    public void setEmpresaTelefono(String v) { empresaTelefono = v; }
    public String getTipoDocumento() { return tipoDocumento; }
    public void setTipoDocumento(String v) { tipoDocumento = v; }
    public String getComprobante() { return comprobante; }
    public void setComprobante(String v) { comprobante = v; }
    public String getPedidoId() { return pedidoId; }
    public void setPedidoId(String v) { pedidoId = v; }
    /** Fecha y hora de la venta ya con formato dd/MM/yyyy HH:mm. */
    public String getFechaHora() { return fechaHora; }
    public void setFechaHora(String v) { fechaHora = v; }
    /** DNI / RUC del cliente ("" si es el cliente general). */
    public String getClienteDoc() { return clienteDoc; }
    public void setClienteDoc(String v) { clienteDoc = v; }
    public String getCliente() { return cliente; }
    public void setCliente(String v) { cliente = v; }
    public String getClienteDireccion() { return clienteDireccion; }
    public void setClienteDireccion(String v) { clienteDireccion = v; }
    public String getCondPago() { return condPago; }
    public void setCondPago(String v) { condPago = v; }
    public String getFormaPago() { return formaPago; }
    public void setFormaPago(String v) { formaPago = v; }
    public Double getSubTotal() { return subTotal; }
    public void setSubTotal(Double v) { subTotal = v; }
    public Double getIgv() { return igv; }
    public void setIgv(Double v) { igv = v; }
    public Double getTotal() { return total; }
    public void setTotal(Double v) { total = v; }
    public String getMontoLetras() { return montoLetras; }
    public void setMontoLetras(String v) { montoLetras = v; }
    public String getCajero() { return cajero; }
    public void setCajero(String v) { cajero = v; }
    public String getProductoId() { return productoId; }
    public void setProductoId(String v) { productoId = v; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String v) { descripcion = v; }
    public Double getCantidad() { return cantidad; }
    public void setCantidad(Double v) { cantidad = v; }
    public Double getPrecioUnitario() { return precioUnitario; }
    public void setPrecioUnitario(Double v) { precioUnitario = v; }
    public Double getImporte() { return importe; }
    public void setImporte(Double v) { importe = v; }
}
