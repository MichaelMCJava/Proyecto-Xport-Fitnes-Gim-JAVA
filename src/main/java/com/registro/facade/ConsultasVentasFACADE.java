/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.registro.facade;

import com.registro.dto.ConsultasVentasDTO;
import com.registro.dao.ConsultasVentasDAO;
import java.time.LocalDate;
import java.util.List;
import java.util.ArrayList;

/**
 *
 * @author Ing
 */
public class ConsultasVentasFACADE {
    
    ConsultasVentasDAO dao = new ConsultasVentasDAO();
    
    public List<ConsultasVentasDTO> Consulta_VentasXDiasF(String CodEmp, LocalDate Desde, LocalDate Hasta, String Filtro)
    {
        return dao.Consulta_VentasXDias(CodEmp, Desde, Hasta, Filtro);
    }    
    public List<ConsultasVentasDTO> Consulta_VentasXCajeroF(String CodEmp, LocalDate Desde, LocalDate Hasta, String Filtro)
    {
        return dao.Consulta_VentasXCajero(CodEmp, Desde, Hasta, Filtro);
    }     
    public List<ConsultasVentasDTO> Consulta_TurnosXDiasF(String CodEmp, LocalDate Desde, LocalDate Hasta, String Filtro)
    {
        return dao.Consulta_TurnosXDias(CodEmp, Desde, Hasta, Filtro);
    }     
    public List<ConsultasVentasDTO> Consulta_HistorialMembresiasF(String CodEmp, LocalDate Desde, LocalDate Hasta, String Filtro)
    {
        return dao.Consulta_HistorialMembresias(CodEmp, Desde, Hasta, Filtro);
    }     
    public List<ConsultasVentasDTO> Consulta_HistorialAsistenciasF(String CodEmp, LocalDate Desde, LocalDate Hasta, String Filtro)
    {
        return dao.Consulta_HistorialAsistencias(CodEmp, Desde, Hasta, Filtro);
    }     
    public List<ConsultasVentasDTO> Consulta_HistorialVentaProductosF(String CodEmp, LocalDate Desde, LocalDate Hasta, String Filtro)
    {
        return dao.Consulta_HistorialVentaProductos(CodEmp, Desde, Hasta, Filtro);
    }     
    public List<ConsultasVentasDTO> Consulta_HistorialComprasMercaderiaF(String CodEmp, LocalDate Desde, LocalDate Hasta, String Filtro)
    {
        return dao.Consulta_HistorialComprasMercaderia(CodEmp, Desde, Hasta, Filtro);
    }     
    public List<ConsultasVentasDTO> Consulta_HistorialCobranzasClientesF(String CodEmp, LocalDate Desde, LocalDate Hasta, String Filtro)
    {
        return dao.Consulta_HistorialCobranzasClientes(CodEmp, Desde, Hasta, Filtro);
    }     
    
    public List<ConsultasVentasDTO> Consulta_HistorialPagosProveedoresF(String CodEmp, LocalDate Desde, LocalDate Hasta, String Filtro)
    {
        return dao.Consulta_HistorialPagosProveedores(CodEmp, Desde, Hasta, Filtro);
    }     
    public List<ConsultasVentasDTO> Consulta_HistorialGastosDiversosF(String CodEmp, LocalDate Desde, LocalDate Hasta, String Filtro)
    {
        return dao.Consulta_HistorialGastosDiversos(CodEmp, Desde, Hasta, Filtro);
    }     
}
