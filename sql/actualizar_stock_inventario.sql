-- =====================================================================================
-- Actualizar Stock de Inventario (ActualizarStockInventario.xhtml -> ActualizarStockBean ->
-- AlmacenFACADE -> AlmacenDAO). Equivale a frm_Actualizar_Stock_InventarioXAlmacenes de
-- SistemaComercial: por cada artículo cuyo Stock Real difiere del Stock Sistema se llama
--   1) sp_Update_Stock_ArticulosXAlmacenes      (deja el stock contado)
--   2) sp_InsertaInventarioInconsistenciaStock  (registra la inconsistencia y el movimiento 12)
-- todo dentro de UNA transacción. El botón Reporte usa sp_ListaInventarioInconsistenciaStock.
--
-- Ejecutar completo en BDGimnasio. Reemplaza las versiones de _Procedimiento6.java, que tenían:
--   * sp_Update_Stock_ArticulosXAlmacenes: sumaba Detalle_Almacenes por Producto_ID (la columna es
--     idproducto) y, si el artículo no tenía fila en Detalle_Almacenes, dejaba StockFinal en NULL.
--   * sp_InsertaInventarioInconsistenciaStock: al recontar el mismo día ponía
--     Diferencia = StockSistema + StockReal (debe ser una resta) y, sin caja abierta
--     (FechaTurno NULL), no calculaba TotalCosto.
-- =====================================================================================

-- Almacén principal de la empresa (el primero), como sp_UpdateProductos de _Procedimiento7.
CREATE OR ALTER PROCEDURE dbo.sp_AlmacenPrincipalXEmpresa
    @CodEmp VARCHAR(2)
AS
BEGIN
    SET NOCOUNT ON;
    SELECT TOP 1 Almacen_id
      FROM dbo.Almacenes
     WHERE Codigo_Emp = @CodEmp
     ORDER BY Almacen_id;
END
GO

CREATE OR ALTER PROCEDURE dbo.sp_Update_Stock_ArticulosXAlmacenes   -- '1','000048',100
    @Almacen_id  VARCHAR(2),
    @Producto_ID VARCHAR(8),
    @Cantidad    REAL
AS
BEGIN
    SET NOCOUNT ON;
    SET XACT_ABORT ON;

    BEGIN TRY
        BEGIN TRANSACTION;

        IF EXISTS (SELECT 1 FROM dbo.Detalle_Almacenes
                    WHERE Almacen_id = @Almacen_id AND idproducto = @Producto_ID)
            UPDATE dbo.Detalle_Almacenes
               SET Stock = @Cantidad
             WHERE Almacen_id = @Almacen_id
               AND idproducto = @Producto_ID;
        ELSE
            INSERT INTO dbo.Detalle_Almacenes (Almacen_id, idproducto, Stock, Cant)
            VALUES (@Almacen_id, @Producto_ID, @Cantidad, 0);

        UPDATE dbo.Productos
           SET StockFinal = ISNULL((SELECT SUM(Stock) FROM dbo.Detalle_Almacenes
                                     WHERE idproducto = @Producto_ID), @Cantidad)
         WHERE Producto_ID = @Producto_ID;

        COMMIT TRANSACTION;
        RETURN 0;
    END TRY
    BEGIN CATCH
        IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION;
        DECLARE @ErrorMessage NVARCHAR(4000) = ERROR_MESSAGE();
        RAISERROR(@ErrorMessage, 16, 1);
        RETURN -1;
    END CATCH
END
GO

CREATE OR ALTER PROCEDURE dbo.sp_InsertaInventarioInconsistenciaStock
    @CodAlmacen   INT,
    @FechaInv     DATETIME,
    @Personal_ID  INT,
    @Responsable  VARCHAR(50),
    @Producto_ID  VARCHAR(8),
    @StockSistema REAL,
    @StockReal    REAL,
    @Diferencia   REAL,
    @Observacion  VARCHAR(500),
    @CodEmpresa   VARCHAR(2),
    @CodMod       INT = 0
AS
BEGIN
    SET NOCOUNT ON;
    SET XACT_ABORT ON;

    DECLARE @fechaturno  DATETIME,
            @turno       VARCHAR(2),
            @PrecioCosto MONEY,
            @Hora        VARCHAR(10),
            @StockFinal  REAL,
            @NroRegistro CHAR(10);

    SET @FechaInv    = CAST(@FechaInv AS DATE);
    SET @fechaturno  = (SELECT MAX(FechaTurno) FROM dbo.AperturaCierreCaja WHERE EstadoCaja = 'A');
    SET @turno       = (SELECT MAX(Turno)      FROM dbo.AperturaCierreCaja WHERE EstadoCaja = 'A');
    SET @PrecioCosto = ISNULL((SELECT PrecioCosto FROM dbo.Productos WHERE Producto_ID = @Producto_ID), 0);
    SET @Hora        = CONVERT(CHAR(10), GETDATE(), 108);

    BEGIN TRY
        BEGIN TRANSACTION;

        IF NOT EXISTS (SELECT 1 FROM dbo.InventarioAjustesStock
                        WHERE CodEmpresa = @CodEmpresa AND CodAlmacen = @CodAlmacen
                          AND FechaInv = @FechaInv AND Producto_ID = @Producto_ID)
        BEGIN
            INSERT INTO dbo.InventarioAjustesStock
                   (CodAlmacen, FechaInv, Personal_ID, Responsable, Producto_ID, StockSistema,
                    StockReal, Diferencia, PrecioCosto, Observacion, TotalCosto, CodEmpresa,
                    FechaTurno, Turno)
            VALUES (@CodAlmacen, @FechaInv, @Personal_ID, @Responsable, @Producto_ID, @StockSistema,
                    @StockReal, @Diferencia, @PrecioCosto, @Observacion, @StockReal * @PrecioCosto, @CodEmpresa,
                    @fechaturno, @turno);
        END
        ELSE
        BEGIN
            -- Recuento del mismo día: se conserva el StockSistema del primer conteo
            UPDATE dbo.InventarioAjustesStock
               SET StockReal   = @StockReal,
                   Diferencia  = @StockReal - StockSistema,
                   Observacion = @Observacion,
                   Personal_ID = @Personal_ID,
                   Responsable = @Responsable,
                   TotalCosto  = @StockReal * PrecioCosto
             WHERE CodEmpresa = @CodEmpresa AND CodAlmacen = @CodAlmacen
               AND FechaInv = @FechaInv AND Producto_ID = @Producto_ID;
        END

        -- Movimiento de almacén 12 'Actualizacion de Stock' (el stock ya fue actualizado)
        IF (@Diferencia <> 0)
        BEGIN
            SET @StockFinal = (SELECT StockFinal FROM dbo.Productos WHERE Producto_ID = @Producto_ID);

            SET @NroRegistro = RIGHT('00000000' + CAST(ISNULL(
                                   (SELECT MAX(TRY_CAST(NroRegistro AS INT)) FROM dbo.Movimiento_Almacen
                                     WHERE TipoMovimiento = 12 AND idproducto = @Producto_ID), 0) + 1 AS VARCHAR(10)), 8);

            INSERT INTO dbo.Movimiento_Almacen
                   (idproducto, FechaMovimiento, TipoMovimiento, Proveedor_Cliente, CantIngreso, PrecioCompra,
                    CantSalida, PrecioVenta, Saldo, NroRegistro, CodEmp, CodSede, Hora, OrdenMov, CodResp)
            VALUES (@Producto_ID, @FechaInv, 12, 'Actualizacion de Stock', @StockFinal, @PrecioCosto,
                    0, @PrecioCosto, @StockFinal, @NroRegistro, @CodEmpresa, '01', @Hora, '', @Personal_ID);
        END

        COMMIT TRANSACTION;
        RETURN 0;
    END TRY
    BEGIN CATCH
        IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION;
        DECLARE @ErrorMessage NVARCHAR(4000) = ERROR_MESSAGE();
        RAISERROR(@ErrorMessage, 16, 1);
        RETURN -1;
    END CATCH
END
GO

-- Reporte de inconsistencias de stock de una fecha (botón Reporte), como el de SistemaComercial.
CREATE OR ALTER PROCEDURE dbo.sp_ListaInventarioInconsistenciaStock   -- '01','2026-11-29'
    @CodEmp   VARCHAR(2),
    @FechaInv DATETIME
AS
BEGIN
    SET NOCOUNT ON;

    SELECT IAS.CodAlmacen,
           IAS.FechaInv,
           IAS.Personal_ID,
           IAS.Responsable,
           IAS.Producto_ID,
           P.Descripcion,
           IAS.StockSistema,
           IAS.StockReal,
           IAS.Diferencia,
           ISNULL(IAS.PrecioCosto, 0)                    AS PrecioCosto,
           ISNULL(IAS.Diferencia * IAS.PrecioCosto, 0)   AS Monto,
           ISNULL(IAS.TotalCosto, 0)                     AS TotalCosto,
           IAS.Observacion
      FROM dbo.InventarioAjustesStock IAS
     INNER JOIN dbo.Productos P ON IAS.Producto_ID = P.Producto_ID
     WHERE IAS.CodEmpresa = @CodEmp
       AND CAST(IAS.FechaInv AS DATE) = CAST(@FechaInv AS DATE)
     ORDER BY P.Descripcion;
END
GO
