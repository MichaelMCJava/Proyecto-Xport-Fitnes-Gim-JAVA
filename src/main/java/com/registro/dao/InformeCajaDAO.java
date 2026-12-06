package com.registro.dao;

import com.registro.config.ConexionBD;
import com.registro.dto.InformeCajaDTO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Consultas del Informe de Caja e Ingresos (por rango de fechas). Todas son de solo lectura y filtran por
 * empresa y por FechaTurno entre "desde" y "hasta" inclusive (igual que el cierre de caja).
 *
 * - Membresía vs. venta de productos: en Detalle_Ventas una línea de membresía tiene como Producto_ID el
 *   código del plan (CodigoM), que no existe en Productos (misma regla que sp_Insert_Detalle_Ventas).
 * - Lo que quedó por cobrar de cada venta es CtasXCobrar.SaldoCredito (NroRegistro = Pedido_ID).
 * - Turnos y pagos por turno: como frm_ConsultaTurnosXDias (sp_Consulta_TurnosXDias) de SisdataGimnasio.
 */
public class InformeCajaDAO {

    /** Comprobantes anulados: se muestran, pero no suman. */
    private static final String NO_ANULADA = " AND UPPER(LTRIM(ISNULL(v.Estado, ''))) NOT LIKE 'ANUL%'";

    private static Timestamp inicio(LocalDate dia) { return Timestamp.valueOf(dia.atStartOfDay()); }
    private static Timestamp fin(LocalDate dia) { return Timestamp.valueOf(dia.plusDays(1).atStartOfDay()); }

    private static String texto(ResultSet rs, String col) throws SQLException {
        String s = rs.getString(col);
        return s == null ? "" : s.trim();
    }

    /** codEmp, desde 00:00 y el día siguiente a "hasta" 00:00 (FechaTurno >= ? AND FechaTurno < ?). */
    private static void rango(PreparedStatement ps, int desde, String codEmp, LocalDate inicio, LocalDate fin)
            throws SQLException {
        ps.setString(desde, codEmp);
        ps.setTimestamp(desde + 1, inicio(inicio));
        ps.setTimestamp(desde + 2, fin(fin));
    }

    /** Membresías (por plan) y productos (por categoría) vendidos en el rango. */
    public List<InformeCajaDTO.Grupo> VentasAgrupadas(String codEmp, LocalDate desde, LocalDate hasta) {
        String sql = "SELECT Membresia = CASE WHEN p.Producto_ID IS NULL THEN 1 ELSE 0 END,"
                + " Nombre = CASE WHEN p.Producto_ID IS NULL THEN UPPER(RTRIM(ISNULL(d.Descripcion, '')))"
                + "               ELSE UPPER(RTRIM(ISNULL(cat.Nombre, 'SIN CATEGORÍA'))) END,"
                + " Cantidad = SUM(ISNULL(d.Cantidad, 0)), Monto = SUM(ISNULL(d.Importe, 0))"
                + " FROM dbo.Detalle_Ventas d"
                + " INNER JOIN dbo.Cabecera_Ventas v ON v.Pedido_ID = d.Pedido_ID"
                + " LEFT JOIN dbo.Productos p ON p.Producto_ID = d.Producto_ID"
                + " LEFT JOIN dbo.Categoria cat ON cat.Categoria_ID = p.Categoria_ID"
                + " WHERE v.CodEmp = ? AND v.FechaTurno >= ? AND v.FechaTurno < ?" + NO_ANULADA
                + " GROUP BY CASE WHEN p.Producto_ID IS NULL THEN 1 ELSE 0 END,"
                + "          CASE WHEN p.Producto_ID IS NULL THEN UPPER(RTRIM(ISNULL(d.Descripcion, '')))"
                + "               ELSE UPPER(RTRIM(ISNULL(cat.Nombre, 'SIN CATEGORÍA'))) END"
                + " ORDER BY Membresia DESC, Monto DESC";
        List<InformeCajaDTO.Grupo> lista = new ArrayList<>();
        try (Connection cn = ConexionBD.obtenerConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            rango(ps, 1, codEmp, desde, hasta);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    InformeCajaDTO.Grupo g = new InformeCajaDTO.Grupo();
                    g.setMembresia(rs.getInt("Membresia") == 1);
                    g.setNombre(texto(rs, "Nombre"));
                    g.setCantidad(rs.getDouble("Cantidad"));
                    g.setMonto(rs.getDouble("Monto"));
                    lista.add(g);
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudo obtener el detalle de ventas: " + ex.getMessage(), ex);
        }
        return lista;
    }

    /** Comprobantes del rango con el saldo pendiente de cada uno. */
    public List<InformeCajaDTO.Comprobante> Comprobantes(String codEmp, LocalDate desde, LocalDate hasta) {
        String sql = "SELECT v.Pedido_ID, v.Tipo_documento, v.NroSerie, v.Nro_Documento, v.RazonSocial, v.FechaHora,"
                + " v.CondPago, v.FormaPago, v.Turno, v.Estado, Total = ISNULL(v.Total, 0),"
                + " Saldo = ISNULL((SELECT SUM(ISNULL(c.SaldoCredito, 0)) FROM dbo.CtasXCobrar c"
                + "                 WHERE c.NroRegistro = v.Pedido_ID AND c.CodEmp = v.CodEmp), 0)"
                + " FROM dbo.Cabecera_Ventas v"
                + " WHERE v.CodEmp = ? AND v.FechaTurno >= ? AND v.FechaTurno < ?"
                + " ORDER BY v.FechaHora, v.Pedido_ID";
        List<InformeCajaDTO.Comprobante> lista = new ArrayList<>();
        try (Connection cn = ConexionBD.obtenerConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            rango(ps, 1, codEmp, desde, hasta);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    InformeCajaDTO.Comprobante c = new InformeCajaDTO.Comprobante();
                    c.setPedidoId(texto(rs, "Pedido_ID"));
                    c.setTipoDocumento(texto(rs, "Tipo_documento"));
                    c.setSerie(texto(rs, "NroSerie"));
                    c.setNumero(texto(rs, "Nro_Documento"));
                    c.setCliente(texto(rs, "RazonSocial"));
                    Timestamp t = rs.getTimestamp("FechaHora");
                    c.setFechaHora(t == null ? null : t.toLocalDateTime());
                    c.setCondPago(texto(rs, "CondPago"));
                    c.setFormaPago(texto(rs, "FormaPago"));
                    c.setTurno(texto(rs, "Turno"));
                    c.setEstado(texto(rs, "Estado"));
                    c.setTotal(rs.getDouble("Total"));
                    c.setSaldo(rs.getDouble("Saldo"));
                    lista.add(c);
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudieron obtener los comprobantes: " + ex.getMessage(), ex);
        }
        return lista;
    }

    /**
     * Pagos recibidos en el rango de deudas de ventas anteriores al rango: {monto, cantidad de pagos}.
     * Los pagos de ventas del mismo rango ya están descontados de su saldo, por eso no se cuentan aquí.
     */
    public double[] CobrosDeudasAnteriores(String codEmp, LocalDate desde, LocalDate hasta) {
        String sql = "SELECT Monto = ISNULL(SUM(ISNULL(dc.ACuenta, 0)), 0), Pagos = COUNT(*)"
                + " FROM dbo.DetalleCtasXCobrar dc"
                + " INNER JOIN dbo.CtasXCobrar c ON c.Cobro_ID = dc.Cobro_ID"
                + " WHERE c.CodEmp = ? AND dc.FechaAmortizacion >= ? AND dc.FechaAmortizacion < ?"
                + "   AND NOT EXISTS (SELECT 1 FROM dbo.Cabecera_Ventas v"
                + "                   WHERE v.Pedido_ID = c.NroRegistro AND v.CodEmp = c.CodEmp"
                + "                     AND v.FechaTurno >= ? AND v.FechaTurno < ?)";
        try (Connection cn = ConexionBD.obtenerConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            rango(ps, 1, codEmp, desde, hasta);
            ps.setTimestamp(4, inicio(desde));
            ps.setTimestamp(5, fin(hasta));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return new double[] { rs.getDouble("Monto"), rs.getInt("Pagos") };
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudieron obtener las cobranzas: " + ex.getMessage(), ex);
        }
        return new double[] { 0, 0 };
    }

    /** Monto por forma de pago de las ventas del rango (de mayor a menor). */
    public List<InformeCajaDTO.FormaPago> FormasPago(String codEmp, LocalDate desde, LocalDate hasta) {
        String sql = "SELECT Nombre = UPPER(RTRIM(ISNULL(f.FormaPago, ''))), Monto = SUM(ISNULL(f.MontoReal, 0))"
                + " FROM dbo.DetalleFormasPago f"
                + " INNER JOIN dbo.Cabecera_Ventas v ON v.Pedido_ID = f.Pedido_ID AND v.CodEmp = f.CodEmp"
                + " WHERE v.CodEmp = ? AND v.FechaTurno >= ? AND v.FechaTurno < ?" + NO_ANULADA
                + " GROUP BY UPPER(RTRIM(ISNULL(f.FormaPago, '')))"
                + " ORDER BY Monto DESC";
        List<InformeCajaDTO.FormaPago> lista = new ArrayList<>();
        try (Connection cn = ConexionBD.obtenerConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            rango(ps, 1, codEmp, desde, hasta);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    InformeCajaDTO.FormaPago f = new InformeCajaDTO.FormaPago();
                    f.setNombre(texto(rs, "Nombre"));
                    f.setMonto(rs.getDouble("Monto"));
                    if (!f.getNombre().isEmpty()) lista.add(f);
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudieron obtener las formas de pago: " + ex.getMessage(), ex);
        }
        return lista;
    }

    /**
     * Turnos de caja del rango (abiertos y cerrados), como sp_Consulta_TurnosXDias de frm_ConsultaTurnosXDias:
     * el filtro busca en el responsable o en el turno (vacío = todos).
     */
    public List<InformeCajaDTO.Turno> Turnos(String codEmp, LocalDate desde, LocalDate hasta, String filtro) {
        String sql = "SELECT a.idAperturaCierre, Fecha = CONVERT(date, a.FechaTurno), a.Turno, a.HoraIni, a.HoraCierre,"
                + " a.EstadoCaja, MontoInicial = ISNULL(a.MontoInicial, 0), TotalGastos = ISNULL(a.TotalGastos, 0),"
                + " TotalIngEfectivo = ISNULL(a.TotalIngEfectivo, 0), EfectivoActual = ISNULL(a.EfectivoActual, 0),"
                + " Responsable = LTRIM(RTRIM(ISNULL(p.Nombres, '') + ' ' + ISNULL(p.ApellidoPaterno, '')))"
                + " FROM dbo.AperturaCierreCaja a"
                + " LEFT JOIN dbo.Personal p ON p.Personal_ID = a.CodResp"
                + " WHERE a.CodEmp = ? AND a.FechaTurno >= ? AND a.FechaTurno < ?"
                + "   AND (? = '' OR ISNULL(p.Nombres, '') + ' ' + ISNULL(p.ApellidoPaterno, '') LIKE ?"
                + "        OR a.Turno LIKE ?)"
                + " ORDER BY a.FechaTurno, a.Turno, a.idAperturaCierre";
        String f = filtro == null ? "" : filtro.trim();
        List<InformeCajaDTO.Turno> lista = new ArrayList<>();
        try (Connection cn = ConexionBD.obtenerConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            rango(ps, 1, codEmp, desde, hasta);
            ps.setString(4, f);
            ps.setString(5, "%" + f + "%");
            ps.setString(6, "%" + f + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    InformeCajaDTO.Turno t = new InformeCajaDTO.Turno();
                    t.setIdAperturaCierre(rs.getInt("idAperturaCierre"));
                    java.sql.Date fecha = rs.getDate("Fecha");
                    t.setFecha(fecha == null ? null : fecha.toLocalDate());
                    t.setTurno(texto(rs, "Turno"));
                    t.setHoraIni(texto(rs, "HoraIni"));
                    t.setHoraCierre(texto(rs, "HoraCierre"));
                    t.setEstadoCaja(texto(rs, "EstadoCaja"));
                    t.setMontoInicial(rs.getDouble("MontoInicial"));
                    t.setGastos(rs.getDouble("TotalGastos"));
                    t.setEfectivoCierre(rs.getDouble("TotalIngEfectivo"));
                    t.setEfectivoActual(rs.getDouble("EfectivoActual"));
                    t.setResponsable(texto(rs, "Responsable"));
                    lista.add(t);
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudieron obtener los turnos de caja: " + ex.getMessage(), ex);
        }
        return lista;
    }

    /**
     * Pagos de las ventas del rango agrupados por fecha de turno, turno y forma de pago (sin anuladas).
     * MontoReal ya descuenta el vuelto: es lo que entró a caja con esa forma de pago.
     */
    public List<InformeCajaDTO.FormaPago> PagosXTurno(String codEmp, LocalDate desde, LocalDate hasta) {
        String sql = "SELECT Fecha = CONVERT(date, v.FechaTurno), Turno = RTRIM(ISNULL(v.Turno, '')),"
                + " IDFormaPago = RTRIM(ISNULL(f.IDFormaPago, '')), Nombre = UPPER(RTRIM(ISNULL(f.FormaPago, ''))),"
                + " Monto = SUM(ISNULL(f.MontoReal, 0))"
                + " FROM dbo.DetalleFormasPago f"
                + " INNER JOIN dbo.Cabecera_Ventas v ON v.Pedido_ID = f.Pedido_ID AND v.CodEmp = f.CodEmp"
                + " WHERE v.CodEmp = ? AND v.FechaTurno >= ? AND v.FechaTurno < ?" + NO_ANULADA
                + " GROUP BY CONVERT(date, v.FechaTurno), RTRIM(ISNULL(v.Turno, '')),"
                + "          RTRIM(ISNULL(f.IDFormaPago, '')), UPPER(RTRIM(ISNULL(f.FormaPago, '')))";
        List<InformeCajaDTO.FormaPago> lista = new ArrayList<>();
        try (Connection cn = ConexionBD.obtenerConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            rango(ps, 1, codEmp, desde, hasta);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    InformeCajaDTO.FormaPago f = new InformeCajaDTO.FormaPago();
                    java.sql.Date fecha = rs.getDate("Fecha");
                    f.setFecha(fecha == null ? null : fecha.toLocalDate());
                    f.setTurno(texto(rs, "Turno"));
                    f.setIdFormaPago(texto(rs, "IDFormaPago"));
                    f.setNombre(texto(rs, "Nombre"));
                    f.setMonto(rs.getDouble("Monto"));
                    lista.add(f);
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudieron obtener los pagos por turno: " + ex.getMessage(), ex);
        }
        return lista;
    }
}
