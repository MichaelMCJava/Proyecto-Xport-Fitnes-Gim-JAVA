/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.registro.facade;

import com.registro.dao.AlmacenDAO;
import com.registro.dto.AlmacenDTO;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Capa de negocio de Almacén: delega en AlmacenDAO.
 *
 * @author Ing
 */
public class AlmacenFACADE {

    private final AlmacenDAO dao = new AlmacenDAO();

    public List<AlmacenDTO> ListaMovimientosDiarioProductosF(String CodEmp, LocalDateTime FechaIni, LocalDateTime FechaFin)
    {
        return dao.ListaMovimientosDiarioProductos(CodEmp, FechaIni, FechaFin);
    }

    public List<AlmacenDTO> ReporteExistenciasProductosF(String CodEmp, String Filtro)
    {
        return dao.ReporteExistenciasProductos(CodEmp, Filtro);
    }

    public AlmacenDTO ListaMontosExistenciasProductosF(String CodEmp, String Filtro)
    {
        return dao.ListaMontosExistenciasProductos(CodEmp, Filtro);
    }

    public List<AlmacenDTO> ListaInventarioXRangoFechasF(String CodEmp, LocalDateTime FechaIni, LocalDateTime FechaFin)
    {
        return dao.ListaInventarioXRangoFechas(CodEmp, FechaIni, FechaFin);
    }

    public boolean GeneraMovimientoDiaStockF(AlmacenDTO almacen)
    {
        return dao.GeneraMovimientoDiaStock(almacen);
    }

    public boolean GeneraAperturaInventarioInicialF(AlmacenDTO almacen)
    {
        return dao.GeneraAperturaInventarioInicial(almacen);
    }

    public boolean EliminaInventarioF(AlmacenDTO almacen)
    {
        return dao.EliminaInventario(almacen);
    }

    /** sp_Update_Stock_ArticulosXAlmacenes: deja el stock contado (CodAlmacen, CodProd, StockReal) de un artículo. */
    public boolean Update_Stock_ArticulosXAlmacenesF(AlmacenDTO almacen)
    {
        return dao.Update_Stock_ArticulosXAlmacenes(almacen);
    }

    /** sp_InsertaInventarioInconsistenciaStock: registra StockSistema / StockReal / Diferencia de un artículo. */
    public boolean InsertaInventarioInconsistenciaStockF(AlmacenDTO almacen)
    {
        return dao.InsertaInventarioInconsistenciaStock(almacen);
    }

    /**
     * Actualizar [F4] de ActualizarStockInventario: Update_Stock_ArticulosXAlmacenes + InsertaInventarioInconsistenciaStock
     * de todos los artículos en una sola transacción. Devuelve null si se grabó o el mensaje de error.
     */
    public String ActualizarStockInventarioF(List<AlmacenDTO> articulos)
    {
        return dao.ActualizarStockInventario(articulos);
    }

    /** Almacén principal de la empresa (sp_AlmacenPrincipalXEmpresa). */
    public int AlmacenPrincipalF(String CodEmp)
    {
        return dao.AlmacenPrincipal(CodEmp);
    }

    /** sp_ListaInventarioInconsistenciaStock: reporte de inconsistencias de la fecha. */
    public List<AlmacenDTO> ListaInventarioAjustesStockF(String CodEmp, LocalDateTime FechaInv)
    {
        return dao.ListaInventarioAjustesStock(CodEmp, FechaInv);
    }
}
