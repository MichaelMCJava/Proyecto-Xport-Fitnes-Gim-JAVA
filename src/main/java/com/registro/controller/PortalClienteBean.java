package com.registro.controller;

import com.registro.dto.ClienteDTO;
import com.registro.dto.PortalClienteDTO;
import com.registro.facade.ClienteFACADE;
import jakarta.annotation.PostConstruct;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpServletRequest;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Portal del Cliente (CLIENTE.xhtml, menú Socios -> Portal del Cliente).
 *
 * Inicio de sesión propio del socio, independiente del personal del gimnasio:
 *   usuario    = correo registrado del socio (Cliente.Correo)
 *   contraseña = su código de socio (Cliente.Cliente_ID)
 * Se valida con ClienteFACADE.lista_ClienteXCorreoCodigoF (sp_lista_ClienteXCorreoCodigo). Al entrar se guarda
 * el código en la sesión ("clientePortal") y se muestran: membresía actual, cronograma de clases, clases
 * asistidas y cuántas quedan, valor de la membresía ACTIVA y la deuda pendiente (ClienteFACADE.CargarPortalClienteF).
 */
@Named("portalClienteBean")
@ViewScoped
public class PortalClienteBean implements Serializable {
    private static final long serialVersionUID = 1L;

    /** Atributo de sesión con el Cliente_ID del socio que inició sesión en el portal. */
    static final String SESION_CLIENTE = "clientePortal";
    static final String SESION_CORREO = "clientePortalCorreo";
    private static final DateTimeFormatter FECHA_LARGA =
            DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", new Locale("es", "PE"));

    private transient ClienteFACADE facade;

    // Formulario de ingreso
    private String correo;
    private String clave;
    private String error = "";

    private PortalClienteDTO datos;

    private ClienteFACADE facade() {
        if (facade == null) facade = new ClienteFACADE();
        return facade;
    }

    /** Si el socio ya inició sesión, se cargan sus datos. */
    @PostConstruct
    public void init() {
        ExternalContext ec = FacesContext.getCurrentInstance().getExternalContext();
        Object id = ec.getSessionMap().get(SESION_CLIENTE);
        Object mail = ec.getSessionMap().get(SESION_CORREO);
        if (id instanceof String && mail instanceof String) {
            cargar((String) mail, (String) id);
        }
    }

    /** Botón Ingresar. */
    public String ingresar() {
        error = "";
        String c = limpiar(correo).toLowerCase(Locale.ROOT);
        String k = limpiar(clave).replaceAll("\\s", "");
        if (c.isEmpty() || k.isEmpty()) {
            error = "Ingrese su correo y su contraseña (código de socio).";
            return null;
        }
        // Cliente_ID es CHAR(8): si el socio escribe el código sin los ceros de la izquierda, se completa.
        boolean ok = cargar(c, k);
        if (!ok && error.isEmpty() && k.matches("\\d{1,7}")) {
            k = String.format("%8s", k).replace(' ', '0');
            ok = cargar(c, k);
        }
        if (!ok) {
            if (error.isEmpty()) error = "Correo o contraseña incorrectos.";
            // Solo para diagnóstico en el log de Tomcat: el correo y el largo del código (nunca el código).
            System.err.println("[PortalCliente] Ingreso rechazado: correo=" + c + " largoCodigo=" + k.length());
            clave = null;
            return null;
        }
        // Nueva sesión: evita reutilizar el identificador anterior (fijación de sesión)
        HttpServletRequest req = (HttpServletRequest) FacesContext.getCurrentInstance().getExternalContext().getRequest();
        req.changeSessionId();
        ExternalContext ec = FacesContext.getCurrentInstance().getExternalContext();
        ec.getSessionMap().put(SESION_CLIENTE, datos.getClienteId());
        ec.getSessionMap().put(SESION_CORREO, c);
        clave = null;
        return null;
    }

    /**
     * Quita espacios normales e invisibles que agregan algunos teclados de celular o el copiar/pegar
     * (espacio duro U+00A0, espacios de ancho cero U+200B..U+200D, U+2060 y BOM U+FEFF).
     */
    private static String limpiar(String s) {
        if (s == null) return "";
        return s.replaceAll("[\\u00A0\\u200B-\\u200D\\u2060\\uFEFF]", "").trim();
    }

    /** Valida correo + código y arma la información del portal. */
    private boolean cargar(String mail, String codigo) {
        try {
            ClienteDTO cli = facade().lista_ClienteXCorreoCodigoF(mail, codigo);
            if (cli == null) {
                datos = null;
                return false;
            }
            datos = facade().CargarPortalClienteF(MembresiaBean.COD_EMP_DEFECTO, cli);
            return true;
        } catch (RuntimeException ex) {
            datos = null;
            error = "No se pudo consultar su información. Intente nuevamente.";
            return false;
        }
    }

    /** Cerrar sesión del portal (no toca la sesión del personal si la hubiera). */
    public String salir() {
        ExternalContext ec = FacesContext.getCurrentInstance().getExternalContext();
        ec.getSessionMap().remove(SESION_CLIENTE);
        ec.getSessionMap().remove(SESION_CORREO);
        datos = null;
        correo = null;
        clave = null;
        return "/CLIENTE.xhtml?faces-redirect=true";
    }

    // ---------------------------------------------------------------- vista

    public boolean isAutenticado() { return datos != null; }
    public PortalClienteDTO getDatos() { return datos; }
    public String getHoy() { return LocalDate.now().format(FECHA_LARGA); }

    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getClave() { return clave; }
    public void setClave(String clave) { this.clave = clave; }
    public String getError() { return error; }
}
