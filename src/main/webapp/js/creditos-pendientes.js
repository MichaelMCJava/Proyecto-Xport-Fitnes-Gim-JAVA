/*
 * Ver Créditos Pendientes (CreditosPendientes.xhtml), teclas como el WinForm frm_CuentasPorCobrar:
 *   F5 o Enter en "Buscar" -> Buscar        F4 -> Reporte PDF (otra pestaña)
 *   Flecha arriba / abajo (fuera de los campos) -> cuenta anterior / siguiente
 * Clic en cualquier parte de una fila -> elige la cuenta (clic en el enlace del N°, que va por ajax).
 * "Emitidas del": habilita o deshabilita las fechas. Pestañas: Cobros realizados / Productos de la venta.
 */
(function () {
    "use strict";

    function $(id) { return document.getElementById(id); }

    function actualizarFechas() {
        const chk = $("porFecha");
        const activo = !!(chk && chk.checked);
        ["desde", "hasta"].forEach(function (id) {
            const el = $(id);
            if (el) el.disabled = !activo;
        });
    }

    function filas() { return Array.prototype.slice.call(document.querySelectorAll(".cp-tabla tbody tr.cp-fila")); }

    function elegirFila(tr) {
        const link = tr ? tr.querySelector("a.cp-numero") : null;
        if (link) link.click();
    }

    function verFilaElegida() {
        const sel = document.querySelector(".cp-tabla tbody tr.cp-sel");
        if (sel) sel.scrollIntoView({ block: "nearest" });
    }

    document.addEventListener("DOMContentLoaded", function () {
        actualizarFechas();

        // Las fechas deshabilitadas no se envían; el bean conserva las anteriores y solo las usa
        // si "Emitidas del" está marcado.
        document.addEventListener("change", function (e) {
            if (e.target && e.target.id === "porFecha") actualizarFechas();
        });

        // Clic en la fila (no en el enlace): elige la cuenta
        document.addEventListener("click", function (e) {
            const tr = e.target.closest ? e.target.closest(".cp-tabla tbody tr.cp-fila") : null;
            if (!tr || e.target.closest("a")) return;
            elegirFila(tr);
        });

        // Pestañas
        const tabs = $("cpTabs");
        if (tabs) tabs.addEventListener("click", function (e) {
            const b = e.target.closest ? e.target.closest(".cp-tab-boton") : null;
            if (b) tabs.setAttribute("data-tab", b.getAttribute("data-tab"));
        });

        const filtro = $("filtro");
        if (filtro) filtro.addEventListener("keydown", function (e) {
            if (e.key === "Enter") { e.preventDefault(); const b = $("btnBuscar"); if (b) b.click(); }
        });

        document.addEventListener("keydown", function (e) {
            if (e.key === "F5") { e.preventDefault(); const b = $("btnBuscar"); if (b) b.click(); return; }
            if (e.key === "F4") { e.preventDefault(); const r = $("btnReporte"); if (r) r.click(); return; }
            if (e.key !== "ArrowDown" && e.key !== "ArrowUp") return;
            const t = e.target;
            if (t && (t.tagName === "INPUT" || t.tagName === "SELECT" || t.tagName === "TEXTAREA")) return;
            const lista = filas();
            if (lista.length === 0) return;
            e.preventDefault();
            let i = lista.findIndex(function (tr) { return tr.classList.contains("cp-sel"); });
            i = e.key === "ArrowDown" ? Math.min(lista.length - 1, i + 1) : Math.max(0, i - 1);
            elegirFila(lista[i]);
        });

        // Después de cada ajax (cambio de cuenta o de Estado): fechas y fila elegida visibles
        const faces = window.faces || window.jsf;
        if (faces && faces.ajax) faces.ajax.addOnEvent(function (data) {
            if (data.status === "success") { actualizarFechas(); verFilaElegida(); }
        });
    });
})();
