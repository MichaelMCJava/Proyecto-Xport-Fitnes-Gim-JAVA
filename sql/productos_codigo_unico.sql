-- =====================================================================================
-- Productos: el código (Producto_ID) no se puede repetir.
-- Red de seguridad para cuando dos terminales (web o WinForm) graban a la vez: la base de
-- datos rechaza un código repetido en lugar de guardar dos productos con el mismo código.
-- Ejecutar una vez en BDGimnasio.
-- =====================================================================================

-- 1) ¿Ya hay códigos repetidos? Si esta consulta devuelve filas, corríjalas antes del paso 2.
SELECT Producto_ID, COUNT(*) AS Veces
FROM Productos
GROUP BY Producto_ID
HAVING COUNT(*) > 1;
GO

-- 2) Índice único sobre Producto_ID (solo si la tabla no tiene ya una clave primaria o índice único en él)
IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes i
    JOIN sys.index_columns ic ON ic.object_id = i.object_id AND ic.index_id = i.index_id
    JOIN sys.columns c ON c.object_id = ic.object_id AND c.column_id = ic.column_id
    WHERE i.object_id = OBJECT_ID('dbo.Productos')
      AND i.is_unique = 1
      AND c.name = 'Producto_ID'
      AND (SELECT COUNT(*) FROM sys.index_columns x WHERE x.object_id = i.object_id AND x.index_id = i.index_id) = 1
)
BEGIN
    CREATE UNIQUE INDEX UX_Productos_Producto_ID ON dbo.Productos (Producto_ID);
    PRINT 'Se creó el índice único UX_Productos_Producto_ID.';
END
ELSE
    PRINT 'Productos.Producto_ID ya es único (clave primaria o índice único).';
GO
