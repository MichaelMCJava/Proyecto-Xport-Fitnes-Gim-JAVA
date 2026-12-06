-- =====================================================================================
-- Socios: actualizar (socios.xhtml -> ClienteBean.guardar -> ClienteDAO.actualizarCliente).
--
-- ClienteDAO llama a sp_Update_Clientes (el mismo del WinForm, Ven_Mante_ClientesD.Update_ClientesD)
-- con parámetros CON NOMBRE y envía @FechaCumpleaños SOLO si el procedimiento lo tiene.
--   - Sin ejecutar este script: el socio se actualiza igual (14 parámetros), pero NO la fecha de cumpleaños.
--   - Con este script: también se guarda la fecha de cumpleaños.
--
-- Misma lógica de Script/ActualizacionGimnasio6.sql del WinForm + @FechaCumpleaños (opcional, con valor por
-- defecto NULL; si llega NULL se conserva la fecha que ya tenía). El WinForm sigue funcionando igual.
-- Requiere la columna Cliente.FechaCumpleaños (sql/socios_fecha_cumpleanos.sql). Se puede ejecutar varias veces.
-- Después de ejecutarlo, reinicie Tomcat (la aplicación recuerda si el parámetro existe).
-- =====================================================================================

IF COL_LENGTH('dbo.Cliente', 'FechaCumpleaños') IS NULL
    ALTER TABLE dbo.Cliente ADD FechaCumpleaños DATE NULL;
GO

CREATE OR ALTER PROCEDURE sp_Update_Clientes
	@Cliente_ID VARCHAR(20),
	@RazonSocial VARCHAR (100),
	@Direccion VARCHAR (100) ,
	@Telefono varchar(20),
	@Estado varchar(10),
	@Telefono2 varchar(20),
	@Correo VARCHAR (100),
	@Sexo varchar(20),
	@RucDNI varchar(20),
	@TipoId varchar(10),
	@Foto varchar(100),
	@Contacto varchar(100),
	@TelefonoCont varchar(20),
	@HuellaDactilar VARBINARY(MAX),
	@FechaCumpleaños DATE = NULL
as
 begin transaction
  if(select count(*)
   from cliente
   where Cliente_ID=@Cliente_ID)<>0
  begin
   update cliente set RazonSocial=@RazonSocial,Direccion=@Direccion,Telefono=@Telefono,
						   Telefono2=@Telefono2,Correo=@Correo,Sexo=@Sexo,RucDNI=@RucDNI,TipoId=@TipoId,
						   Foto=@Foto,Contacto=@Contacto,TelefonoCont=@TelefonoCont ,
						   HuellaDactilar=ISNULL(@HuellaDactilar, HuellaDactilar),
						   FechaCumpleaños=ISNULL(@FechaCumpleaños, FechaCumpleaños)
   where Cliente_ID=@Cliente_ID
  end
  if @@error <>0
   begin
   rollback transaction
   return -1
   end
  else
   begin
   commit transaction
   return 0
   end
GO
