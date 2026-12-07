/*
 * Un solo usuario y una sola pestaña a la vez en un formulario de proceso
 * (BloqueoProcesos / BloqueoProcesoServlet / BloqueoProcesoFilter).
 * Uso en la página:
 *   <script src=".../js/bloqueo-proceso.js" data-pagina="/RegistrarCierreCaja.xhtml" data-contexto="#{request.contextPath}"></script>
 *  - Cada vez que se abre la página genera un identificador de pestaña y "toma" el proceso. Si ya lo tiene
 *    otro usuario u otra pestaña/ventana de este navegador, regresa al Dashboard con el aviso.
 *  - Pone el identificador en los campos ocultos name="bloqueoTab" de los formularios (el bean lo valida al grabar).
 *  - Cada 30 s avisa al servidor que la página sigue abierta (si no llega en 90 s, otro puede entrar) y
 *    cuánto tiempo lleva sin actividad.
 *  - Inactividad: sin mouse, teclado, clic ni desplazamiento durante el límite del servidor (15 min) se
 *    libera el proceso. 2 minutos antes muestra un aviso con cuenta regresiva; cualquier actividad lo cancela.
 *  - Al salir de la página (otra opción del menú, cerrar la pestaña) libera el proceso.
 *  - Si el servidor responde que otro lo tomó, muestra un aviso y deshabilita los botones.
 */
(function () {
    "use strict";

    const script = document.currentScript;
    const pagina = script && script.getAttribute("data-pagina");
    if (!pagina) return;
    const contexto = script.getAttribute("data-contexto") || "";
    const url = contexto + "/bloqueo-proceso";
    // Identificador de esta pestaña. Al recargar o enviar el formulario completo se reutiliza (se deja en
    // sessionStorage al salir y se consume al cargar); una pestaña o ventana nueva genera uno propio.
    const llave = "bloqueoTab:" + pagina;
    let previo = null;
    try { previo = sessionStorage.getItem(llave); sessionStorage.removeItem(llave); } catch (e) { /* sin storage */ }
    const tab = previo || ((window.crypto && crypto.randomUUID) ? crypto.randomUUID()
        : Date.now().toString(36) + Math.random().toString(36).slice(2));
    function recordarTab() { try { sessionStorage.setItem(llave, tab); } catch (e) { /* sin storage */ } }

    const AVISO_ANTES = 120;   // segundos antes del límite en que aparece la cuenta regresiva
    let limite = 900;          // segundos de inactividad permitidos (lo confirma el servidor)
    let ultimaActividad = Date.now();
    let enviando = false;      // envío normal de un formulario de esta misma página
    let activo = false;        // la pestaña ya tiene el proceso
    let perdido = false;
    let cartel = null;

    function inactivoSeg() { return Math.floor((Date.now() - ultimaActividad) / 1000); }

    function datos(accion) {
        return "pagina=" + encodeURIComponent(pagina) + "&tab=" + encodeURIComponent(tab) + "&accion=" + accion
            + "&inactivo=" + inactivoSeg();
    }

    function enviar(accion) {
        return fetch(url, {
            method: "POST", credentials: "same-origin",
            headers: { "Content-Type": "application/x-www-form-urlencoded" }, body: datos(accion)
        }).then(function (r) {
            const l = parseInt(r.headers.get("X-Bloqueo-Inactividad"), 10);
            if (l > 0) limite = l;
            return r;
        });
    }

    function ponerTab() {
        document.querySelectorAll("input[name=bloqueoTab]").forEach(function (i) { i.value = tab; });
    }

    function salirAlDashboard() {
        perdido = true;
        window.location.replace(contexto + "/dashboard.xhtml?aviso=proceso-ocupado");
    }

    /** Cartel fijo arriba de la página (rojo = perdido, ámbar = aviso de inactividad). */
    function mostrarCartel(texto, rojo, conBoton) {
        if (!cartel) {
            cartel = document.createElement("div");
            cartel.setAttribute("role", "alert");
            document.body.appendChild(cartel);
        }
        cartel.style.cssText = "position:fixed;left:50%;top:16px;transform:translateX(-50%);z-index:9999;max-width:640px;"
            + "display:flex;align-items:center;gap:12px;padding:12px 18px;border-radius:9px;"
            + "font:600 13px/1.5 system-ui,sans-serif;box-shadow:0 8px 24px rgba(16,38,83,.18);"
            + (rojo ? "background:#FEF3F2;border:1px solid #FECDCA;color:#B42318;"
                    : "background:#FFF7E6;border:1px solid #FCD9A0;color:#92400E;");
        cartel.textContent = "";
        const span = document.createElement("span");
        span.textContent = texto;
        cartel.appendChild(span);
        if (conBoton) {
            const b = document.createElement("a");
            b.href = window.location.pathname;
            b.textContent = "Volver a ingresar";
            b.style.cssText = "flex:none;padding:7px 12px;border-radius:8px;background:#102653;color:#fff;text-decoration:none";
            cartel.appendChild(b);
        }
    }

    function quitarCartel() {
        if (cartel && !perdido) { cartel.remove(); cartel = null; }
    }

    function deshabilitar() {
        document.querySelectorAll("main button, main input[type=submit], main a.cj-btn").forEach(function (b) {
            b.setAttribute("disabled", "disabled");
            b.style.pointerEvents = "none";
            b.style.opacity = ".5";
        });
    }

    function avisoPerdido() {
        if (perdido) return;
        perdido = true;
        deshabilitar();
        mostrarCartel("Este proceso se abrió en otra pestaña o por otro usuario porque esta página dejó de responder. "
            + "Para evitar registros duplicados ya no puede grabar aquí; vuelva a entrar cuando esté libre.", true, false);
    }

    /** Se cumplió el tiempo sin actividad: suelta el proceso para que otros puedan ingresar. */
    function caducar() {
        if (perdido) return;
        perdido = true;
        if (activo) enviar("liberar").catch(function () { /* caduca solo en el servidor */ });
        deshabilitar();
        const min = Math.round(limite / 60);
        mostrarCartel("Se liberó este proceso por inactividad (" + min + (min === 1 ? " minuto" : " minutos") + " sin uso) para que "
            + "otros usuarios puedan ingresar. No se grabó nada.", true, true);
    }

    /** Cada 5 s: cuenta regresiva o caducidad por inactividad. */
    function revisarInactividad() {
        if (perdido || !activo) return;
        const resta = limite - inactivoSeg();
        if (resta <= 0) { caducar(); return; }
        if (resta <= AVISO_ANTES) {
            const m = Math.floor(resta / 60), s = resta % 60;
            mostrarCartel("Por inactividad, este proceso se liberará en " + m + ":" + (s < 10 ? "0" : "") + s
                + ". Mueva el mouse o presione una tecla para continuar.", false, false);
        } else {
            quitarCartel();
        }
    }

    function actividad() {
        if (perdido) return;
        const avisando = limite - inactivoSeg() <= AVISO_ANTES;
        ultimaActividad = Date.now();
        if (avisando) { quitarCartel(); latido(); }   // confirma enseguida al servidor
    }

    /** Al cargar: toma el proceso. Un reintento por si la pestaña anterior (recarga) aún no lo soltó. */
    function tomar(reintento) {
        enviar("tomar").then(function (r) {
            if (r.status === 204) { activo = true; return; }
            if (r.status === 409 && !reintento) { setTimeout(function () { tomar(true); }, 1500); return; }
            if (r.status === 409) salirAlDashboard();
        }).catch(function () {
            if (!reintento) setTimeout(function () { tomar(true); }, 3000);
        });
    }

    function latido() {
        if (perdido || !activo) return;
        enviar("latido").then(function (r) {
            if (r.status !== 409) return;
            if (r.headers.get("X-Bloqueo-Motivo") === "inactividad") caducar(); else avisoPerdido();
        }).catch(function () { /* sin red: se reintenta en el siguiente latido */ });
    }

    ponerTab();
    document.addEventListener("DOMContentLoaded", ponerTab);
    // Después de cada ajax de JSF los campos ocultos pueden volver a pintarse
    const faces = window.faces || window.jsf;
    if (faces && faces.ajax) faces.ajax.addOnEvent(function (d) { if (d.status === "success") ponerTab(); });

    ["mousemove", "mousedown", "keydown", "wheel", "scroll", "touchstart", "input"].forEach(function (ev) {
        window.addEventListener(ev, actividad, { passive: true, capture: true });
    });

    tomar(false);
    setInterval(latido, 30000);
    setInterval(revisarInactividad, 5000);
    document.addEventListener("visibilitychange", function () {
        if (document.visibilityState === "visible") { revisarInactividad(); latido(); }
    });

    document.addEventListener("submit", function () { enviando = true; ponerTab(); recordarTab(); }, true);
    window.addEventListener("pagehide", function () {
        if (perdido || !activo) return;
        recordarTab();                       // por si es una recarga de esta misma pestaña
        if (enviando) return;
        const cuerpo = new Blob([datos("liberar")], { type: "application/x-www-form-urlencoded" });
        if (navigator.sendBeacon) navigator.sendBeacon(url, cuerpo);
    });
})();
