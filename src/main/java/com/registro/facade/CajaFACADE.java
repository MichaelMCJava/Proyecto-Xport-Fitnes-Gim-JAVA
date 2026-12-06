package com.registro.facade;

import com.registro.dao.CajaDAO;
import com.registro.dto.CajaDTO;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Fachada de apertura/cierre de caja (frm_GenerarAperturaCaja, frm_RegistrarCierreCaja).
 *
 * @author Ing
 */
public class CajaFACADE {

    CajaDAO dao = new CajaDAO();

    public CajaDTO ListaAcuentaPagoXFechasXTurnoF(String CodEmp, LocalDateTime FechaIni, LocalDateTime FechaFin, String Turno) {
        return dao.ListaAcuentaPagoXFechasXTurno(CodEmp, FechaIni, FechaFin, Turno);
    }

    public List<CajaDTO> ListaAperturaCierreCajaAbiertoF(String CodEmp) {
        return dao.ListaAperturaCierreCajaAbierto(CodEmp);
    }

    /** Primera caja abierta de la empresa, o null si no hay ninguna. */
    public CajaDTO CajaAbiertaF(String CodEmp) {
        List<CajaDTO> lista = dao.ListaAperturaCierreCajaAbierto(CodEmp);
        return lista.isEmpty() ? null : lista.get(0);
    }

    public boolean InsertAperturaCierreCajaF(CajaDTO apertura) {
        return dao.InsertAperturaCierreCaja(apertura);
    }

    public CajaDTO ListaAperturaCierreCajaXFechaTurnoF(String CodEmp, LocalDateTime FechaTurno) {
        return dao.ListaAperturaCierreCajaXFechaTurno(CodEmp, FechaTurno);
    }

    public List<CajaDTO> ListaCtasXCobrarAmortizadosXRangoFechasXTurnoF(String CodEmp, LocalDateTime FechaIni, LocalDateTime FechaFin, String Turno) {
        return dao.ListaCtasXCobrarAmortizadosXRangoFechasXTurno(CodEmp, FechaIni, FechaFin, Turno);
    }

    public CajaDTO ListaCobrosDiaXTurnoF(String CodEmp, LocalDateTime FechaTurno, int idAperturaCierre) {
        return dao.ListaCobrosDiaXTurno(CodEmp, FechaTurno, idAperturaCierre);
    }

    public CajaDTO ListaGastosDiaXTurnoF(String CodEmp, LocalDateTime FechaTurno, int idAperturaCierre) {
        return dao.ListaGastosDiaXTurno(CodEmp, FechaTurno, idAperturaCierre);
    }

    public CajaDTO ListaTurnoAbiertoF(String CodEmp, LocalDateTime FechaTurno) {
        return dao.ListaTurnoAbierto(CodEmp, FechaTurno);
    }

    public CajaDTO ListaTurnoDiaF(String CodEmp, LocalDateTime FechaTurno) {
        return dao.ListaTurnoDia(CodEmp, FechaTurno);
    }

    public double MontoVentaDiaXTurnoF(String CodEmp, LocalDateTime FechaTurno, String Turno) {
        return dao.MontoVentaDiaXTurno(CodEmp, FechaTurno, Turno);
    }

    public double MontoVentaDiaContadoXTurnoF(String CodEmp, LocalDateTime FechaTurno, String Turno) {
        return dao.MontoVentaDiaContadoXTurno(CodEmp, FechaTurno, Turno);
    }

    public double MontoVentaDiaCreditoXTurnoF(String CodEmp, LocalDateTime FechaTurno, String Turno) {
        return dao.MontoVentaDiaCreditoXTurno(CodEmp, FechaTurno, Turno);
    }

    public double MontoVentaDiaEfectivoXTurnoF(String CodEmp, LocalDateTime FechaTurno, String Turno) {
        return dao.MontoVentaDiaEfectivoXTurno(CodEmp, FechaTurno, Turno);
    }

    public double MontoVentaDiaDepositoXTurnoF(String CodEmp, LocalDateTime FechaTurno, String Turno) {
        return dao.MontoVentaDiaDepositoXTurno(CodEmp, FechaTurno, Turno);
    }

    /** Venta global, pagado (efectivo / otros medios) y crédito de CtasXCobrar del turno. */
    public CajaDTO MontosVentaTurnoF(String CodEmp, LocalDateTime FechaTurno, String Turno) {
        return dao.MontosVentaTurno(CodEmp, FechaTurno, Turno);
    }

    public CajaDTO MontosComplementariosXTurnoF(String CodEmp, LocalDateTime FechaTurno, String Turno) {
        return dao.MontosComplementariosXTurno(CodEmp, FechaTurno, Turno);
    }

    public boolean UpdateAperturaCierreCajaF(CajaDTO apertura) {
        return dao.UpdateAperturaCierreCaja(apertura);
    }

    public List<CajaDTO> Reporte_TicketCierreCajaF(String CodEmp, int idAperturaCierre) {
        return dao.Reporte_TicketCierreCaja(CodEmp, idAperturaCierre);
    }
}
