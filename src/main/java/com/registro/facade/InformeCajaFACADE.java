package com.registro.facade;

import com.registro.controller.FormasPagoVentaBean;
import com.registro.dao.CajaDAO;
import com.registro.dao.InformeCajaDAO;
import com.registro.dto.InformeCajaDTO;
import java.time.LocalDate;
import java.util.List;

/** Informe de Caja e Ingresos (rango de fechas desde / hasta). */
public class InformeCajaFACADE {

    private final InformeCajaDAO dao = new InformeCajaDAO();
    private final CajaDAO cajaDao = new CajaDAO();

    public List<InformeCajaDTO.Grupo> VentasAgrupadasF(String codEmp, LocalDate desde, LocalDate hasta) {
        return dao.VentasAgrupadas(codEmp, desde, hasta);
    }

    public List<InformeCajaDTO.Comprobante> ComprobantesF(String codEmp, LocalDate desde, LocalDate hasta) {
        return dao.Comprobantes(codEmp, desde, hasta);
    }

    public double[] CobrosDeudasAnterioresF(String codEmp, LocalDate desde, LocalDate hasta) {
        return dao.CobrosDeudasAnteriores(codEmp, desde, hasta);
    }

    public List<InformeCajaDTO.FormaPago> FormasPagoF(String codEmp, LocalDate desde, LocalDate hasta) {
        return dao.FormasPago(codEmp, desde, hasta);
    }

    /**
     * Turnos del rango (grilla "Consulta de turnos por días", como frm_ConsultaTurnosXDias).
     *  - Turnos abiertos: AperturaCierreCaja aún no tiene los gastos (se graban al cerrar); se consultan con
     *    sp_ListaGastosDiaXTurno, como en el cierre de caja.
     *  - A cada turno se le suman los pagos de sus ventas (misma fecha de turno y mismo turno), separados en
     *    efectivo, pago virtual, depósito, tarjeta, crédito y otros con FormasPagoVentaBean.tipo (la misma
     *    regla que usa la ventana de formas de pago del Punto de Venta).
     */
    public List<InformeCajaDTO.Turno> TurnosF(String codEmp, LocalDate desde, LocalDate hasta, String filtro) {
        List<InformeCajaDTO.Turno> turnos = dao.Turnos(codEmp, desde, hasta, filtro);
        for (InformeCajaDTO.Turno t : turnos) {
            if (t.isAbierta() && t.getFecha() != null) {
                t.setGastos(cajaDao.ListaGastosDiaXTurno(codEmp, t.getFecha().atStartOfDay(), t.getIdAperturaCierre()).getMonto());
            }
        }
        for (InformeCajaDTO.FormaPago p : dao.PagosXTurno(codEmp, desde, hasta)) {
            for (InformeCajaDTO.Turno t : turnos) {
                if (p.getFecha() != null && p.getFecha().equals(t.getFecha()) && p.getTurno().equals(t.getTurno())) {
                    t.sumarPago(FormasPagoVentaBean.tipo(p.getIdFormaPago(), p.getNombre()), p.getMonto());
                    break;   // si hubiera dos aperturas con el mismo turno y fecha, el pago va a la primera
                }
            }
        }
        return turnos;
    }
}
