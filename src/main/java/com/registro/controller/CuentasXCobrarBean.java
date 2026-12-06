package com.registro.controller;

import com.registro.dto.ConsultasVentasDTO;
import com.registro.facade.ConsultasVentasFACADE;
import jakarta.annotation.PostConstruct;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * CuentasXCobrar.xhtml: cobranzas a clientes por rango de fechas
 * (ConsultasVentasFACADE.Consulta_HistorialCobranzasClientesF -> sp_Consulta_HistorialCobranzasClientes).
 * Cada fila es un pago (amortización) de una cuenta por cobrar. Reporte PDF: ReporteCobranzasServlet.
 *
 * Totales (abajo de la grilla, como el WinForm Cuentas por Cobrar: TOTAL / COBRADO / SALDO):
 *  - COBRADO = suma de lo cobrado en todos los pagos del rango.
 *  - TOTAL   = deuda de cada cuenta antes de su primer pago del rango (no se suma la deuda de cada pago,
 *              porque una cuenta con varios pagos la repetiría).
 *  - SALDO   = saldo de cada cuenta después de su último pago del rango.
 *  Así TOTAL - COBRADO = SALDO.
 */
@Named("cuentasXCobrarBean")
@ViewScoped
public class CuentasXCobrarBean extends ConsultaRangoBean {
    private static final long serialVersionUID = 1L;

    @PostConstruct
    public void init() { consultar(); }

    @Override
    protected List<ConsultasVentasDTO> buscar(String codEmp, LocalDate desde, LocalDate hasta, String filtro) {
        return new ConsultasVentasFACADE().Consulta_HistorialCobranzasClientesF(codEmp, desde, hasta, filtro);
    }

    @Override
    protected String reporte() { return "/reportes/cuentas-cobrar.pdf"; }

    /**
     * {total deuda, cobrado, saldo, cuentas} de la lista (que viene ordenada por fecha, cuenta y pago).
     * La usan la página y el reporte PDF.
     */
    public static double[] totales(List<ConsultasVentasDTO> pagos) {
        Map<String, double[]> cuentas = new LinkedHashMap<>();   // cuenta -> {deuda inicial, saldo final}
        double cobrado = 0;
        for (ConsultasVentasDTO d : pagos) {
            cobrado += d.getCobrado();
            String cuenta = d.getCuenta() == null ? "" : d.getCuenta().trim();
            double[] c = cuentas.get(cuenta);
            if (c == null) cuentas.put(cuenta, new double[] { d.getDeuda(), d.getSaldo() });   // primer pago
            else c[1] = d.getSaldo();                                                      // último pago
        }
        double deuda = 0, saldo = 0;
        for (double[] c : cuentas.values()) { deuda += c[0]; saldo += c[1]; }
        return new double[] { deuda, cobrado, saldo, cuentas.size() };
    }

    public double getTotalDeuda() { return totales(lista)[0]; }
    public double getTotalCobrado() { return totales(lista)[1]; }
    public double getTotalSaldo() { return totales(lista)[2]; }
    public int getCuentas() { return (int) totales(lista)[3]; }
}
