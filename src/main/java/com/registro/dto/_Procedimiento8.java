/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.registro.dto;

/**
 *
 SET NOCOUNT ON;
GO

/* ---------- Ventas por dias (Cabecera_Ventas) ---------- 
CREATE OR ALTER PROCEDURE dbo.sp_Consulta_VentasXDias
    @CodEmp varchar(2), @Desde date, @Hasta date, @Filtro varchar(100) = ''
AS
BEGIN
    SET NOCOUNT ON;
    SET @Filtro = LTRIM(RTRIM(ISNULL(@Filtro, '')));
    SELECT Fecha       = CONVERT(date, v.Fecha_Pedido),
           Hora        = CASE WHEN CAST(v.FechaHora AS time) = '00:00:00' THEN ''
                              ELSE CONVERT(varchar(5), v.FechaHora, 108) END,
           Pedido      = RTRIM(v.Pedido_ID),
           Documento   = RTRIM(ISNULL(v.Tipo_documento, '')),
           Comprobante = RTRIM(ISNULL(v.NroSerie, '')) + '-' + RTRIM(ISNULL(v.Nro_Documento, '')),
           Cliente     = RTRIM(ISNULL(v.RazonSocial, '')),
           Condicion   = RTRIM(ISNULL(v.CondPago, '')),
           FormaPago   = RTRIM(ISNULL(v.FormaPago, '')),
           Turno       = RTRIM(ISNULL(v.Turno, '')),
           Vendedor    = LTRIM(RTRIM(ISNULL(p.Nombres, '') + ' ' + ISNULL(p.ApellidoPaterno, ''))),
           SubTotal    = CAST(ISNULL(v.SubTotal, 0) AS decimal(12,2)),
           IGV         = CAST(ISNULL(v.IGV, 0) AS decimal(12,2)),
           Total       = CAST(ISNULL(v.Total, 0) AS decimal(12,2)),
           Estado      = RTRIM(ISNULL(v.Estado, ''))
      FROM dbo.Cabecera_Ventas v
      LEFT JOIN dbo.Personal p ON p.Personal_ID = v.CodPer
     WHERE v.CodEmp = @CodEmp
       AND v.Fecha_Pedido >= @Desde AND v.Fecha_Pedido < DATEADD(DAY, 1, @Hasta)
       AND (@Filtro = ''
            OR v.RazonSocial LIKE '%' + @Filtro + '%'
            OR v.Cliente_ID LIKE '%' + @Filtro + '%'
            OR v.Pedido_ID LIKE '%' + @Filtro + '%'
            OR RTRIM(ISNULL(v.NroSerie, '')) + '-' + RTRIM(ISNULL(v.Nro_Documento, '')) LIKE '%' + @Filtro + '%')
     ORDER BY v.Fecha_Pedido, v.FechaHora, v.Pedido_ID;
END
GO

/* ---------- Ventas por vendedor (Cabecera_Ventas) ---------- 
CREATE OR ALTER PROCEDURE dbo.sp_Consulta_VentasXVendedor
    @CodEmp varchar(2), @Desde date, @Hasta date, @Filtro varchar(100) = ''
AS
BEGIN
    SET NOCOUNT ON;
    SET @Filtro = LTRIM(RTRIM(ISNULL(@Filtro, '')));
    SELECT Vendedor    = LTRIM(RTRIM(ISNULL(p.Nombres, '') + ' ' + ISNULL(p.ApellidoPaterno, ''))),
           Fecha       = CONVERT(date, v.Fecha_Pedido),
           Pedido      = RTRIM(v.Pedido_ID),
           Documento   = RTRIM(ISNULL(v.Tipo_documento, '')),
           Comprobante = RTRIM(ISNULL(v.NroSerie, '')) + '-' + RTRIM(ISNULL(v.Nro_Documento, '')),
           Cliente     = RTRIM(ISNULL(v.RazonSocial, '')),
           Condicion   = RTRIM(ISNULL(v.CondPago, '')),
           FormaPago   = RTRIM(ISNULL(v.FormaPago, '')),
           Turno       = RTRIM(ISNULL(v.Turno, '')),
           Total       = CAST(ISNULL(v.Total, 0) AS decimal(12,2)),
           Estado      = RTRIM(ISNULL(v.Estado, ''))
      FROM dbo.Cabecera_Ventas v
      LEFT JOIN dbo.Personal p ON p.Personal_ID = v.CodPer
     WHERE v.CodEmp = @CodEmp
       AND v.Fecha_Pedido >= @Desde AND v.Fecha_Pedido < DATEADD(DAY, 1, @Hasta)
       AND (@Filtro = ''
            OR ISNULL(p.Nombres, '') + ' ' + ISNULL(p.ApellidoPaterno, '') LIKE '%' + @Filtro + '%'
            OR v.RazonSocial LIKE '%' + @Filtro + '%')
     ORDER BY Vendedor, v.Fecha_Pedido, v.Pedido_ID;
END
GO

/* ---------- Turnos por dias (AperturaCierreCaja) ---------- 
CREATE OR ALTER PROCEDURE dbo.sp_Consulta_TurnosXDias
    @CodEmp varchar(2), @Desde date, @Hasta date, @Filtro varchar(100) = ''
AS
BEGIN
    SET NOCOUNT ON;
    SET @Filtro = LTRIM(RTRIM(ISNULL(@Filtro, '')));
    SELECT Nro            = a.idAperturaCierre,
           FechaTurno     = CONVERT(date, a.FechaTurno),
           Turno          = RTRIM(ISNULL(a.Turno, '')),
           Apertura       = RTRIM(ISNULL(a.HoraIni, '')),
           Cierre         = RTRIM(ISNULL(a.HoraCierre, '')),
           Responsable    = LTRIM(RTRIM(ISNULL(p.Nombres, '') + ' ' + ISNULL(p.ApellidoPaterno, ''))),
           MontoInicial   = CAST(ISNULL(a.MontoInicial, 0) AS decimal(12,2)),
           VentaDia       = CAST(ISNULL(a.VentaDia, 0) AS decimal(12,2)),
           Contado        = CAST(ISNULL(a.VentaContado, 0) AS decimal(12,2)),
           Credito        = CAST(ISNULL(a.VentaCredito, 0) AS decimal(12,2)),
           Efectivo       = CAST(ISNULL(a.VentaEfectivo, 0) AS decimal(12,2)),
           Deposito       = CAST(ISNULL(a.VentaDeposito, 0) AS decimal(12,2)),
           Cobros         = CAST(ISNULL(a.TotalPagos, 0) AS decimal(12,2)),
           Gastos         = CAST(ISNULL(a.TotalGastos, 0) AS decimal(12,2)),
           EfectivoActual = CAST(ISNULL(a.EfectivoActual, 0) AS decimal(12,2)),
           Estado         = CASE RTRIM(a.EstadoCaja) WHEN 'C' THEN 'CERRADA' WHEN 'A' THEN 'ABIERTA'
                                 ELSE RTRIM(ISNULL(a.EstadoCaja, '')) END
      FROM dbo.AperturaCierreCaja a
      LEFT JOIN dbo.Personal p ON p.Personal_ID = a.CodResp
     WHERE a.CodEmp = @CodEmp
       AND a.FechaTurno >= @Desde AND a.FechaTurno < DATEADD(DAY, 1, @Hasta)
       AND (@Filtro = ''
            OR ISNULL(p.Nombres, '') + ' ' + ISNULL(p.ApellidoPaterno, '') LIKE '%' + @Filtro + '%'
            OR a.Turno LIKE '%' + @Filtro + '%')
     ORDER BY a.FechaTurno, a.Turno, a.idAperturaCierre;
END
GO

/* ---------- Historial de membresias (RegistroPeriodoClases + Membresia) ---------- 
CREATE OR ALTER PROCEDURE dbo.sp_Consulta_HistorialMembresias
    @CodEmp varchar(2), @Desde date, @Hasta date, @Filtro varchar(100) = ''
AS
BEGIN
    SET NOCOUNT ON;
    SET @Filtro = LTRIM(RTRIM(ISNULL(@Filtro, '')));
    SELECT Registro    = RTRIM(r.NroRegistro),
           Pedido      = RTRIM(r.Pedido_ID),
           Documento   = RTRIM(ISNULL(r.Cliente_ID, '')),
           Cliente     = RTRIM(ISNULL(c.RazonSocial, '')),
           Membresia   = RTRIM(ISNULL(m.NombreMembresia, r.CodigoM)),
           FechaInicio = CONVERT(date, r.FechaInicio),
           FechaFin    = CONVERT(date, r.FechaFin),
           Dias        = DATEDIFF(DAY, r.FechaInicio, r.FechaFin) + 1,
           Vigente     = CASE WHEN CONVERT(date, GETDATE()) BETWEEN CONVERT(date, r.FechaInicio)
                                                                 AND CONVERT(date, r.FechaFin)
                              THEN 'SI' ELSE 'NO' END,
           Total       = CAST(ISNULL(r.Total, 0) AS decimal(12,2)),
           Condicion   = RTRIM(ISNULL(r.Condicion, '')),
           Vendedor    = LTRIM(RTRIM(ISNULL(p.Nombres, '') + ' ' + ISNULL(p.ApellidoPaterno, ''))),
           Estado      = RTRIM(ISNULL(r.Estado, ''))
      FROM dbo.RegistroPeriodoClases r
      LEFT JOIN dbo.Membresia m ON m.CodigoM = r.CodigoM
      LEFT JOIN dbo.Cliente c   ON c.Cliente_ID = r.Cliente_ID
      LEFT JOIN dbo.Personal p  ON p.Personal_ID = r.PersonalID
     WHERE (r.CodEmp = @CodEmp OR r.CodEmp IS NULL)
       AND r.FechaInicio >= @Desde AND r.FechaInicio < DATEADD(DAY, 1, @Hasta)
       AND (@Filtro = ''
            OR c.RazonSocial LIKE '%' + @Filtro + '%'
            OR r.Cliente_ID LIKE '%' + @Filtro + '%'
            OR m.NombreMembresia LIKE '%' + @Filtro + '%'
            OR r.NroRegistro LIKE '%' + @Filtro + '%')
     ORDER BY r.FechaInicio, r.NroRegistro;
END
GO

/* ---------- Historial de asistencias (DetRegistroPeriodoClases de RegistroPeriodoClases) ---------- 
CREATE OR ALTER PROCEDURE dbo.sp_Consulta_HistorialAsistencias
    @CodEmp varchar(2), @Desde date, @Hasta date, @Filtro varchar(100) = ''
AS
BEGIN
    SET NOCOUNT ON;
    SET @Filtro = LTRIM(RTRIM(ISNULL(@Filtro, '')));
    SELECT Fecha       = CONVERT(date, d.FechaIngreso),
           Hora        = CONVERT(varchar(5), d.HoraIngreso, 108),
           Asistencia  = d.IDSecuencia,
           Documento   = RTRIM(d.Cliente_ID),
           Cliente     = RTRIM(ISNULL(c.RazonSocial, '')),
           Membresia   = RTRIM(ISNULL(m.NombreMembresia, ISNULL(r.CodigoM, ''))),
           Registro    = RTRIM(d.NroRegistro),
           FechaInicio = CONVERT(date, r.FechaInicio),
           FechaFin    = CONVERT(date, r.FechaFin)
      FROM dbo.DetRegistroPeriodoClases d
      OUTER APPLY (SELECT TOP 1 x.CodigoM, x.FechaInicio, x.FechaFin, x.CodEmp
                     FROM dbo.RegistroPeriodoClases x
                    WHERE x.NroRegistro = d.NroRegistro
                    ORDER BY x.FechaInicio DESC) r
      LEFT JOIN dbo.Membresia m ON m.CodigoM = r.CodigoM
      LEFT JOIN dbo.Cliente c   ON c.Cliente_ID = d.Cliente_ID
     WHERE (r.CodEmp = @CodEmp OR r.CodEmp IS NULL)
       AND d.FechaIngreso >= @Desde AND d.FechaIngreso < DATEADD(DAY, 1, @Hasta)
       AND (@Filtro = ''
            OR c.RazonSocial LIKE '%' + @Filtro + '%'
            OR d.Cliente_ID LIKE '%' + @Filtro + '%'
            OR m.NombreMembresia LIKE '%' + @Filtro + '%')
     ORDER BY d.FechaIngreso, d.HoraIngreso;
END
GO

/* ---------- Historial de venta de productos (Detalle_Ventas + Productos) ---------- 
CREATE OR ALTER PROCEDURE dbo.sp_Consulta_HistorialVentaProductos
    @CodEmp varchar(2), @Desde date, @Hasta date, @Filtro varchar(100) = ''
AS
BEGIN
    SET NOCOUNT ON;
    SET @Filtro = LTRIM(RTRIM(ISNULL(@Filtro, '')));
    SELECT Fecha       = CONVERT(date, v.Fecha_Pedido),
           Comprobante = RTRIM(ISNULL(v.NroSerie, '')) + '-' + RTRIM(ISNULL(v.Nro_Documento, '')),
           Cliente     = RTRIM(ISNULL(v.RazonSocial, '')),
           Codigo      = RTRIM(d.Producto_ID),
           Producto    = RTRIM(COALESCE(pr.NombreProducto, d.Descripcion, '')),
           Cantidad    = CAST(ISNULL(d.Cantidad, 0) AS decimal(12,2)),
           Precio      = CAST(ISNULL(d.PrecioUnitario, 0) AS decimal(12,2)),
           Importe     = CAST(ISNULL(d.Importe, 0) AS decimal(12,2)),
           Estado      = RTRIM(ISNULL(v.Estado, ''))
      FROM dbo.Detalle_Ventas d
      INNER JOIN dbo.Cabecera_Ventas v ON v.Pedido_ID = d.Pedido_ID
      OUTER APPLY (SELECT TOP 1 p.NombreProducto
                     FROM dbo.Productos p
                    WHERE p.Producto_ID = d.Producto_ID
                      AND (p.CodEmp = @CodEmp OR p.CodEmp IS NULL)) pr
     WHERE v.CodEmp = @CodEmp
       AND v.Fecha_Pedido >= @Desde AND v.Fecha_Pedido < DATEADD(DAY, 1, @Hasta)
       AND (@Filtro = ''
            OR d.Producto_ID LIKE '%' + @Filtro + '%'
            OR pr.NombreProducto LIKE '%' + @Filtro + '%'
            OR d.Descripcion LIKE '%' + @Filtro + '%'
            OR v.RazonSocial LIKE '%' + @Filtro + '%')
     ORDER BY v.Fecha_Pedido, v.Pedido_ID, Producto;
END
GO

/* ---------- Historial de compras de mercaderia (Detalle_Registro_compra + Productos) ---------- 
CREATE OR ALTER PROCEDURE dbo.sp_Consulta_HistorialComprasMercaderia
    @CodEmp varchar(2), @Desde date, @Hasta date, @Filtro varchar(100) = ''
AS
BEGIN
    SET NOCOUNT ON;
    SET @Filtro = LTRIM(RTRIM(ISNULL(@Filtro, '')));
    SELECT Fecha       = CONVERT(date, r.FechaIngreso),
           Registro    = RTRIM(r.Registro_Compra_ID),
           Proveedor   = RTRIM(ISNULL(r.Proveedor, '')),
           Documento   = LTRIM(RTRIM(ISNULL(r.TipoDoc, '') + ' ' + RTRIM(ISNULL(r.NroSerie, ''))
                         + CASE WHEN ISNULL(r.NroSerie, '') = '' THEN '' ELSE '-' END + RTRIM(ISNULL(r.NroDocumento, '')))),
           Codigo      = RTRIM(d.Producto_ID),
           Producto    = RTRIM(ISNULL(pr.NombreProducto, '')),
           Cantidad    = CAST(ISNULL(d.Cantidad, 0) AS decimal(12,2)),
           PrecioCosto = CAST(ISNULL(d.PrecioCosto, 0) AS decimal(12,2)),
           Importe     = CAST(ISNULL(d.Importe, 0) AS decimal(12,2))
      FROM dbo.Detalle_Registro_compra d
      INNER JOIN dbo.Registro_de_Compra r ON r.Registro_Compra_ID = d.Registro_Compra_ID
      OUTER APPLY (SELECT TOP 1 p.NombreProducto
                     FROM dbo.Productos p
                    WHERE p.Producto_ID = d.Producto_ID
                      AND (p.CodEmp = @CodEmp OR p.CodEmp IS NULL)) pr
     WHERE r.CodEmp = @CodEmp
       AND r.FechaIngreso >= @Desde AND r.FechaIngreso < DATEADD(DAY, 1, @Hasta)
       AND (@Filtro = ''
            OR d.Producto_ID LIKE '%' + @Filtro + '%'
            OR pr.NombreProducto LIKE '%' + @Filtro + '%'
            OR r.Proveedor LIKE '%' + @Filtro + '%'
            OR r.NroDocumento LIKE '%' + @Filtro + '%')
     ORDER BY r.FechaIngreso, r.Registro_Compra_ID, Producto;
END
GO

/* ---------- Historial de cobranzas a clientes (DetalleCtasXCobrar de CtasXCobrar) ---------- 
CREATE OR ALTER PROCEDURE dbo.sp_Consulta_HistorialCobranzasClientes
    @CodEmp varchar(2), @Desde date, @Hasta date, @Filtro varchar(100) = ''
AS
BEGIN
    SET NOCOUNT ON;
    SET @Filtro = LTRIM(RTRIM(ISNULL(@Filtro, '')));
    SELECT Fecha     = CONVERT(date, d.FechaAmortizacion),
           Cuenta    = RTRIM(c.Cobro_ID),
           Pago      = d.Codigo,
           Documento = RTRIM(c.Cliente_ID),
           Cliente   = RTRIM(ISNULL(cl.RazonSocial, '')),
           Venta     = LTRIM(RTRIM(ISNULL(c.TipoDocumento, '') + ' ' + ISNULL(c.NroDocumento, ''))),
           Deuda     = CAST(ISNULL(d.MontoDeuda, 0) AS decimal(12,2)),
           Cobrado   = CAST(ISNULL(d.ACuenta, 0) AS decimal(12,2)),
           Saldo     = CAST(ISNULL(d.Saldo, 0) AS decimal(12,2)),
           Usuario   = LTRIM(RTRIM(ISNULL(p.Nombres, '') + ' ' + ISNULL(p.ApellidoPaterno, ''))),
           Estado    = RTRIM(ISNULL(c.CondicionCredito, ''))
      FROM dbo.DetalleCtasXCobrar d
      INNER JOIN dbo.CtasXCobrar c ON c.Cobro_ID = d.Cobro_ID
      LEFT JOIN dbo.Cliente cl     ON cl.Cliente_ID = c.Cliente_ID
      LEFT JOIN dbo.Personal p     ON p.Personal_ID = d.UsuarioMod
     WHERE (c.CodEmp = @CodEmp OR c.CodEmp IS NULL)
       AND d.FechaAmortizacion >= @Desde AND d.FechaAmortizacion < DATEADD(DAY, 1, @Hasta)
       AND (@Filtro = ''
            OR cl.RazonSocial LIKE '%' + @Filtro + '%'
            OR c.Cliente_ID LIKE '%' + @Filtro + '%'
            OR c.Cobro_ID LIKE '%' + @Filtro + '%')
     ORDER BY d.FechaAmortizacion, c.Cobro_ID, d.Codigo;
END
GO

/* ---------- Historial de pagos a proveedores (DetalleCtasXPagar de CtasXPagar) ---------- 
CREATE OR ALTER PROCEDURE dbo.sp_Consulta_HistorialPagosProveedores
    @CodEmp varchar(2), @Desde date, @Hasta date, @Filtro varchar(100) = ''
AS
BEGIN
    SET NOCOUNT ON;
    SET @Filtro = LTRIM(RTRIM(ISNULL(@Filtro, '')));
    SELECT Fecha     = CONVERT(date, d.FechaAmortizacion),
           Cuenta    = RTRIM(c.Pago_ID),
           Pago      = d.Codigo,
           Ruc       = RTRIM(ISNULL(pr.Ruc, '')),
           Proveedor = RTRIM(ISNULL(pr.RazonSocial, c.Proveedor_ID)),
           Documento = LTRIM(RTRIM(ISNULL(c.TipoDocumento, '') + ' ' + ISNULL(c.NroDocumento, ''))),
           Deuda     = CAST(ISNULL(d.MontoDeuda, 0) AS decimal(12,2)),
           Pagado    = CAST(ISNULL(d.ACuenta, 0) AS decimal(12,2)),
           Saldo     = CAST(ISNULL(d.Saldo, 0) AS decimal(12,2)),
           Usuario   = LTRIM(RTRIM(ISNULL(p.Nombres, '') + ' ' + ISNULL(p.ApellidoPaterno, ''))),
           Estado    = RTRIM(ISNULL(c.CondicionCredito, ''))
      FROM dbo.DetalleCtasXPagar d
      INNER JOIN dbo.CtasXPagar c ON c.Pago_ID = d.Pago_ID
      LEFT JOIN dbo.Proveedor pr  ON CONVERT(varchar(20), pr.Proveedor_ID) = c.Proveedor_ID
      LEFT JOIN dbo.Personal p    ON p.Personal_ID = d.UsuarioMod
     WHERE (c.CodEmp = @CodEmp OR c.CodEmp IS NULL)
       AND d.FechaAmortizacion >= @Desde AND d.FechaAmortizacion < DATEADD(DAY, 1, @Hasta)
       AND (@Filtro = ''
            OR pr.RazonSocial LIKE '%' + @Filtro + '%'
            OR pr.Ruc LIKE '%' + @Filtro + '%'
            OR c.NroDocumento LIKE '%' + @Filtro + '%')
     ORDER BY d.FechaAmortizacion, c.Pago_ID, d.Codigo;
END
GO

/* ---------- Historial de gastos diversos (GastosDiversos) ---------- 
CREATE OR ALTER PROCEDURE dbo.sp_Consulta_HistorialGastosDiversos
    @CodEmp varchar(2), @Desde date, @Hasta date, @Filtro varchar(100) = ''
AS
BEGIN
    SET NOCOUNT ON;
    SET @Filtro = LTRIM(RTRIM(ISNULL(@Filtro, '')));
    SELECT Fecha      = CONVERT(date, g.FechaGasto),
           Codigo     = RTRIM(CONVERT(varchar(20), g.CodigoGastos)),
           Concepto   = RTRIM(ISNULL(g.Concepto, '')),
           Referencia = RTRIM(ISNULL(g.GlosaRef, '')),
           Documento  = RTRIM(ISNULL(g.NroDocumento, '')),
           Detalle    = RTRIM(ISNULL(g.DetalleGasto, '')),
           Importe    = CAST(ISNULL(g.ImporteGasto, 0) AS decimal(12,2)),
           Usuario    = LTRIM(RTRIM(ISNULL(p.Nombres, '') + ' ' + ISNULL(p.ApellidoPaterno, '')))
      FROM dbo.GastosDiversos g
      LEFT JOIN dbo.Personal p ON p.Personal_ID = g.PersonalID
     WHERE (g.CodEmp = @CodEmp OR g.CodEmp IS NULL)
       AND g.FechaGasto >= @Desde AND g.FechaGasto < DATEADD(DAY, 1, @Hasta)
       AND (@Filtro = ''
            OR g.Concepto LIKE '%' + @Filtro + '%'
            OR g.GlosaRef LIKE '%' + @Filtro + '%'
            OR g.DetalleGasto LIKE '%' + @Filtro + '%'
            OR g.NroDocumento LIKE '%' + @Filtro + '%')
     ORDER BY g.FechaGasto, g.CodigoGastos;
END

GO
 */
public class _Procedimiento8 {
    
}
