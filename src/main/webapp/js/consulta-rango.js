/*
 * Teclas de las consultas por rango (VentasIngresos.xhtml, CuentasXCobrar.xhtml), como los frm_Consulta* del WinForm:
 *   F5 o Enter en "Buscar" -> Buscar      F4 -> Reporte PDF (otra pestaña)
 */
document.addEventListener("DOMContentLoaded", function () {
    "use strict";
    const buscar = document.getElementById("btnBuscar");
    const reporte = document.getElementById("btnReporte");
    const filtro = document.getElementById("filtro");

    if (filtro) {
        filtro.addEventListener("keydown", function (e) {
            if (e.key === "Enter") { e.preventDefault(); if (buscar) buscar.click(); }
        });
    }
    document.addEventListener("keydown", function (e) {
        if (e.key === "F5" && buscar) { e.preventDefault(); buscar.click(); }
        else if (e.key === "F4" && reporte) { e.preventDefault(); reporte.click(); }
    });
});
