package com.registro.facade;

import com.registro.dao.CreditosPendientesDAO;
import com.registro.dto.CreditosPendientesDTO;
import java.time.LocalDate;
import java.util.List;

/**
 * Ver Créditos Pendientes: puente entre CreditosPendientesBean / ReporteCreditosPendientesServlet
 * y CreditosPendientesDAO (sp_CtasXCobrar_Lista, sp_CtasXCobrar_Pagos, sp_ListaDetalleCtasXCobrarXNro).
 */
public class CreditosPendientesFACADE {

    CreditosPendientesDAO dao = new CreditosPendientesDAO();

    public List<CreditosPendientesDTO> Lista_CtasXCobrarF(String CodEmp, String Estado, String Filtro,
                                                          boolean PorFecha, LocalDate Desde, LocalDate Hasta)
    {
        return dao.Lista_CtasXCobrar(CodEmp, Estado, Filtro, PorFecha, Desde, Hasta);
    }

    public List<CreditosPendientesDTO.Pago> Pagos_CtasXCobrarF(String CodEmp, String Numero)
    {
        return dao.Pagos_CtasXCobrar(CodEmp, Numero);
    }

    public List<CreditosPendientesDTO.Producto> Productos_CtasXCobrarF(String PedidoId)
    {
        return dao.Productos_CtasXCobrar(PedidoId);
    }
}
