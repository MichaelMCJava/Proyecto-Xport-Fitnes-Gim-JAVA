package com.registro.dao;

import com.registro.config.ConexionBD;
import com.registro.dto.CreditosPendientesDTO;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**

 */
public class CreditosPendientesDAO {

    /**
     * sp_CtasXCobrar_Lista(@CodEmp, @Estado, @Filtro, @PorFecha, @Desde, @Hasta).
     * Estado: "" todas / ADEUDA (pendientes) / CANCELADO. PorFecha = filtra por fecha de emisión.
     * Viene ordenada: primero las que tienen saldo, por fecha de vencimiento.
     */
    public List<CreditosPendientesDTO> Lista_CtasXCobrar(String CodEmp, String Estado, String Filtro,
                                                         boolean PorFecha, LocalDate Desde, LocalDate Hasta)
    {
        List<CreditosPendientesDTO> lista = new ArrayList<>();
        String sql = "{call sp_CtasXCobrar_Lista(?,?,?,?,?,?)}";
        try (Connection cn = ConexionBD.obtenerConexion();
             CallableStatement cs = cn.prepareCall(sql))
        {
            cs.setString(1, CodEmp);
            cs.setString(2, Estado == null ? "" : Estado);
            cs.setString(3, Filtro == null ? "" : Filtro);
            cs.setBoolean(4, PorFecha);
            LocalDate hoy = LocalDate.now();
            cs.setDate(5, Date.valueOf(Desde != null ? Desde : hoy.withDayOfMonth(1)));
            cs.setDate(6, Date.valueOf(Hasta != null ? Hasta : hoy));
            try (ResultSet rs = cs.executeQuery())
            {
                while (rs.next())
                {
                    CreditosPendientesDTO c = new CreditosPendientesDTO();
                    c.setNumero(texto(rs.getString("Numero")));
                    c.setCodigo(texto(rs.getString("Codigo")));
                    c.setNombre(texto(rs.getString("Nombre")));
                    c.setDocumento(texto(rs.getString("Documento")));
                    c.setRegistro(texto(rs.getString("Registro")));
                    c.setFechaEmi(fecha(rs.getTimestamp("FechaEmi")));
                    c.setFechaVenc(fecha(rs.getTimestamp("FechaVenc")));
                    c.setMonto(rs.getDouble("Monto"));
                    c.setPagado(rs.getDouble("Pagado"));
                    c.setSaldo(rs.getDouble("Saldo"));
                    c.setDiasMora(rs.getInt("DiasMora"));
                    c.setEstado(texto(rs.getString("Estado")));
                    lista.add(c);
                }
            }
        }
        catch (SQLException ex)
        {
            throw new IllegalStateException("No se pudo mostrar las cuentas por cobrar. " + ex.getMessage(), ex);
        }
        return lista;
    }

    /** sp_CtasXCobrar_Pagos(@CodEmp, @Numero): cobros realizados de una cuenta. */
    public List<CreditosPendientesDTO.Pago> Pagos_CtasXCobrar(String CodEmp, String Numero)
    {
        List<CreditosPendientesDTO.Pago> lista = new ArrayList<>();
        String sql = "{call sp_CtasXCobrar_Pagos(?,?)}";
        try (Connection cn = ConexionBD.obtenerConexion();
             CallableStatement cs = cn.prepareCall(sql))
        {
            cs.setString(1, CodEmp);
            cs.setString(2, Numero);
            try (ResultSet rs = cs.executeQuery())
            {
                while (rs.next())
                {
                    CreditosPendientesDTO.Pago p = new CreditosPendientesDTO.Pago();
                    p.setCodigo(rs.getInt("Codigo"));
                    p.setFecha(fecha(rs.getTimestamp("Fecha")));
                    p.setPagado(rs.getDouble("Pagado"));
                    p.setSaldo(rs.getDouble("Saldo"));
                    p.setUsuario(texto(rs.getString("Usuario")));
                    lista.add(p);
                }
            }
        }
        catch (SQLException ex)
        {
            throw new IllegalStateException("No se pudo mostrar los cobros de la cuenta. " + ex.getMessage(), ex);
        }
        return lista;
    }

    /** sp_ListaDetalleCtasXCobrarXNro(@Pedido_ID): productos de la venta (Registro = Pedido_ID). */
    public List<CreditosPendientesDTO.Producto> Productos_CtasXCobrar(String PedidoId)
    {
        List<CreditosPendientesDTO.Producto> lista = new ArrayList<>();
        String sql = "{call sp_ListaDetalleCtasXCobrarXNro(?)}";
        try (Connection cn = ConexionBD.obtenerConexion();
             CallableStatement cs = cn.prepareCall(sql))
        {
            if (PedidoId == null || PedidoId.isBlank()) cs.setNull(1, Types.CHAR);
            else cs.setString(1, PedidoId.trim());
            try (ResultSet rs = cs.executeQuery())
            {
                while (rs.next())
                {
                    CreditosPendientesDTO.Producto p = new CreditosPendientesDTO.Producto();
                    p.setProductoId(texto(rs.getString("Producto_ID")));
                    p.setDescripcion(texto(rs.getString("Descripcion")));
                    p.setPrecioUnitario(rs.getDouble("PrecioUnitario"));
                    p.setCantidad(rs.getDouble("Cantidad"));
                    p.setImporte(rs.getDouble("Importe"));
                    lista.add(p);
                }
            }
        }
        catch (SQLException ex)
        {
            throw new IllegalStateException("No se pudo mostrar los productos de la venta. " + ex.getMessage(), ex);
        }
        return lista;
    }

    private static String texto(String s) { return s == null ? "" : s.trim(); }

    private static LocalDate fecha(Timestamp t) { return t == null ? null : t.toLocalDateTime().toLocalDate(); }
}
