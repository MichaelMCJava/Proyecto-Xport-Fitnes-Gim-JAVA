package com.registro.controller;

import com.registro.dto.AlmacenDTO;
import com.registro.dto.CategoriaDTO;
import com.registro.dto.MarcasDTO;
import com.registro.dto.UsuarioDTO;
import com.registro.facade.AlmacenFACADE;
import com.registro.facade.CatalogoFACADE;
import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Actualizar Stock de Inventario (ActualizarStockInventario.xhtml), igual que
 * frm_Actualizar_Stock_InventarioXAlmacenes de SistemaComercial:
 *  - Buscar por Código o Nombre [F1], Código de Barra [F2], Categoría [F3] o Marca [F5].
 *  - Grilla CÓDIGO, DESCRIPCIÓN, MARCA, CATEGORÍA, U.MEDIDA, STOCK SISTEMA, STOCK REAL (editable,
 *    solo números) y DIFERENCIA (Stock Real - Stock Sistema).
 *  - Actualizar [F4]: por cada artículo con diferencia se ejecutan sp_Update_Stock_ArticulosXAlmacenes
 *    y sp_InsertaInventarioInconsistenciaStock (los mismos de Update_Stock_ArticulosXAlmacenesF e
 *    InsertaInventarioInconsistenciaStockF), todos en una sola transacción (ActualizarStockInventarioF).
 *  - Reporte [F6]: PDF de ajustes de stock de la fecha (ReporteAjustesStockServlet,
 *    AlmacenFACADE.ListaInventarioAjustesStockF). La página solo da la fecha inicial (hoy).
 *  - Salir [ESC].
 * Los artículos se consultan con sp_ReporteExistenciasProductos (AlmacenFACADE.ReporteExistenciasProductosF).
 */
@Named("actualizarStockBean")
@ViewScoped
public class ActualizarStockBean implements Serializable {
    private static final long serialVersionUID = 1L;

    /** Una fila de la grilla: Stock Sistema (BD), Stock Real (lo contado) y la Diferencia. */
    public static class Fila implements Serializable {
        private static final long serialVersionUID = 1L;
        private final String codigo;
        private final String descripcion;
        private final String marca;
        private final String categoria;
        private final String unidadMedida;
        private double stockSistema;
        private Double stockReal;
        /** Diferencia que se grabó con Actualizar [F4] (null si aún no se grabó en esta lista). */
        private Double ajusteGrabado;

        /** Fila desde sp_ReporteExistenciasProductos (AlmacenFACADE.ReporteExistenciasProductosF). */
        Fila(AlmacenDTO p) {
            codigo = texto(p.getidproducto());
            String desc = texto(p.getDescripcion());
            descripcion = desc.isEmpty() ? texto(p.getProductos()) : desc;
            marca = texto(p.getMarcaProducto());
            categoria = texto(p.getCategoria());
            unidadMedida = texto(p.getUnidadMedida());
            stockSistema = p.getStockFinal();
            stockReal = p.getStockFinal();
        }

        public String getCodigo() { return codigo; }
        public String getDescripcion() { return descripcion; }
        public String getMarca() { return marca; }
        public String getCategoria() { return categoria; }
        public String getUnidadMedida() { return unidadMedida; }
        public double getStockSistema() { return stockSistema; }
        public Double getStockReal() { return stockReal; }
        public void setStockReal(Double stockReal) { this.stockReal = stockReal; }

        /** Diferencia = Stock Real - Stock Sistema (dataGridView1_CellValueChanged del WinForm). */
        public double getDiferencia() {
            return stockReal == null ? 0.0 : redondear(stockReal - stockSistema);
        }

        boolean cambio() {
            return stockReal != null && Math.abs(stockReal - stockSistema) > 0.0001;
        }

        /**
         * Después de Actualizar, Stock Sistema ya es igual al Stock Real y la diferencia pendiente es 0;
         * la columna Diferencia muestra entonces el ajuste que se grabó (hasta que se vuelva a editar la fila).
         */
        public Double getAjusteGrabado() { return ajusteGrabado; }

        /** true si la columna Diferencia debe mostrar el ajuste grabado en lugar de la diferencia pendiente. */
        public boolean isMostrarAjuste() { return ajusteGrabado != null && !cambio(); }

        /** Valor que se muestra en la columna Diferencia. */
        public double getDiferenciaMostrada() { return isMostrarAjuste() ? ajusteGrabado : getDiferencia(); }

        /** "+3", "-2.5" o "0" (mismo formato que calcula la página al escribir). */
        public String getDiferenciaTexto() {
            double v = Math.round(getDiferenciaMostrada() * 100) / 100.0;
            if (v == 0) return "0";
            String t = v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v);
            return v > 0 ? "+" + t : t;
        }
    }

    private String criterio = "CODNOMBRE";
    private String texto;
    private int categoriaId;
    private int marcaId;

    private List<CategoriaDTO> listaCategorias = new ArrayList<>();
    private List<MarcasDTO> listaMarcas = new ArrayList<>();
    private List<Fila> filas = new ArrayList<>();
    private String descripcionLista = "Busque los artículos cuyo stock desea actualizar.";

    /** Fecha inicial del campo del reporte (el PDF lo genera ReporteAjustesStockServlet). */
    private final LocalDate fechaReporte = LocalDate.now();

    @PostConstruct
    public void init() {
        CatalogoFACADE catalogo = new CatalogoFACADE();
        listaCategorias = catalogo.ListaCategorias();
        listaMarcas = catalogo.ListaMarcas();
    }

    /** viewAction: solo el administrador (o Sistemas) puede cambiar el stock. */
    public String verificarAcceso() {
        Object esAdmin = FacesContext.getCurrentInstance().getExternalContext().getSessionMap().get("esAdmin");
        return Boolean.TRUE.equals(esAdmin) ? null : "/dashboard.xhtml?faces-redirect=true";
    }

    /**
     * Artículos desde sp_ReporteExistenciasProductos (el mismo de Almacén > Ver Existencias).
     * Filtro vacío = todos; si no, busca por nombre, código, código de barra, categoría o marca.
     */
    private List<AlmacenDTO> consultar(String filtro) {
        List<AlmacenDTO> lista = new AlmacenFACADE().ReporteExistenciasProductosF(codEmp(), filtro);
        return lista == null ? new ArrayList<>() : lista;
    }

    // ------------------------------------------------------------------ búsqueda

    public void buscar() {
        String t = texto(texto);
        List<AlmacenDTO> encontrados = new ArrayList<>();

        switch (criterio) {
            case "BARRA" -> {
                if (t.isEmpty()) { error("Escanee o escriba el código de barra."); return; }
                encontrados = consultar(t);
                texto = "";
                if (encontrados.isEmpty()) {
                    error("Artículo no registrado con el código de barra " + t + ".");
                    filas = new ArrayList<>();
                    return;
                }
                descripcionLista = "Código de barra " + t;
            }
            case "CATEGORIA" -> {
                String nombre = nombreCategoria(categoriaId);
                if (nombre == null) { error("Seleccione la categoría."); return; }
                for (AlmacenDTO p : consultar("")) {
                    if (p.getCategoria_ID() == categoriaId) encontrados.add(p);
                }
                descripcionLista = "Categoría: " + nombre;
            }
            case "MARCA" -> {
                String nombre = nombreMarca(marcaId);
                if (nombre == null) { error("Seleccione la marca."); return; }
                for (AlmacenDTO p : consultar("")) {
                    if (p.getMarcaProducto_ID() == marcaId) encontrados.add(p);
                }
                descripcionLista = "Marca: " + nombre;
            }
            default -> {
                // Código exacto primero (como ListaProductosXCodigoXAlmacenes); si no, todo lo que coincida
                List<AlmacenDTO> lista = consultar(t);
                for (AlmacenDTO p : lista) {
                    if (!t.isEmpty() && t.equalsIgnoreCase(texto(p.getidproducto()))) encontrados.add(p);
                }
                if (encontrados.isEmpty()) encontrados = lista;
                descripcionLista = t.isEmpty() ? "Todos los artículos" : "Código o nombre: " + t;
            }
        }

        filas = new ArrayList<>();
        for (AlmacenDTO p : encontrados) filas.add(new Fila(p));
        if (filas.isEmpty()) info("No se encontraron artículos con esa condición.");
    }

    // ------------------------------------------------------------------ grabar

    /**
     * Actualizar [F4]: como UpdateStock2 del WinForm, solo los artículos con Diferencia distinta de 0.
     * Cada uno pasa por sp_Update_Stock_ArticulosXAlmacenes y sp_InsertaInventarioInconsistenciaStock.
     */
    public void actualizar() {
        if (filas.isEmpty()) {
            error("No hay artículos en la lista para actualizar. Busque primero los artículos.");
            return;
        }

        for (Fila f : filas) {
            if (f.getStockReal() == null) {
                error("Ingrese el stock real del artículo " + f.getCodigo() + " (no se aceptan datos vacíos).");
                return;
            }
            if (f.getStockReal() < 0) {
                error("El stock real del artículo " + f.getCodigo() + " no puede ser negativo.");
                return;
            }
        }

        UsuarioDTO usuario = usuario();
        String codEmp = codEmp();
        AlmacenFACADE facade = new AlmacenFACADE();
        int codAlmacen = facade.AlmacenPrincipalF(codEmp);
        LocalDate hoy = LocalDate.now();

        List<AlmacenDTO> cambios = new ArrayList<>();
        for (Fila f : filas) {
            if (!f.cambio()) continue;
            AlmacenDTO a = new AlmacenDTO();
            a.setCodAlmacen(codAlmacen);
            a.setFechaInv(hoy.atStartOfDay());
            a.setPersonal_ID(usuario == null ? 0 : usuario.getPersonal_ID());
            a.setResponsable(responsable(usuario));
            a.setCodProd(f.getCodigo());
            a.setStockSistema(f.getStockSistema());
            a.setStockReal(f.getStockReal());
            a.setDiferencia(f.getDiferencia());
            a.setObservacion("Actualización de stock por inventario");
            a.setCodEmp(codEmp);
            cambios.add(a);
        }

        if (cambios.isEmpty()) {
            info("No hay diferencias entre el Stock Sistema y el Stock Real para grabar.");
            return;
        }

        String falla = facade.ActualizarStockInventarioF(cambios);
        if (falla != null) {
            error(falla);
            return;
        }

        // Stock Sistema pasa a ser el stock grabado; la Diferencia sigue mostrando el ajuste aplicado
        for (Fila f : filas) {
            if (f.cambio()) {
                f.ajusteGrabado = f.getDiferencia();
                f.stockSistema = f.getStockReal();
            }
        }

        info("Se hicieron los cambios correctamente: " + cambios.size()
                + (cambios.size() == 1 ? " artículo actualizado." : " artículos actualizados.")
                + " Puede verlos con el botón Reporte.");
    }

    /** Salir [ESC]. */
    public String salir() {
        return "/Almacen.xhtml?faces-redirect=true";
    }

    // ------------------------------------------------------------------ apoyo

    public int getTotalCambios() {
        int n = 0;
        for (Fila f : filas) if (f.cambio()) n++;
        return n;
    }

    private String nombreCategoria(int id) {
        for (CategoriaDTO c : listaCategorias) if (c.getCategoria_ID() == id) return texto(c.getNombre());
        return null;
    }

    private String nombreMarca(int id) {
        for (MarcasDTO m : listaMarcas) if (m.getMarca_ID() == id) return texto(m.getNombre());
        return null;
    }

    private UsuarioDTO usuario() {
        Object u = FacesContext.getCurrentInstance().getExternalContext().getSessionMap().get("usuarioAutenticado");
        return u instanceof UsuarioDTO dto ? dto : null;
    }

    /** Empresa del usuario que inició sesión; "01" si no tiene (igual que AlmacenBean). */
    private String codEmp() {
        UsuarioDTO dto = usuario();
        if (dto != null && dto.getCodEmp() != null && !dto.getCodEmp().isBlank()) {
            return dto.getCodEmp().trim();
        }
        return "01";
    }

    /** Responsable (varchar(50)): el usuario, como Ventas.ClsVariables.Usuario del WinForm. */
    private static String responsable(UsuarioDTO u) {
        if (u == null) return "";
        String r = texto(u.getUsuario()).isEmpty() ? texto(u.getNombreCompleto()) : texto(u.getUsuario());
        return r.length() > 50 ? r.substring(0, 50) : r;
    }

    private static double redondear(double v) {
        return Math.round(v * 10000.0) / 10000.0;
    }

    private static String texto(String s) {
        return s == null ? "" : s.trim();
    }

    private void info(String texto) {
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_INFO, texto, null));
    }

    private void error(String texto) {
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, texto, null));
    }

    // ------------------------------------------------------------------ getters / setters

    public String getCriterio() { return criterio; }
    public void setCriterio(String criterio) { this.criterio = criterio == null ? "CODNOMBRE" : criterio; }
    public String getTexto() { return texto; }
    public void setTexto(String texto) { this.texto = texto; }
    public int getCategoriaId() { return categoriaId; }
    public void setCategoriaId(int categoriaId) { this.categoriaId = categoriaId; }
    public int getMarcaId() { return marcaId; }
    public void setMarcaId(int marcaId) { this.marcaId = marcaId; }
    public List<CategoriaDTO> getListaCategorias() { return listaCategorias; }
    public List<MarcasDTO> getListaMarcas() { return listaMarcas; }
    public List<Fila> getFilas() { return filas; }
    public String getDescripcionLista() { return descripcionLista; }
    public LocalDate getFechaReporte() { return fechaReporte; }
}
