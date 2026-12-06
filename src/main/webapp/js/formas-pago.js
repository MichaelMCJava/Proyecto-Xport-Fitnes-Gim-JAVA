/*
 * Ventana FORMA DE PAGO del Punto de Venta (plantilla formas_de_pago.html / FormasPago.java).
 *
 * Uso:
 *   FormasPago.abrir(totalConIgv, function (pago) { ... });
 *   FormasPago.abrir(totalConIgv, callback, { diasCreditoFijo: 5 });   // cobro de membresía:
 *       el crédito vence hoy + 5 días (Membresia.ToleranciaPago) y la fecha no se puede editar.
 *
 * "pago" (al presionar Aceptar):
 *   { total, opGravada, igv, comision, pagado, vuelto,
 *     condPago: "Credito" | "Contado",                         // "Credito" si se usó Crédito/Deuda
 *     fechaVencimiento: "2026-12-22" o null,                   // FechaVencimiento del crédito
 *     pagos:   { efectivo: 50, virtual: 10, ... },              // monto por forma de pago (clave del menú)
 *     detalle: [ { metodo: "Pago Virtual", clave, tipo, idFormaPago, monto: 10, info: "Yape · Op. 0012" }, ... ],
 *     tarjeta: { idTarjeta, nombre, porCom } o null,           // tarjeta de la tabla TarjetasPago
 *     resumen: "Efectivo S/ 50.00 + Pago Virtual (Yape) S/ 10.00" }
 *
 * Las formas de pago del menú vienen de la tabla (solo ACTIVAS: FormasPagoVentaBean ->
 * PuntoVentaFACADE.ListaFormasPagoActivoF). Cada botón trae:
 *   data-m (clave única), data-tipo (panel: efectivo, virtual, tarjeta, deposito, nota, credito, otro),
 *   data-id (IDFormaPago) y data-nombre.
 * Crédito/Deuda (IDFormaPago "06"): pide la fecha de vencimiento y envía CondPago = "Credito".
 *
 * DOS PESTAÑAS bordean la elección de la forma de pago. La condición de la venta es la de la ÚLTIMA pestaña
 * elegida al presionar Aceptar:
 *   CONTADO  -> menú de formas de pago (sin Crédito/Deuda) y su monto.
 *   CRÉDITO  -> fecha de vencimiento y monto a crédito = total - lo pagado al contado (no se escribe).
 * Casos:
 *   1. Contado simple: se elige la forma de pago (el monto propuesto es el total) y Aceptar graba la venta.
 *   2. Pago mixto: se pone un monto parcial y Aceptar NO cierra: registra ese pago y muestra la diferencia;
 *      al elegir otra forma (depósito, tarjeta...) se propone esa diferencia; Aceptar con el total cubierto graba.
 *   3. Crédito total: pestaña Crédito -> monto = total y fecha de vencimiento; Aceptar graba la venta al crédito
 *      (CondPago = "Credito") y PuntoVentaBean registra la cuenta por cobrar.
 *   4. Parte contado + parte crédito: monto parcial en Contado (efectivo, pago virtual...) y luego pestaña
 *      Crédito -> se muestra la diferencia con la fecha; Aceptar graba al crédito SOLO esa diferencia.
 * Un monto que solo fue propuesto (no escrito por el cajero ni aceptado) se mueve a la forma de pago que se
 * elija después y, al pasar a Crédito, se libera para que el crédito sea el total (caso 3).
 * Opción Tarjeta: tarjetas de la tabla TarjetasPago; comisión = PorCom de la tarjeta elegida.
 * Flechas ↑ / ↓: forma de pago anterior / siguiente. Cada forma muestra su imagen arriba.
 */
(function () {
    "use strict";

    const IGV = 0.18;                 // 18 %: el total del punto de venta ya incluye el IGV
    const DIAS_CREDITO = 30;          // vencimiento propuesto para el crédito
    // Imagen (images/formas-pago/{tipo}.svg) y ayuda de cada tipo de forma de pago
    const AYUDAS = {
        efectivo: "Pago en billetes y monedas",
        virtual: "Yape, Plin, Agora o PagoEfectivo",
        tarjeta: "Débito o crédito con POS",
        deposito: "Depósito o transferencia bancaria",
        nota: "Descuento con una nota de crédito",
        credito: "Venta al crédito con fecha de vencimiento",
        otro: "Otra forma de pago"
    };

    const $ = function (id) { return document.getElementById(id); };
    const redondear = function (n) { return Math.round((n + Number.EPSILON) * 100) / 100; };
    const fmt = function (n) { return redondear(n).toFixed(2); };

    // Se llenan con los botones del menú (formas de pago activas de la tabla)
    let METODOS = [];                 // claves en el orden del menú
    const NOMBRES = {};               // clave -> nombre (FormasPago)
    const TIPOS = {};                 // clave -> tipo de panel
    const IDS = {};                   // clave -> IDFormaPago

    let total = 0;
    let metodo = "";
    let alAceptar = null;
    const pagos = {};

    function claveDeTipo(tipo) {
        return METODOS.find(function (m) { return TIPOS[m] === tipo; }) || null;
    }
    function inputMonto(m) {
        if (TIPOS[m] === "otro") return $("fpMontoOtro");    // panel genérico compartido
        return document.querySelector('#fpOverlay .fp-monto[data-m="' + TIPOS[m] + '"]');
    }
    function radio(nombre) {
        const r = document.querySelector('#fpOverlay input[name="' + nombre + '"]:checked');
        return r ? r.value : "";
    }
    function texto(id) { const el = $(id); return el ? el.value.trim() : ""; }

    /** Fecha local yyyy-mm-dd (dias después de hoy). */
    function fechaISO(dias) {
        const d = new Date();
        d.setDate(d.getDate() + (dias || 0));
        return d.getFullYear() + "-" + String(d.getMonth() + 1).padStart(2, "0") + "-" + String(d.getDate()).padStart(2, "0");
    }
    function fechaPeru(iso) {
        const p = (iso || "").split("-");
        return p.length === 3 ? p[2] + "/" + p[1] + "/" + p[0] : iso;
    }

    /** Monto pagado con las formas de un tipo (efectivo, tarjeta, credito...). */
    function montoTipo(tipo) {
        const m = claveDeTipo(tipo);
        return m ? pagos[m] : 0;
    }

    /** Tarjeta elegida (radio de la tabla TarjetasPago) o null si no hay ninguna. */
    function tarjetaElegida() {
        const r = document.querySelector('#fpOverlay input[name="fpTarjeta"]:checked');
        if (!r) return null;
        const porc = parseFloat(r.dataset.porcom);
        return { idTarjeta: r.value, nombre: r.dataset.nombre || r.value, porCom: isFinite(porc) && porc > 0 ? porc : 0 };
    }

    /** Comisión de la tarjeta = monto pagado con tarjeta × PorCom %. */
    function comision() {
        const t = tarjetaElegida();
        return t ? redondear(montoTipo("tarjeta") * t.porCom / 100) : 0;
    }

    /** Muestra el % de comisión de la tarjeta elegida (oculto si no tiene). */
    function mostrarComisionTarjeta() {
        const caja = $("fpComisionInfo");
        if (!caja) return;
        const t = tarjetaElegida();
        if (!t || t.porCom <= 0) { caja.hidden = true; return; }
        const mt = montoTipo("tarjeta");
        $("fpComisionTexto").textContent = "La tarjeta " + t.nombre + " tiene una comisión de "
            + fmt(t.porCom) + " %" + (mt > 0 ? " (S/ " + fmt(comision()) + ")" : "") + ".";
        caja.hidden = false;
    }

    /** Texto del crédito: monto y fecha de vencimiento. */
    function mostrarCredito() {
        const t = $("fpCreditoTexto");
        if (!t) return;
        const mc = montoTipo("credito");
        const f = texto("fpFechaVenc");
        const fija = diasCreditoFijo !== null
            ? " Vencimiento fijo: tolerancia de pago de la membresía (" + diasCreditoFijo + " días)." : "";
        t.textContent = mc > 0
            ? "S/ " + fmt(mc) + " a cobrar hasta el " + (f ? fechaPeru(f) : "—") + "." + fija
            : (diasCreditoFijo !== null ? "Ingrese el monto al crédito." + fija
                                        : "Ingrese el monto al crédito y la fecha de vencimiento.");
    }

    /** Imagen alusiva de la forma de pago en la parte superior. */
    function mostrarImagen(m) {
        const img = $("fpImagen");
        if (!img) return;
        const tipo = TIPOS[m] || "otro";
        const caja = $("fpIlustracion");
        caja.dataset.m = tipo;
        caja.classList.remove("fp-cambio");
        void caja.offsetWidth;            // reinicia la animación
        caja.classList.add("fp-cambio");
        img.src = img.dataset.base + tipo + ".svg";
        img.alt = NOMBRES[m];
        $("fpImagenTitulo").textContent = NOMBRES[m];
        $("fpImagenAyuda").textContent = AYUDAS[tipo];
    }

    function pagado() {
        return METODOS.reduce(function (s, m) { return s + pagos[m]; }, 0);
    }

    /** Condición elegida con las pestañas: "contado" o "credito" (la última que se eligió). */
    let condicion = "contado";
    /** Forma de pago cuyo monto solo fue PROPUESTO (el cajero no lo escribió ni lo aceptó), o null. */
    let propuesto = null;

    /** Total pagado al contado (todas las formas menos Crédito/Deuda). */
    function pagadoContado() {
        return METODOS.reduce(function (s, m) { return s + (TIPOS[m] === "credito" ? 0 : pagos[m]); }, 0);
    }

    /** Lo que falta cubrir con formas de pago al contado. */
    function faltaContado() {
        return Math.max(0, redondear(total - pagadoContado()));
    }

    function ponerMonto(m, v) {
        pagos[m] = Math.max(0, redondear(v));
        const inp = inputMonto(m);
        if (inp && (TIPOS[m] !== "otro" || inp.dataset.m === m)) inp.value = fmt(pagos[m]);
    }

    /** Monto a crédito = total - lo pagado al contado (solo en la pestaña Crédito). */
    function ajustarCredito() {
        const m = claveDeTipo("credito");
        if (!m) return;
        ponerMonto(m, condicion === "credito" ? faltaContado() : 0);
    }

    /** Pestañas CONTADO / CRÉDITO. */
    function pestana(cond) {
        const credito = claveDeTipo("credito");
        if (cond === "credito" && !credito) return;
        condicion = cond;
        $("fpTabContado").classList.toggle("activo", cond === "contado");
        $("fpTabCredito").classList.toggle("activo", cond === "credito");
        $("fpTabContado").setAttribute("aria-selected", String(cond === "contado"));
        $("fpTabCredito").setAttribute("aria-selected", String(cond === "credito"));
        $("fpContenedor").dataset.cond = cond;
        $("fpSaldoLbl").textContent = cond === "credito" ? "MONTO A CRÉDITO:" : "SALDO (VUELTO):";

        if (cond === "credito") {
            // Caso 3: un monto que solo se propuso no es un pago: el crédito pasa a ser el total
            if (propuesto) { ponerMonto(propuesto, 0); propuesto = null; }
            metodo = credito;
            mostrarImagen(credito);
            document.querySelectorAll("#fpOverlay .fp-panel").forEach(function (p) {
                p.classList.toggle("activo", p.id === "fp-credito");
            });
            calcular();
            const fv = $("fpFechaVenc");
            if (fv && !fv.readOnly) fv.focus();
        } else {
            const vuelta = METODOS.find(function (m) { return TIPOS[m] !== "credito" && pagos[m] > 0; })
                || claveDeTipo("efectivo") || METODOS.find(function (m) { return TIPOS[m] !== "credito"; });
            elegir(vuelta);
        }
    }

    function calcular() {
        ajustarCredito();
        const com = comision();
        const pag = pagado();
        const dif = redondear(pag - total);
        const esTarjeta = TIPOS[metodo] === "tarjeta";

        $("fpTotal").textContent = fmt(total);
        $("fpPagado").value = fmt(condicion === "credito" ? pagadoContado() : pag);
        $("fpMontoSel").textContent = fmt(pagos[metodo] || 0);
        $("fpComision").textContent = fmt(esTarjeta ? com : 0);
        $("fpImporte").textContent = fmt(esTarjeta ? pagos[metodo] + com : (pagos[metodo] || 0));
        if (condicion === "credito") {
            $("fpSaldo").value = fmt(montoTipo("credito"));
            $("fpSaldo").classList.remove("falta");
            $("fpMsg").textContent = "";
        } else {
            $("fpSaldo").value = fmt(dif);
            $("fpSaldo").classList.toggle("falta", dif < 0);
            $("fpMsg").textContent = dif < -0.005
                ? "Falta pagar S/ " + fmt(-dif) + ". Acepte para registrar este pago y elija otra forma de pago, o pase a la pestaña Crédito." : "";
        }
        $("fpAceptar").disabled = total <= 0;
        const resumen = $("fpCreditoResumen");
        if (resumen) {
            const pc = pagadoContado();
            resumen.innerHTML = pc > 0
                ? "Pagado al contado: <b>S/ " + fmt(pc) + "</b> · A crédito (diferencia): <b>S/ " + fmt(faltaContado()) + "</b>"
                : "Toda la venta a crédito: <b>S/ " + fmt(total) + "</b>";
        }

        // monto de cada forma de pago al lado del botón del menú
        METODOS.forEach(function (m) {
            const s = document.querySelector('#fpMenu button[data-m="' + m + '"] .fp-menu-monto');
            if (s) s.textContent = pagos[m] > 0 ? "S/ " + fmt(pagos[m]) : "";
        });
        mostrarComisionTarjeta();
        mostrarCredito();
    }

    function elegir(m) {
        if (METODOS.indexOf(m) < 0) return;
        if (TIPOS[m] === "credito") { pestana("credito"); return; }
        if (condicion !== "contado") {        // elegir una forma de pago vuelve a la pestaña Contado
            condicion = "contado";
            $("fpTabContado").classList.add("activo");
            $("fpTabCredito").classList.remove("activo");
            $("fpContenedor").dataset.cond = "contado";
            $("fpSaldoLbl").textContent = "SALDO (VUELTO):";
        }
        // Caso 1: el monto solo propuesto pasa a la forma de pago elegida
        if (propuesto && propuesto !== m) { ponerMonto(propuesto, 0); propuesto = null; }
        metodo = m;
        const tipo = TIPOS[m];
        // Caso 2: a una forma de pago sin monto se le propone lo que falta
        if (!(pagos[m] > 0) && faltaContado() > 0) {
            pagos[m] = faltaContado();
            propuesto = m;
        }
        document.querySelectorAll("#fpMenu button").forEach(function (b) {
            b.classList.toggle("activo", b.dataset.m === m);
            if (b.dataset.m === m) b.scrollIntoView({ block: "nearest", behavior: "smooth" });
        });
        mostrarImagen(m);
        if (tipo === "otro") {               // el panel genérico pasa a ser de esta forma de pago
            const inp = $("fpMontoOtro");
            inp.dataset.m = m;
            inp.value = fmt(pagos[m]);
        }
        const im = inputMonto(m);
        if (im && tipo !== "otro") im.value = fmt(pagos[m]);
        document.querySelectorAll("#fpOverlay .fp-panel").forEach(function (p) {
            p.classList.toggle("activo", p.id === "fp-" + tipo);
        });
        calcular();
        const inp = inputMonto(m);
        if (inp) { inp.focus(); inp.select(); }
    }

    /** Datos de cada forma de pago usada (medio, banco, n° de operación...). */
    function detalle() {
        const info = {
            efectivo: function () {
                const r = parseFloat(texto("fpRecibido")) || 0;
                return r > 0 ? "Recibido S/ " + fmt(r) : "";
            },
            virtual: function () {
                const op = texto("fpOpVirtual");
                return radio("fpVirtual") + (op ? " · Op. " + op : "");
            },
            tarjeta: function () {
                const v = texto("fpVoucher");
                const t = tarjetaElegida();
                return (t ? t.nombre : "") + " " + radio("fpModo")
                    + (t && t.porCom > 0 ? " · Com. " + fmt(t.porCom) + "%" : "") + (v ? " · Voucher " + v : "");
            },
            deposito: function () {
                const op = texto("fpOpDeposito");
                return radio("fpDep") + " " + radio("fpBanco") + (op ? " · Op. " + op : "");
            },
            nota: function () {
                const n = texto("fpNotaCredito");
                return n ? "NC " + n : "";
            },
            credito: function () {
                return "Vence " + fechaPeru(texto("fpFechaVenc"));
            },
            otro: function () {
                const op = texto("fpOpOtro");
                return op ? "Ref. " + op : "";
            }
        };
        return METODOS.filter(function (m) { return pagos[m] > 0; }).map(function (m) {
            const tipo = TIPOS[m];
            const d = {
                metodo: NOMBRES[m], clave: m, tipo: tipo, idFormaPago: IDS[m] || null,
                monto: redondear(pagos[m]), info: info[tipo]().trim()
            };
            if (tipo === "tarjeta") {
                const t = tarjetaElegida();
                d.idTarjeta = t ? t.idTarjeta : null;   // IDTarjeta de la tabla TarjetasPago
                d.porCom = t ? t.porCom : 0;
                d.comision = comision();
            }
            if (tipo === "credito") d.fechaVencimiento = texto("fpFechaVenc");
            return d;
        });
    }

    /** Días fijos del crédito (tolerancia del plan de membresía) o null si la fecha es libre. */
    let diasCreditoFijo = null;

    function abrir(totalVenta, callback, opciones) {
        total = redondear(Number(totalVenta) || 0);
        alAceptar = callback;
        if (total <= 0) { alert("Agrega productos a la venta."); return; }
        if (!METODOS.length) { alert("No hay formas de pago activas."); return; }

        METODOS.forEach(function (m) { pagos[m] = 0; });
        document.querySelectorAll("#fpOverlay .fp-monto").forEach(function (i) { i.value = "0.00"; });
        document.querySelectorAll("#fpOverlay .fp-extra input:not([type=radio])").forEach(function (i) { i.value = ""; });

        // Crédito: vencimiento propuesto a 30 días, no antes de hoy.
        // Cobro de membresía: hoy + días de tolerancia del plan, sin poder editarlo (control de créditos).
        const dias = opciones ? Number(opciones.diasCreditoFijo) : NaN;
        diasCreditoFijo = isFinite(dias) && dias >= 0 ? Math.floor(dias) : null;
        const fv = $("fpFechaVenc");
        if (fv) {
            fv.min = fechaISO(0);
            fv.value = fechaISO(diasCreditoFijo !== null ? diasCreditoFijo : DIAS_CREDITO);
            fv.readOnly = diasCreditoFijo !== null;
            fv.classList.toggle("fp-bloqueado", diasCreditoFijo !== null);
            fv.title = diasCreditoFijo !== null
                ? "Fijada por la tolerancia de pago de la membresía (" + diasCreditoFijo + " días). No se puede modificar."
                : "";
        }

        // Caso 1: por defecto la venta es al CONTADO y se propone el total en efectivo (o la primera forma)
        condicion = "contado";
        propuesto = null;
        $("fpTabCredito").disabled = !claveDeTipo("credito");
        $("fpTabCredito").title = claveDeTipo("credito") ? "" : "No hay forma de pago Crédito/Deuda activa.";
        const inicial = claveDeTipo("efectivo") || METODOS.find(function (m) { return TIPOS[m] !== "credito"; }) || METODOS[0];

        const base = total / (1 + IGV);
        $("fpDesglose").textContent = "Op. gravada " + fmt(base) + "  |  IGV 18% " + fmt(total - base);

        $("fpOverlay").classList.add("abierto");
        elegir(inicial);
    }

    function cerrar() {
        $("fpOverlay").classList.remove("abierto");
        $("fpCalc").classList.remove("abierto");
    }

    function aceptar() {
        if ($("fpAceptar").disabled) return;
        if (montoTipo("tarjeta") > 0 && !tarjetaElegida()) {
            elegir(claveDeTipo("tarjeta"));   // (elegir recalcula y limpia el mensaje: va después)
            $("fpMsg").textContent = "Elija una tarjeta registrada en Configuraciones → Tarjetas de Pago.";
            return;
        }
        ajustarCredito();
        if (condicion === "contado") {
            // Caso 2: pago parcial -> se registra este pago y se pide la diferencia con otra forma de pago
            const falta = faltaContado();
            if (falta > 0.005) {
                propuesto = null;               // el monto parcial queda registrado
                calcular();
                $("fpMsg").textContent = "Pago registrado. Pagado S/ " + fmt(pagadoContado()) + " · Falta S/ " + fmt(falta)
                    + ": elija otra forma de pago (depósito, tarjeta...) y acepte, o pase a la pestaña Crédito.";
                const sig = METODOS.find(function (m) { return TIPOS[m] !== "credito" && !(pagos[m] > 0); });
                if (sig) {
                    const b = document.querySelector('#fpMenu button[data-m="' + sig + '"]');
                    if (b) b.focus();
                }
                return;
            }
        } else if (!(montoTipo("credito") > 0)) {
            $("fpMsg").textContent = "Lo pagado al contado ya cubre el total: no queda saldo para crédito. Vuelva a la pestaña Contado.";
            return;
        }
        const credito = condicion === "credito" && montoTipo("credito") > 0;
        if (diasCreditoFijo !== null && $("fpFechaVenc")) $("fpFechaVenc").value = fechaISO(diasCreditoFijo);
        const fv = texto("fpFechaVenc");
        if (credito && (!fv || fv < fechaISO(0))) {
            $("fpMsg").textContent = "Ingrese la fecha de vencimiento del crédito (no puede ser anterior a hoy).";
            $("fpFechaVenc").focus();
            return;
        }
        const pag = redondear(pagado());
        const base = redondear(total / (1 + IGV));
        const det = detalle();
        const resultado = {
            total: total,
            opGravada: base,
            igv: redondear(total - base),
            comision: comision(),
            tarjeta: montoTipo("tarjeta") > 0 ? tarjetaElegida() : null,
            condPago: credito ? "Credito" : "Contado",
            fechaVencimiento: credito ? fv : null,
            pagado: pag,
            vuelto: Math.max(0, redondear(pag - total)),
            pagos: Object.assign({}, pagos),
            detalle: det,
            resumen: det.map(function (d) {
                return d.metodo + (d.info && d.tipo !== "efectivo" ? " (" + d.info + ")" : "") + " S/ " + fmt(d.monto);
            }).join(" + ")
        };
        cerrar();
        if (typeof alAceptar === "function") alAceptar(resultado);
    }

    // ---------- Calculadora ----------
    let expr = "";
    function calcTecla(t) {
        if (t === "C") expr = "";
        else if (t === "⌫") expr = expr.slice(0, -1);
        else if (t === "=") {
            const limpia = expr.replace(/[^0-9+\-*/.]/g, "");
            try {
                const v = limpia ? Function('"use strict";return (' + limpia + ")")() : 0;
                expr = isFinite(v) ? String(redondear(v)) : "";
            } catch (e) { expr = ""; }
        } else if (t === "Usar") {    // envía el resultado al monto de la forma de pago activa
            const v = Math.max(0, parseFloat(expr) || 0);
            inputMonto(metodo).value = fmt(v);
            pagos[metodo] = v;
            if (propuesto === metodo) propuesto = null;
            calcular();
            $("fpCalc").classList.remove("abierto");
            return;
        } else expr += t;
        $("fpCalcPantalla").value = expr || "0";
    }

    document.addEventListener("DOMContentLoaded", function () {
        if (!$("fpOverlay")) return;

        // Formas de pago del menú (de la tabla)
        document.querySelectorAll("#fpMenu button[data-m]").forEach(function (b) {
            const m = b.dataset.m;
            METODOS.push(m);
            NOMBRES[m] = b.dataset.nombre || b.textContent.trim();
            TIPOS[m] = AYUDAS[b.dataset.tipo] ? b.dataset.tipo : "otro";
            IDS[m] = b.dataset.id || "";
            pagos[m] = 0;
        });
        metodo = METODOS[0] || "";

        document.querySelectorAll("#fpOverlay .fp-monto").forEach(function (inp) {
            inp.addEventListener("input", function () {
                // data-m del input = tipo de panel (o la clave, en el panel genérico)
                const m = inp.id === "fpMontoOtro" ? inp.dataset.m : claveDeTipo(inp.dataset.m);
                if (!m) return;
                pagos[m] = Math.max(0, parseFloat(inp.value) || 0);
                if (propuesto === m) propuesto = null;     // el cajero escribió el monto
                calcular();
            });
            inp.addEventListener("focus", function () { inp.select(); });
        });

        $("fpMenu").addEventListener("click", function (e) {
            const b = e.target.closest("button");
            if (b) elegir(b.dataset.m);
        });

        // Al cambiar de tarjeta se recalcula la comisión con su PorCom
        document.querySelectorAll('#fpOverlay input[name="fpTarjeta"]').forEach(function (r) {
            r.addEventListener("change", calcular);
        });
        // Fecha de vencimiento del crédito
        if ($("fpFechaVenc")) $("fpFechaVenc").addEventListener("change", calcular);

        // Efectivo recibido del cliente → monto en efectivo (calcula el vuelto)
        $("fpRecibido").addEventListener("input", function () {
            const r = parseFloat($("fpRecibido").value) || 0;
            const m = claveDeTipo("efectivo");
            if (r > 0 && m) {
                pagos[m] = r;
                inputMonto(m).value = fmt(r);
                if (propuesto === m) propuesto = null;
                calcular();
            }
        });

        $("fpTabContado").addEventListener("click", function () { pestana("contado"); });
        $("fpTabCredito").addEventListener("click", function () { pestana("credito"); });

        $("fpAceptar").addEventListener("click", aceptar);
        $("fpCancelar").addEventListener("click", cerrar);
        $("fpCerrarX").addEventListener("click", cerrar);

        const teclas = ["7", "8", "9", "/", "4", "5", "6", "*", "1", "2", "3", "-", "0", ".", "=", "+", "C", "⌫", "Usar"];
        teclas.forEach(function (t) {
            const b = document.createElement("button");
            b.type = "button";
            b.textContent = t;
            if ("/*-+=".indexOf(t) >= 0) b.className = "op";
            $("fpCalcTeclas").appendChild(b);
        });
        $("fpCalcTeclas").addEventListener("click", function (e) {
            if (e.target.tagName === "BUTTON") calcTecla(e.target.textContent);
        });
        $("fpBtnCalc").addEventListener("click", function () { $("fpCalc").classList.toggle("abierto"); });
        $("fpCalcCerrar").addEventListener("click", function () { $("fpCalc").classList.remove("abierto"); });

        // Esc: cierra la calculadora o la ventana; Enter en un monto: Aceptar;
        // flechas arriba / abajo: forma de pago anterior / siguiente
        // (la fecha de vencimiento usa sus propias flechas)
        document.addEventListener("keydown", function (e) {
            if (!$("fpOverlay").classList.contains("abierto")) return;
            if ((e.key === "ArrowDown" || e.key === "ArrowUp") && !$("fpCalc").classList.contains("abierto")
                    && e.target.id !== "fpFechaVenc") {
                e.preventDefault();
                if (condicion !== "contado") return;
                const lista = METODOS.filter(function (m) { return TIPOS[m] !== "credito"; });
                const i = lista.indexOf(metodo);
                const j = e.key === "ArrowDown" ? Math.min(lista.length - 1, i + 1) : Math.max(0, i - 1);
                if (j !== i) elegir(lista[j]);
                return;
            }
            if (e.key === "Escape") {
                e.preventDefault();
                if ($("fpCalc").classList.contains("abierto")) $("fpCalc").classList.remove("abierto");
                else cerrar();
            } else if (e.key === "Enter" && e.target.classList && (e.target.classList.contains("fp-monto") || e.target.id === "fpRecibido")) {
                e.preventDefault();
                aceptar();
            }
        });
    });

    window.FormasPago = { abrir: abrir, cerrar: cerrar };
})();
