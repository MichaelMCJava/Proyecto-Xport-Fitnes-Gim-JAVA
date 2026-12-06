package com.registro.dao;

import com.registro.config.ConexionBD;
import com.registro.controller.FormasPagoVentaBean;
import com.registro.dto.CajaDTO;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Apertura y cierre de caja (tabla AperturaCierreCaja).
 * Mismos procedimientos que usan frm_GenerarAperturaCaja y frm_RegistrarCierreCaja de SisdataGimnasio
 * (ver _Procedimiento3.java y Script/ActualizacionGimnasio7_Procedimientos.sql).
 *
 * @author Ing
 */
public class CajaDAO {

    // ---------------------------------------------------------
    // Utilitarios
    // ---------------------------------------------------------

    private static Timestamp ts(LocalDateTime fecha) {
        return fecha == null ? null : Timestamp.valueOf(fecha);
    }

    private static LocalDateTime fecha(ResultSet rs, String columna) throws SQLException {
        Timestamp t = rs.getTimestamp(columna);
        return t == null ? null : t.toLocalDateTime();
    }

    private static String texto(ResultSet rs, String columna) throws SQLException {
        String s = rs.getString(columna);
        return s == null ? "" : s.trim();
    }

    /** Ejecuta un SP que devuelve una sola columna "Monto" (cast decimal). 0 si no hay filas. */
    private double monto(String sp, Object... parametros) {
        String sql = "{call " + sp + "(" + "?,".repeat(parametros.length).replaceAll(",$", "") + ")}";
        try (Connection cn = ConexionBD.obtenerConexion();
             CallableStatement cs = cn.prepareCall(sql)) {
            for (int i = 0; i < parametros.length; i++) {
                Object p = parametros[i];
                if (p instanceof LocalDateTime) cs.setTimestamp(i + 1, ts((LocalDateTime) p));
                else if (p instanceof Integer) cs.setInt(i + 1, (Integer) p);
                else cs.setString(i + 1, p == null ? null : p.toString());
            }
            try (ResultSet rs = cs.executeQuery()) {
                if (rs.next()) return rs.getDouble(1);
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return 0;
    }

    // ---------------------------------------------------------
    // Consultas
    // ---------------------------------------------------------

    /** sp_ListaAcuentaPagoXFechasXTurno: monto cobrado a cuenta entre fechas y por turno. */
    public CajaDTO ListaAcuentaPagoXFechasXTurno(String CodEmp, LocalDateTime FechaIni, LocalDateTime FechaFin, String Turno) {
        String sql = "{call sp_ListaAcuentaPagoXFechasXTurno(?,?,?,?)}";
        try (Connection cn = ConexionBD.obtenerConexion();
             CallableStatement cs = cn.prepareCall(sql)) {
            cs.setString(1, CodEmp);
            cs.setTimestamp(2, ts(FechaIni));
            cs.setTimestamp(3, ts(FechaFin));
            cs.setString(4, Turno);
            try (ResultSet rs = cs.executeQuery()) {
                if (rs.next()) {
                    CajaDTO item = new CajaDTO();
                    item.setAcuentaPago(texto(rs, "AcuentaPago"));
                    return item;
                }
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return null;
    }

    /** sp_ListaAperturaCierreCajaAbierto: caja(s) con EstadoCaja = 'A'. */
    public List<CajaDTO> ListaAperturaCierreCajaAbierto(String CodEmp) {
        List<CajaDTO> lista = new ArrayList<>();
        String sql = "{call sp_ListaAperturaCierreCajaAbierto(?)}";
        try (Connection cn = ConexionBD.obtenerConexion();
             CallableStatement cs = cn.prepareCall(sql)) {
            cs.setString(1, CodEmp);
            try (ResultSet rs = cs.executeQuery()) {
                while (rs.next()) {
                    CajaDTO item = new CajaDTO();
                    item.setidAperturaCierre(rs.getInt("idAperturaCierre"));
                    item.setFechaTurno(fecha(rs, "FechaTurno"));
                    item.setFechaCaja(fecha(rs, "FechaCaja"));
                    item.setHoraIni(texto(rs, "HoraIni"));
                    item.setCodResp(rs.getInt("CodResp"));
                    item.setMontoInicial(rs.getDouble("MontoInicial"));
                    item.setVentaDia(rs.getDouble("VentaDia"));
                    item.setVentaContado(rs.getDouble("VentaContado"));
                    item.setVentaCredito(rs.getDouble("VentaCredito"));
                    item.setVentaEfectivo(rs.getDouble("VentaEfectivo"));
                    item.setVentaDeposito(rs.getDouble("VentaDeposito"));
                    item.setTotalPagos(rs.getDouble("TotalPagos"));
                    item.setTotalGastos(rs.getDouble("TotalGastos"));
                    item.setTotalIngEfectivo(rs.getDouble("TotalIngEfectivo"));
                    item.setHoraCierre(texto(rs, "HoraCierre"));
                    item.setEstadoCaja(texto(rs, "EstadoCaja"));
                    item.setEfectivoActual(rs.getDouble("EfectivoActual"));
                    item.setTurno(texto(rs, "Turno"));
                    item.setCodEmp(texto(rs, "CodEmp"));
                    lista.add(item);
                }
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return lista;
    }

    /** sp_ListaAperturaCierreCajaXFechaTurno: responsables y turnos de una fecha. */
    public CajaDTO ListaAperturaCierreCajaXFechaTurno(String CodEmp, LocalDateTime FechaTurno) {
        String sql = "{call sp_ListaAperturaCierreCajaXFechaTurno(?,?)}";
        try (Connection cn = ConexionBD.obtenerConexion();
             CallableStatement cs = cn.prepareCall(sql)) {
            cs.setString(1, CodEmp);
            cs.setTimestamp(2, ts(FechaTurno));
            try (ResultSet rs = cs.executeQuery()) {
                if (rs.next()) {
                    CajaDTO item = new CajaDTO();
                    item.setCodResp(rs.getInt("CodResp"));
                    item.setNombres(texto(rs, "Nombres"));
                    item.setTurno(texto(rs, "Turno"));
                    item.setNomTurno(texto(rs, "NomTurno"));
                    return item;
                }
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return null;
    }

    /** sp_ListaCtasXCobrarAmortizadosXRangoFechasXTurno. */
    public List<CajaDTO> ListaCtasXCobrarAmortizadosXRangoFechasXTurno(String CodEmp, LocalDateTime FechaIni, LocalDateTime FechaFin, String Turno) {
        List<CajaDTO> lista = new ArrayList<>();
        String sql = "{call sp_ListaCtasXCobrarAmortizadosXRangoFechasXTurno(?,?,?,?)}";
        try (Connection cn = ConexionBD.obtenerConexion();
             CallableStatement cs = cn.prepareCall(sql)) {
            cs.setString(1, CodEmp);
            cs.setTimestamp(2, ts(FechaIni));
            cs.setTimestamp(3, ts(FechaFin));
            cs.setString(4, Turno);
            try (ResultSet rs = cs.executeQuery()) {
                while (rs.next()) {
                    CajaDTO item = new CajaDTO();
                    item.setCobro_ID(texto(rs, "Cobro_ID"));
                    item.setCliente_ID(texto(rs, "Cliente_ID"));
                    item.setRazonSocial(texto(rs, "RazonSocial"));
                    item.setNroRegistro(texto(rs, "NroRegistro"));
                    item.setFechaEmi(fecha(rs, "FechaEmi"));
                    item.setTipoDocumento(texto(rs, "TipoDocumento"));
                    item.setNroDocumento(texto(rs, "NroDocumento"));
                    item.setMonto(rs.getDouble("Monto"));
                    item.setNroDias(rs.getInt("NroDias"));
                    item.setCodResp(rs.getInt("Personal_ID"));
                    item.setSaldoCredito(rs.getDouble("SaldoCredito"));
                    item.setCondicionCredito(rs.getDouble("CondicionCredito"));
                    item.setFechaVenc(fecha(rs, "FechaVenc"));
                    lista.add(item);
                }
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return lista;
    }

    /** sp_ListaCobrosDiaXTurno(@FechaTurno, @idAperturaCierre, @CodEmp): total cobranza del turno. */
    public CajaDTO ListaCobrosDiaXTurno(String CodEmp, LocalDateTime FechaTurno, int idAperturaCierre) {
        CajaDTO item = new CajaDTO();
        item.setMonto(monto("sp_ListaCobrosDiaXTurno", FechaTurno, idAperturaCierre, CodEmp));
        return item;
    }

    /** sp_ListaGastosDiaXTurno(@FechaTurno, @idAperturaCierre, @CodEmp): total gastos del turno. */
    public CajaDTO ListaGastosDiaXTurno(String CodEmp, LocalDateTime FechaTurno, int idAperturaCierre) {
        CajaDTO item = new CajaDTO();
        item.setMonto(monto("sp_ListaGastosDiaXTurno", FechaTurno, idAperturaCierre, CodEmp));
        return item;
    }

    /** sp_ListaTurnoAbierto: turno abierto hasta la fecha indicada. */
    public CajaDTO ListaTurnoAbierto(String CodEmp, LocalDateTime FechaTurno) {
        String sql = "{call sp_ListaTurnoAbierto(?,?)}";
        try (Connection cn = ConexionBD.obtenerConexion();
             CallableStatement cs = cn.prepareCall(sql)) {
            cs.setString(1, CodEmp);
            cs.setTimestamp(2, ts(FechaTurno));
            try (ResultSet rs = cs.executeQuery()) {
                if (rs.next()) {
                    CajaDTO item = new CajaDTO();
                    item.setidAperturaCierre(rs.getInt("idAperturaCierre"));
                    item.setFechaTurno(fecha(rs, "FechaTurno"));
                    item.setFechaCaja(fecha(rs, "FechaCaja"));
                    item.setHoraIni(texto(rs, "HoraIni"));
                    item.setCodResp(rs.getInt("CodResp"));
                    item.setNombres(texto(rs, "Nombres"));
                    item.setMontoInicial(rs.getDouble("MontoInicial"));
                    item.setTotalPagos(rs.getDouble("TotalPagos"));
                    item.setTotalGastos(rs.getDouble("TotalGastos"));
                    item.setTotalIngEfectivo(rs.getDouble("TotalIngEfectivo"));
                    item.setHoraCierre(texto(rs, "HoraCierre"));
                    item.setEstadoCaja(texto(rs, "EstadoCaja"));
                    item.setEfectivoActual(rs.getDouble("EfectivoActual"));
                    item.setTurno(texto(rs, "Turno"));
                    return item;
                }
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return null;
    }

    /** sp_ListaTurnoDia: siguiente número de turno del día (MAX(Turno)+1, o '1'). */
    public CajaDTO ListaTurnoDia(String CodEmp, LocalDateTime FechaTurno) {
        String sql = "{call sp_ListaTurnoDia(?,?)}";
        try (Connection cn = ConexionBD.obtenerConexion();
             CallableStatement cs = cn.prepareCall(sql)) {
            cs.setString(1, CodEmp);
            cs.setTimestamp(2, ts(FechaTurno));
            try (ResultSet rs = cs.executeQuery()) {
                if (rs.next()) {
                    CajaDTO item = new CajaDTO();
                    item.setTurno(texto(rs, "Turno"));
                    return item;
                }
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return null;
    }

    // ---------------------------------------------------------
    // Montos de venta del turno (frm_RegistrarCierreCaja)
    // ---------------------------------------------------------

    /** sp_lista_Monto_VentaDiaXTurno: total venta del turno. */
    public double MontoVentaDiaXTurno(String CodEmp, LocalDateTime FechaTurno, String Turno) {
        return monto("sp_lista_Monto_VentaDiaXTurno", CodEmp, FechaTurno, Turno);
    }

    /** sp_lista_Monto_VentaDiaContadoXTurno: ventas al contado del turno. */
    public double MontoVentaDiaContadoXTurno(String CodEmp, LocalDateTime FechaTurno, String Turno) {
        return monto("sp_lista_Monto_VentaDiaContadoXTurno", CodEmp, FechaTurno, Turno);
    }

    /** sp_lista_Monto_VentaDiaCreditoXTurno: ventas al crédito del turno. */
    public double MontoVentaDiaCreditoXTurno(String CodEmp, LocalDateTime FechaTurno, String Turno) {
        return monto("sp_lista_Monto_VentaDiaCreditoXTurno", CodEmp, FechaTurno, Turno);
    }

    /** sp_lista_Monto_VentaDiaEfectivoXTurno: ventas en efectivo del turno. */
    public double MontoVentaDiaEfectivoXTurno(String CodEmp, LocalDateTime FechaTurno, String Turno) {
        return monto("sp_lista_Monto_VentaDiaEfectivoXTurno", CodEmp, FechaTurno, Turno);
    }

    /** sp_lista_Monto_VentaDiaDepositoXTurno: ventas con tarjeta o depósito del turno. */
    public double MontoVentaDiaDepositoXTurno(String CodEmp, LocalDateTime FechaTurno, String Turno) {
        return monto("sp_lista_Monto_VentaDiaDepositoXTurno", CodEmp, FechaTurno, Turno);
    }

    // ---------------------------------------------------------
    // Venta del turno: global, pagado y crédito (CtasXCobrar)
    // ---------------------------------------------------------

    /**
     * Montos de venta del turno para el cierre de caja, con ventas al crédito y pagos mixtos:
     *  - VentaDia      = venta GLOBAL: suma de Cabecera_Ventas.Total (no anuladas) del turno.
     *  - VentaCredito  = la diferencia que quedó a crédito: CtasXCobrar.Monto de cada venta,
     *                    relacionada por CtasXCobrar.NroRegistro = Cabecera_Ventas.Pedido_ID.
     *                    (Venta CREDITO sin cuenta por cobrar, de datos antiguos: su total.)
     *  - VentaContado  = lo PAGADO de esas ventas = VentaDia - VentaCredito.
     *  - VentaEfectivo = parte pagada en efectivo (filas Efectivo de DetalleFormasPago, sin el vuelto).
     *  - VentaDeposito = parte pagada con otros medios (pago virtual, tarjeta, depósito, nota de crédito...).
     * Las filas Crédito/Deuda de DetalleFormasPago no se suman: el crédito sale de CtasXCobrar.
     * Una venta sin filas en DetalleFormasPago se reparte por Cabecera_Ventas.FormaPago (EFECTIVO / otro).
     * Así, al cuadrar caja: Efectivo + Depósito = Contado (lo pagado) y Contado + Crédito = Venta global.
     */
    public CajaDTO MontosVentaTurno(String CodEmp, LocalDateTime FechaTurno, String Turno) {
        CajaDTO r = new CajaDTO();
        if (FechaTurno == null) return r;
        Timestamp desde = ts(FechaTurno.toLocalDate().atStartOfDay());
        Timestamp hasta = ts(FechaTurno.toLocalDate().plusDays(1).atStartOfDay());
        String ventasTurno = " FROM dbo.Cabecera_Ventas v"
                + " WHERE v.CodEmp = ? AND v.FechaTurno >= ? AND v.FechaTurno < ? AND RTRIM(ISNULL(v.Turno, '')) = ?"
                + " AND UPPER(LTRIM(ISNULL(v.Estado, ''))) NOT LIKE 'ANUL%'";

        // 1. Una fila por venta: total, crédito en CtasXCobrar, condición y forma de pago de la cabecera
        String sqlVentas = "SELECT Pedido_ID = RTRIM(v.Pedido_ID), Total = ISNULL(v.Total, 0),"
                + " CondPago = UPPER(RTRIM(ISNULL(v.CondPago, ''))), FormaPago = UPPER(RTRIM(ISNULL(v.FormaPago, ''))),"
                + " CxC = (SELECT SUM(ISNULL(c.Monto, 0)) FROM dbo.CtasXCobrar c"
                + "        WHERE c.NroRegistro = v.Pedido_ID AND c.CodEmp = v.CodEmp)"
                + ventasTurno;
        // 2. Formas de pago de esas ventas
        String sqlPagos = "SELECT Pedido_ID = RTRIM(f.Pedido_ID), IDFormaPago = RTRIM(ISNULL(f.IDFormaPago, '')),"
                + " Nombre = RTRIM(ISNULL(f.FormaPago, '')), Monto = SUM(ISNULL(f.MontoReal, 0))"
                + " FROM dbo.DetalleFormasPago f"
                + " WHERE f.CodEmp = ? AND f.Pedido_ID IN (SELECT v.Pedido_ID" + ventasTurno + ")"
                + " GROUP BY RTRIM(f.Pedido_ID), RTRIM(ISNULL(f.IDFormaPago, '')), RTRIM(ISNULL(f.FormaPago, ''))";

        java.util.Map<String, double[]> ventas = new java.util.LinkedHashMap<>();   // {total, credito, efectivoCab}
        java.util.Map<String, double[]> pagos = new java.util.HashMap<>();          // {efectivo, otros}
        try (Connection cn = ConexionBD.obtenerConexion()) {
            try (PreparedStatement ps = cn.prepareStatement(sqlVentas)) {
                filtroTurno(ps, CodEmp, desde, hasta, Turno);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        double total = rs.getDouble("Total");
                        double cxc = rs.getDouble("CxC");
                        boolean sinCxC = rs.wasNull();
                        double credito = !sinCxC ? cxc : ("CREDITO".equals(texto(rs, "CondPago")) ? total : 0);
                        credito = Math.max(0, Math.min(total, credito));
                        ventas.put(texto(rs, "Pedido_ID"),
                                new double[] { total, credito, "EFECTIVO".equals(texto(rs, "FormaPago")) ? 1 : 0 });
                    }
                }
            }
            try (PreparedStatement ps = cn.prepareStatement(sqlPagos)) {
                ps.setString(1, CodEmp);
                ps.setString(2, CodEmp);
                ps.setTimestamp(3, desde);
                ps.setTimestamp(4, hasta);
                ps.setString(5, Turno == null ? "" : Turno.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String tipo = FormasPagoVentaBean.tipo(texto(rs, "IDFormaPago"), texto(rs, "Nombre"));
                        if ("credito".equals(tipo)) continue;          // el crédito sale de CtasXCobrar
                        double[] p = pagos.computeIfAbsent(texto(rs, "Pedido_ID"), k -> new double[2]);
                        if ("efectivo".equals(tipo)) p[0] += rs.getDouble("Monto");
                        else p[1] += rs.getDouble("Monto");
                    }
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudieron calcular las ventas del turno: " + ex.getMessage(), ex);
        }

        double ventaDia = 0, credito = 0, efectivo = 0, otros = 0;
        for (java.util.Map.Entry<String, double[]> e : ventas.entrySet()) {
            double[] v = e.getValue();
            double pagado = v[0] - v[1];
            ventaDia += v[0];
            credito += v[1];
            double[] p = pagos.get(e.getKey());
            if (p != null && p[0] + p[1] > 0) {
                // Lo pagado según sus formas de pago (como máximo lo pagado de la venta)
                double ef = Math.min(p[0], pagado);
                efectivo += ef;
                otros += Math.max(0, Math.min(p[1], pagado - ef));
            } else if (v[2] == 1) {
                efectivo += pagado;
            } else {
                otros += pagado;
            }
        }
        r.setVentaDia(redondear(ventaDia));
        r.setVentaCredito(redondear(credito));
        r.setVentaContado(redondear(ventaDia - credito));
        r.setVentaEfectivo(redondear(efectivo));
        r.setVentaDeposito(redondear(otros));
        return r;
    }

    private static double redondear(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    // ---------------------------------------------------------
    // Montos complementarios del turno (campos nuevos de AperturaCierreCaja)
    // ---------------------------------------------------------

    /**
     * Montos que se graban al cerrar el turno en las columnas nuevas de AperturaCierreCaja:
     * PagoVirtual, VentaTarjeta, VentaTarjetaCom (tarjeta con comisión = DetalleFormasPago.MontoInc),
     * VentaNotaCred (pagado con nota de crédito), VentaAnulada y TotDctosAnul (comprobantes anulados).
     * Las formas de pago se clasifican igual que en el Punto de Venta (FormasPagoVentaBean.tipo).
     */
    public CajaDTO MontosComplementariosXTurno(String CodEmp, LocalDateTime FechaTurno, String Turno) {
        CajaDTO item = new CajaDTO();
        if (FechaTurno == null) return item;
        Timestamp desde = ts(FechaTurno.toLocalDate().atStartOfDay());
        Timestamp hasta = ts(FechaTurno.toLocalDate().plusDays(1).atStartOfDay());
        String filtro = " WHERE v.CodEmp = ? AND v.FechaTurno >= ? AND v.FechaTurno < ? AND RTRIM(ISNULL(v.Turno, '')) = ?";
        String anulada = " UPPER(LTRIM(ISNULL(v.Estado, ''))) LIKE 'ANUL%'";

        String sqlPagos = "SELECT IDFormaPago = RTRIM(ISNULL(f.IDFormaPago, '')), Nombre = RTRIM(ISNULL(f.FormaPago, '')),"
                + " Monto = SUM(ISNULL(f.MontoReal, 0)), MontoCom = SUM(ISNULL(f.MontoInc, ISNULL(f.MontoReal, 0)))"
                + " FROM dbo.DetalleFormasPago f"
                + " INNER JOIN dbo.Cabecera_Ventas v ON v.Pedido_ID = f.Pedido_ID AND v.CodEmp = f.CodEmp"
                + filtro + " AND NOT" + anulada
                + " GROUP BY RTRIM(ISNULL(f.IDFormaPago, '')), RTRIM(ISNULL(f.FormaPago, ''))";
        String sqlAnuladas = "SELECT Cantidad = COUNT(*), Monto = SUM(ISNULL(v.Total, 0))"
                + " FROM dbo.Cabecera_Ventas v" + filtro + " AND" + anulada;

        try (Connection cn = ConexionBD.obtenerConexion()) {
            double virtual = 0, tarjeta = 0, tarjetaCom = 0, nota = 0;
            try (PreparedStatement ps = cn.prepareStatement(sqlPagos)) {
                filtroTurno(ps, CodEmp, desde, hasta, Turno);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String tipo = FormasPagoVentaBean.tipo(texto(rs, "IDFormaPago"), texto(rs, "Nombre"));
                        double m = rs.getDouble("Monto");
                        switch (tipo) {
                            case "virtual": virtual += m; break;
                            case "nota":    nota += m; break;
                            case "tarjeta": tarjeta += m; tarjetaCom += rs.getDouble("MontoCom"); break;
                            default: break;
                        }
                    }
                }
            }
            item.setPagoVirtual(virtual);
            item.setVentaTarjeta(tarjeta);
            item.setVentaTarjetaCom(tarjetaCom);
            item.setVentaNotaCred(nota);

            try (PreparedStatement ps = cn.prepareStatement(sqlAnuladas)) {
                filtroTurno(ps, CodEmp, desde, hasta, Turno);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        item.setTotDctosAnul(rs.getInt("Cantidad"));
                        item.setVentaAnulada(rs.getDouble("Monto"));
                    }
                }
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return item;
    }

    private static void filtroTurno(PreparedStatement ps, String CodEmp, Timestamp desde, Timestamp hasta,
                                    String Turno) throws SQLException {
        ps.setString(1, CodEmp);
        ps.setTimestamp(2, desde);
        ps.setTimestamp(3, hasta);
        ps.setString(4, Turno == null ? "" : Turno.trim());
    }

    /** Lee una columna que el SP puede no devolver todavía (script de BD sin actualizar): 0 si no está. */
    private static double opcional(ResultSet rs, String columna) throws SQLException {
        ResultSetMetaData md = rs.getMetaData();
        for (int i = 1; i <= md.getColumnCount(); i++) {
            if (columna.equalsIgnoreCase(md.getColumnLabel(i))) return rs.getDouble(i);
        }
        return 0;
    }

    // ---------------------------------------------------------
    // Grabar
    // ---------------------------------------------------------

    /**
     * sp_InsertAperturaCierreCaja (24 parámetros: CodEmp ... Turno + VentaNotaCred, VentaAnulada, TotDctosAnul,
     * PagoVirtual, VentaTarjeta, VentaTarjetaCom). El SP devuelve SELECT 0 AS RESULT.
     */
    public boolean InsertAperturaCierreCaja(CajaDTO a) {
        String sql = "{call sp_InsertAperturaCierreCaja(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)}";
        try (Connection cn = ConexionBD.obtenerConexion();
             CallableStatement cs = cn.prepareCall(sql)) {
            cs.setString(1, a.getCodEmp());
            cs.setTimestamp(2, ts(a.getFechaTurno()));
            cs.setTimestamp(3, ts(a.getFechaCaja()));
            cs.setString(4, a.getHoraIni());
            cs.setInt(5, a.getCodResp());
            cs.setDouble(6, a.getMontoInicial());
            cs.setDouble(7, a.getVentaDia());
            cs.setDouble(8, a.getVentaContado());
            cs.setDouble(9, a.getVentaCredito());
            cs.setDouble(10, a.getVentaEfectivo());
            cs.setDouble(11, a.getVentaDeposito());
            cs.setDouble(12, a.getTotalPagos());
            cs.setDouble(13, a.getTotalGastos());
            cs.setDouble(14, a.getTotalIngEfectivo());
            cs.setString(15, a.getHoraCierre());
            cs.setString(16, a.getEstadoCaja());
            cs.setDouble(17, a.getEfectivoActual());
            cs.setString(18, a.getTurno());
            cs.setDouble(19, a.getVentaNotaCred());
            cs.setDouble(20, a.getVentaAnulada());
            cs.setInt(21, a.getTotDctosAnul());
            cs.setDouble(22, a.getPagoVirtual());
            cs.setDouble(23, a.getVentaTarjeta());
            cs.setDouble(24, a.getVentaTarjetaCom());
            cs.execute();   // SET NOCOUNT ON + SELECT: executeUpdate devolvería -1
            return true;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    /**
     * sp_UpdateAperturaCierreCaja (25 parámetros: idAperturaCierre, CodEmp ... Turno + los 6 montos nuevos;
     * sin HoraIni): cierra el turno y marca Dia='C' en ventas, compras y gastos. El SP hace RETURN 0 / -1.
     */
    public boolean UpdateAperturaCierreCaja(CajaDTO a) {
        String sql = "{? = call sp_UpdateAperturaCierreCaja(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)}";
        try (Connection cn = ConexionBD.obtenerConexion();
             CallableStatement cs = cn.prepareCall(sql)) {
            cs.registerOutParameter(1, java.sql.Types.INTEGER);
            cs.setInt(2, a.getidAperturaCierre());
            cs.setString(3, a.getCodEmp());
            cs.setTimestamp(4, ts(a.getFechaTurno()));
            cs.setTimestamp(5, ts(a.getFechaCaja()));
            cs.setInt(6, a.getCodResp());
            cs.setDouble(7, a.getMontoInicial());
            cs.setDouble(8, a.getVentaDia());
            cs.setDouble(9, a.getVentaContado());
            cs.setDouble(10, a.getVentaCredito());
            cs.setDouble(11, a.getVentaEfectivo());
            cs.setDouble(12, a.getVentaDeposito());
            cs.setDouble(13, a.getTotalPagos());
            cs.setDouble(14, a.getTotalGastos());
            cs.setDouble(15, a.getTotalIngEfectivo());
            cs.setString(16, a.getHoraCierre());
            cs.setString(17, a.getEstadoCaja());
            cs.setDouble(18, a.getEfectivoActual());
            cs.setString(19, a.getTurno());
            cs.setDouble(20, a.getVentaNotaCred());
            cs.setDouble(21, a.getVentaAnulada());
            cs.setInt(22, a.getTotDctosAnul());
            cs.setDouble(23, a.getPagoVirtual());
            cs.setDouble(24, a.getVentaTarjeta());
            cs.setDouble(25, a.getVentaTarjetaCom());
            cs.execute();
            return cs.getInt(1) == 0;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    // ---------------------------------------------------------
    // Reporte
    // ---------------------------------------------------------

    /** sp_Reporte_TicketCierreCaja: datos del ticket de cierre. */
    public List<CajaDTO> Reporte_TicketCierreCaja(String CodEmp, int idAperturaCierre) {
        List<CajaDTO> lista = new ArrayList<>();
        String sql = "{call sp_Reporte_TicketCierreCaja(?,?)}";
        try (Connection cn = ConexionBD.obtenerConexion();
             CallableStatement cs = cn.prepareCall(sql)) {
            cs.setString(1, CodEmp);
            cs.setInt(2, idAperturaCierre);
            try (ResultSet rs = cs.executeQuery()) {
                while (rs.next()) {
                    CajaDTO item = new CajaDTO();
                    item.setRazonSocial(texto(rs, "EmpresaRazon"));
                    item.setEmpresaComercial(texto(rs, "EmpresaComercial"));
                    item.setEmpresaRuc(texto(rs, "EmpresaRuc"));
                    item.setEmpresaDireccion(texto(rs, "EmpresaDireccion"));
                    item.setEmpresaTelefono(texto(rs, "EmpresaTelefono"));
                    item.setidAperturaCierre(rs.getInt("idAperturaCierre"));
                    item.setTurno(texto(rs, "Turno"));
                    item.setFechaTurno(fecha(rs, "FechaTurno"));
                    item.setFechaCaja(fecha(rs, "FechaCaja"));
                    item.setHoraIni(texto(rs, "HoraIni"));
                    item.setHoraCierre(texto(rs, "HoraCierre"));
                    item.setEstadoCaja(texto(rs, "EstadoCaja"));
                    item.setNombres(texto(rs, "Responsable"));
                    item.setCajero(texto(rs, "Cajero"));
                    item.setMontoInicial(rs.getDouble("MontoInicial"));
                    item.setVentaDia(rs.getDouble("VentaDia"));
                    item.setVentaContado(rs.getDouble("VentaContado"));
                    item.setVentaCredito(rs.getDouble("VentaCredito"));
                    item.setVentaEfectivo(rs.getDouble("VentaEfectivo"));
                    item.setVentaDeposito(rs.getDouble("VentaDeposito"));
                    item.setTotalPagos(rs.getDouble("TotalPagos"));
                    item.setTotalGastos(rs.getDouble("TotalGastos"));
                    item.setTotalIngEfectivo(rs.getDouble("TotalIngEfectivo"));
                    item.setEfectivoActual(rs.getDouble("EfectivoActual"));
                    item.setVentaNotaCred(opcional(rs, "VentaNotaCred"));
                    item.setVentaAnulada(opcional(rs, "VentaAnulada"));
                    item.setTotDctosAnul((int) opcional(rs, "TotDctosAnul"));
                    item.setPagoVirtual(opcional(rs, "PagoVirtual"));
                    item.setVentaTarjeta(opcional(rs, "VentaTarjeta"));
                    item.setVentaTarjetaCom(opcional(rs, "VentaTarjetaCom"));
                    lista.add(item);
                }
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return lista;
    }
}
