/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.registro.dto;

/**
 * SCRIPT SQL: Tipo de bien y Stock mínimo en el mantenimiento de productos (RegistrarProducto.xhtml).
 * CatalogoDAO.asignarComunes envía @TipoBien_ID y @StockMinimo a los tres procedimientos, así que
 * deben aceptar esos parámetros. Ejecutar en SQL Server antes de probar Grabar / Actualizar.

-- 1) Columna StockMinimo (solo si todavía no existe)
IF COL_LENGTH('dbo.Productos', 'StockMinimo') IS NULL
BEGIN
    ALTER TABLE dbo.Productos ADD StockMinimo real NULL CONSTRAINT DF_Productos_StockMinimo DEFAULT (0)
END
GO

-- 2) Insertar
IF EXISTS(SELECT * FROM SYSOBJECTS WHERE TYPE = 'P' AND NAME = 'sp_Insert_Productos')
BEGIN
DROP PROC sp_Insert_Productos
END
GO
CREATE proc sp_Insert_Productos
 @Producto_ID char(6),
 @NombreProducto VARCHAR(50),
 @EstadoProducto VARCHAR(10),
 @Categoria_ID int,
 @MarcaProducto_ID int,
 @Descripcion VARCHAR(100),
 @UnidadMedida VARCHAR(20),
 @StockFinal real,
 @PrecioCosto MONEY,
 @PrecioVenta MONEY,
 @PrecioLimite MONEY,
 @MargenUtil MONEY,
 @Peso real,
 @Imagen VARCHAR(150),
 @CodigoBarra VARCHAR(50),
 @CodEmp varchar(2),
 @TipoProd varchar(2),
 @TipoBien_ID varchar(3),
 @StockMinimo real = 0
as
BEGIN
SET NOCOUNT ON
SET XACT_ABORT ON
 BEGIN TRY
   BEGIN TRANSACTION

   INSERT INTO productos (Producto_ID, NombreProducto, EstadoProducto, Categoria_ID,
                          MarcaProducto_ID, Descripcion, UnidadMedida, StockFinal, PrecioCosto, PrecioVenta, PrecioLimite,
                          MargenUtil, Peso, Imagen, CodigoBarra, CodEmp, TipoProd, TipoBien_ID, StockMinimo)
   VALUES(@Producto_ID, @NombreProducto, @EstadoProducto, @Categoria_ID,
          @MarcaProducto_ID, @Descripcion, @UnidadMedida, @StockFinal, @PrecioCosto, @PrecioVenta, @PrecioLimite,
          @MargenUtil, @Peso, @Imagen, @CodigoBarra, @CodEmp, @TipoProd, @TipoBien_ID, ISNULL(@StockMinimo, 0))

   COMMIT TRANSACTION
   RETURN 0
 END TRY
 BEGIN CATCH
   IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION
   RETURN -1
 END CATCH
END
GO

-- 3) Actualizar con stock (producto sin ventas)
IF EXISTS(SELECT * FROM SYSOBJECTS WHERE TYPE = 'P' AND NAME = 'sp_Update_Productos')
BEGIN
DROP PROC sp_Update_Productos
END
GO
CREATE PROCEDURE sp_Update_Productos    
 @Producto_ID char(6),    
 @NombreProducto varchar(50),    
 @EstadoProducto varchar(10),    
 @Categoria_ID int,    
 @MarcaProducto_ID char(5),    
 @Descripcion varchar(100),    
 @UnidadMedida varchar(20),    
 @StockFinal real,    
 @PrecioCosto money,    
 @PrecioVenta money,    
 @PrecioLimite money,    
 @MargenUtil money,    
 @Peso real,    
 @Imagen varchar(150),    
 @CodigoBarra varchar(50),    
 @CodEmp varchar(2),    
 @TipoProd varchar(2),    
 @TipoBien_ID varchar(3) = NULL,   -- NULL: conserva el tipo de bien actual  
 @StockMinimo REAL,  
 @CodResp int          
AS    
BEGIN    

DECLARE @CodAlmacen INT      
DECLARE @CodProd INT     
DECLARE @FechaMovimiento DATETIME 
DECLARE @Hora AS VARCHAR(10)

SET NOCOUNT ON    
SET XACT_ABORT ON    
BEGIN TRY    
  BEGIN TRANSACTION   
 
SET @FechaMovimiento = (SELECT CAST(GETDATE()AS DATE))

SET @Hora=(SELECT CONVERT(CHAR(10),(SELECT GETDATE()),108))  
  

 IF NOT EXISTS(SELECT 1       
    FROM dbo.Detalle_Ventas        
    WHERE Producto_ID=@Producto_ID )    
 BEGIN              
 IF NOT EXISTS(SELECT 1       
    FROM dbo.Detalle_Registro_compra        
    WHERE Producto_ID=@Producto_ID)           
 BEGIN        
 IF NOT EXISTS(SELECT 1   
    FROM dbo.MovimientoDiaStock        
    WHERE idproducto=@Producto_ID        
      AND CodEmp=@CodEmp)       
 BEGIN   
        
 IF NOT EXISTS(SELECT 1    
    FROM dbo.InventarioAjustesStock        
    WHERE Producto_ID=@Producto_ID        
      AND CodEmpresa=@CodEmp)        
 BEGIN   
  UPDATE Productos    
  SET NombreProducto = @NombreProducto, EstadoProducto = @EstadoProducto, UnidadMedida = @UnidadMedida,    
      StockFinal = @StockFinal, PrecioCosto = @PrecioCosto, PrecioVenta = @PrecioVenta, PrecioLimite = @PrecioLimite,    
      MargenUtil = @MargenUtil, Peso = @Peso, Imagen = @Imagen, CodigoBarra = @CodigoBarra, TipoProd = @TipoProd,    
      TipoBien_ID = ISNULL(@TipoBien_ID, TipoBien_ID),StockMinimo=@StockMinimo   
  WHERE Producto_ID = @Producto_ID    
    AND CodEmp = @CodEmp    

 SET @CodAlmacen=(SELECT TOP 1 [Almacen_id]FROM [dbo].[Almacenes]WHERE [Codigo_Emp]=@CodEmp)   
  
UPDATE Detalle_Almacenes SET Stock=@StockFinal WHERE idproducto=@Producto_ID AND Almacen_id=@CodAlmacen        
  
 IF(@StockFinal>0)  
 BEGIN  
 DELETE FROM [Movimiento_Almacen]  
        WHERE CodEmp=@CodEmp     
		AND NroRegistro=@Producto_ID   
		AND idproducto=@Producto_ID  
  
	 INSERT INTO [Movimiento_Almacen]
	 ([idproducto],[FechaMovimiento],[TipoMovimiento],[Proveedor_Cliente],[CantIngreso],[PrecioCompra],[CantSalida],
	  [PrecioVenta],[Saldo],[NroRegistro],[CodEmp],[CodSede],[Hora],[OrdenMov],[CodResp])
	 VALUES( @CodProd,@FechaMovimiento,1,'Ingreso Interno',@StockFinal,@PrecioCosto,0,@PrecioCosto,@StockFinal,    
			 @CodProd,@CodEmp,'01',@Hora,'',@CodResp)      
	   END  
	  END   
	END  
	END  
	ELSE                
	BEGIN                
	UPDATE Productos    
  SET NombreProducto = @NombreProducto, EstadoProducto = @EstadoProducto, UnidadMedida = @UnidadMedida,    
      StockFinal = @StockFinal, PrecioCosto = @PrecioCosto, PrecioVenta = @PrecioVenta, PrecioLimite = @PrecioLimite,    
      MargenUtil = @MargenUtil, Peso = @Peso, Imagen = @Imagen, CodigoBarra = @CodigoBarra, TipoProd = @TipoProd,    
      TipoBien_ID = ISNULL(@TipoBien_ID, TipoBien_ID),StockMinimo=@StockMinimo   
  WHERE Producto_ID = @Producto_ID    
    AND CodEmp = @CodEmp            
   
	IF NOT EXISTS(SELECT 1 FROM dbo.Detalle_Almacenes              
		WHERE idproducto=@Producto_ID)     
	BEGIN       
  
    DECLARE @CodAlmacen2 INT

	DECLARE Micursor CURSOR FOR        
	SELECT DISTINCT Almacen_id FROM dbo.Almacenes        
        
	OPEN Micursor        
	FETCH NEXT FROM Micursor INTO @CodAlmacen2        
        
	WHILE @@FETCH_STATUS=0        
	BEGIN        
                     
	INSERT INTO dbo.Detalle_Almacenes([Almacen_id],[idproducto],[Stock],[Cant])      
    SELECT @CodAlmacen,Producto_ID,StockFinal,0 FROM dbo.Productos WHERE Producto_ID=@CodProd AND CodEmp=@CodEmp            
   
FETCH NEXT FROM Micursor INTO @CodAlmacen        
  END        
CLOSE Micursor        
DEALLOCATE Micursor          
  END      
END     
END
  COMMIT TRANSACTION    
  RETURN 0    
END TRY    
BEGIN CATCH    
  IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION;    
  THROW;    
END CATCH    
END    
  

GO

-- 4) Actualizar sin stock (producto con ventas: el stock se mueve con compras / ventas)
IF EXISTS(SELECT * FROM SYSOBJECTS WHERE TYPE = 'P' AND NAME = 'sp_Update_Productos2')
BEGIN
DROP PROC sp_Update_Productos2
END
GO
CREATE proc sp_Update_Productos2
 @Producto_ID char(6),
 @NombreProducto VARCHAR(50),
 @EstadoProducto VARCHAR(10),
 @Categoria_ID int,
 @MarcaProducto_ID char(5),
 @Descripcion VARCHAR(100),
 @UnidadMedida VARCHAR(20),
 @PrecioCosto MONEY,
 @PrecioVenta MONEY,
 @PrecioLimite MONEY,
 @MargenUtil MONEY,
 @Peso real,
 @Imagen VARCHAR(150),
 @CodigoBarra VARCHAR(50),
 @CodEmp varchar(2),
 @TipoProd varchar(2),
 @TipoBien_ID varchar(3),
 @StockMinimo real = 0
as
BEGIN
SET NOCOUNT ON
SET XACT_ABORT ON
 BEGIN TRY
   BEGIN TRANSACTION
   UPDATE productos SET NombreProducto = @NombreProducto, EstadoProducto = @EstadoProducto,
                        Categoria_ID = @Categoria_ID, MarcaProducto_ID = @MarcaProducto_ID,
                        Descripcion = @Descripcion, UnidadMedida = @UnidadMedida,
                        PrecioCosto = @PrecioCosto, PrecioVenta = @PrecioVenta, PrecioLimite = @PrecioLimite,
                        MargenUtil = @MargenUtil, Peso = @Peso, Imagen = @Imagen, CodigoBarra = @CodigoBarra,
                        TipoProd = @TipoProd, TipoBien_ID = @TipoBien_ID, StockMinimo = ISNULL(@StockMinimo, 0)
    WHERE Producto_ID = @Producto_ID
      AND CodEmp = @CodEmp

   COMMIT TRANSACTION
   RETURN 0
 END TRY
 BEGIN CATCH
   IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION
   RETURN -1
 END CATCH
END
GO

* IF EXISTS(SELECT * FROM SYSOBJECTS WHERE TYPE = 'P' AND NAME ='sp_UpdateProductosCategoriaMarca')
BEGIN
DROP PROC sp_UpdateProductosCategoriaMarca
   END
GO 
CREATE proc sp_UpdateProductosCategoriaMarca
@CodEmp varchar(2),
@CodProd char(6),
@Categoria_ID int,
@Marca_ID int
as

SET NOCOUNT ON
SET XACT_ABORT ON
BEGIN
  BEGIN TRY
  BEGIN TRANSACTION
  UPDATE [dbo].[Productos]SET [Categoria_ID]=@Categoria_ID,[MarcaProducto_ID]=@Marca_ID
  WHERE Producto_ID=@CodProd AND CodEmp=@CodEmp
  COMMIT TRANSACTION
   RETURN 0
  END TRY

  BEGIN CATCH
   IF @@TRANCOUNT > 0
  BEGIN
  ROLLBACK TRANSACTION
   END
   RETURN -1
  END CATCH
  END
GO

 */
public class _Procedimiento7 {

}
