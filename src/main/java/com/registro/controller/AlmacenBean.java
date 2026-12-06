package com.registro.controller;

import com.registro.dto.AlmacenDTO;
import com.registro.dto.CategoriaDTO;
import com.registro.dto.MarcasDTO;
import com.registro.dto.UsuarioDTO;
import com.registro.facade.AlmacenFACADE;
import com.registro.facade.CatalogoFACADE;
import jakarta.enterprise.context.SessionScoped;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Almacen.xhtml (solo consulta):
 *  - Inventario del almacén: sp_ReporteExistenciasProductos (AlmacenFACADE.ReporteExistenciasProductosF).
 *    Búsqueda Por Nombre, Por Categoría o Por Marca (y el estado) sobre ese listado: filtrar(...),
 *    que también usa el reporte PDF (ReporteExistenciasServlet).
 *  - Tarjetas y barras superiores: sp_ListaMontosExistenciasProductos (AlmacenFACADE.ListaMontosExistenciasProductosF).
 *  - Buscar / Limpiar: Buscar vuelve a consultar la BD con el filtro actual; Limpiar borra texto y estado.
 *  La paginación sigue en el navegador (paginacion.js, data-paginar).
 */
@Named("almacenBean")
@SessionScoped
public class AlmacenBean implements Serializable {
    private static final long serialVersionUID = 1L;

    /** Con 5 unidades o menos el producto se considera en stock bajo (misma regla de la plantilla). */
    private static final double STOCK_BAJO = 5;
    private static final String EST_DISPONIBLE = "disponible";
    private static final String EST_BAJO = "bajo";
    private static final String EST_AGOTADO = "agotado";

    /** Filtro enviado a los SP: vacío = todos los productos. */
    private static final String FILTRO_SP = "";

    public static final String CRIT_NOMBRE = "NOMBRE";
    public static final String CRIT_CATEGORIA = "CATEGORIA";
    public static final String CRIT_MARCA = "MARCA";

    /** Criterio de búsqueda: NOMBRE, CATEGORIA o MARCA. */
    private String criterio = CRIT_NOMBRE;
    private String textoBusqueda;
    /** 0 = todas las categorías / marcas. */
    private int categoriaId;
    private int marcaId;
    private List<CategoriaDTO> listaCategorias = new ArrayList<>();
    private List<MarcasDTO> listaMarcas = new ArrayList<>();
    /** "" (todos), disponible, bajo o agotado. */
    private String estadoFiltro = "";

    private List<AlmacenDTO> listaCompleta = new ArrayList<>();
    private List<AlmacenDTO> lista = new ArrayList<>();
    private AlmacenDTO montos;
    private double unidades;

    /** Al abrir Almacen.xhtml: consulta existencias y totales con el último filtro usado. */
    public void prepararListado() {
        if (FacesContext.getCurrentInstance().isPostback()) return;
        CatalogoFACADE catalogo = new CatalogoFACADE();
        listaCategorias = catalogo.ListaCategorias();
        listaMarcas = catalogo.ListaMarcas();
        consultar();
    }

    // ------------------------------------------------------------------ acciones

    public String buscar() {
        consultar();
        return null;
    }

    public String limpiar() {
        criterio = CRIT_NOMBRE;
        textoBusqueda = null;
        categoriaId = 0;
        marcaId = 0;
        estadoFiltro = "";
        consultar();
        return null;
    }

    // ------------------------------------------------------------------ internos

    private void consultar() {
        AlmacenFACADE f = new AlmacenFACADE();
        String emp = codEmp();

        List<AlmacenDTO> datos = f.ReporteExistenciasProductosF(emp, FILTRO_SP);
        listaCompleta = datos == null ? new ArrayList<>() : datos;
        montos = f.ListaMontosExistenciasProductosF(emp, FILTRO_SP);

        unidades = 0;
        for (AlmacenDTO a : listaCompleta) unidades += a.getStockFinal();

        lista = filtrar(listaCompleta, criterio, textoBusqueda, categoriaId, marcaId, estadoFiltro);
    }

    /**
     * Filtro de Inventario (pantalla y reporte PDF):
     *  - NOMBRE: el nombre del producto contiene el texto (vacío = todos).
     *  - CATEGORIA / MARCA: Categoria_ID / MarcaProducto_ID igual al elegido (0 = todas).
     *  - estado: "", disponible, bajo o agotado (estadoStock).
     */
    public static List<AlmacenDTO> filtrar(List<AlmacenDTO> datos, String criterio, String texto,
                                           int categoriaId, int marcaId, String estado) {
        String t = texto == null ? "" : texto.trim().toLowerCase();
        String est = estado == null ? "" : estado.trim();
        List<AlmacenDTO> resultado = new ArrayList<>();
        for (AlmacenDTO a : datos) {
            if (!est.isEmpty() && !est.equals(estadoStock(a.getStockFinal()))) continue;
            switch (criterio == null ? CRIT_NOMBRE : criterio) {
                case CRIT_CATEGORIA -> { if (categoriaId > 0 && a.getCategoria_ID() != categoriaId) continue; }
                case CRIT_MARCA -> { if (marcaId > 0 && a.getMarcaProducto_ID() != marcaId) continue; }
                default -> { if (!t.isEmpty() && !nz(a.getProductos()).toLowerCase().contains(t)) continue; }
            }
            resultado.add(a);
        }
        return resultado;
    }

    /** Texto del filtro aplicado (subtítulo de la grilla y del reporte PDF). */
    public String getDescripcionFiltro() {
        String d;
        switch (criterio == null ? CRIT_NOMBRE : criterio) {
            case CRIT_CATEGORIA -> d = categoriaId > 0 ? "Categoría: " + nombreCategoria() : "Todas las categorías";
            case CRIT_MARCA -> d = marcaId > 0 ? "Marca: " + nombreMarca() : "Todas las marcas";
            default -> d = textoBusqueda == null || textoBusqueda.isBlank()
                    ? "Todos los productos" : "Nombre: \"" + textoBusqueda.trim() + "\"";
        }
        String est = estadoFiltro == null ? "" : estadoFiltro;
        return switch (est) {
            case EST_DISPONIBLE -> d + " · Disponibles";
            case EST_BAJO -> d + " · Stock bajo";
            case EST_AGOTADO -> d + " · Agotados";
            default -> d;
        };
    }

    private String nombreCategoria() {
        for (CategoriaDTO c : listaCategorias) if (c.getCategoria_ID() == categoriaId) return nz(c.getNombre());
        return String.valueOf(categoriaId);
    }

    private String nombreMarca() {
        for (MarcasDTO mm : listaMarcas) if (mm.getMarca_ID() == marcaId) return nz(mm.getNombre());
        return String.valueOf(marcaId);
    }

    private static String nz(String s) {
        return s == null ? "" : s.trim();
    }

    /** Empresa del usuario que inició sesión; "01" si no tiene (igual que CatalogoBean). */
    private String codEmp() {
        Object u = FacesContext.getCurrentInstance().getExternalContext().getSessionMap().get("usuarioAutenticado");
        if (u instanceof UsuarioDTO dto && dto.getCodEmp() != null && !dto.getCodEmp().isBlank()) {
            return dto.getCodEmp().trim();
        }
        return "01";
    }

    // ------------------------------------------------------------------ estado de cada fila

    /** disponible, bajo o agotado según el stock final. */
    public String estado(AlmacenDTO a) {
        return estadoStock(a.getStockFinal());
    }

    /** Misma regla para la pantalla y el reporte PDF (ReporteExistenciasServlet). */
    public static String estadoStock(double s) {
        if (s <= 0) return EST_AGOTADO;
        if (s <= STOCK_BAJO) return EST_BAJO;
        return EST_DISPONIBLE;
    }

    public String etiquetaEstado(AlmacenDTO a) {
        switch (estado(a)) {
            case EST_AGOTADO: return "Agotado";
            case EST_BAJO: return "Stock bajo";
            default: return "Disponible";
        }
    }

    /** Clase extra de la celda de stock: alerta, agotado o vacío. */
    public String claseStock(AlmacenDTO a) {
        switch (estado(a)) {
            case EST_AGOTADO: return "agotado";
            case EST_BAJO: return "alerta";
            default: return "";
        }
    }

    // ------------------------------------------------------------------ tarjetas y barras

    /** Productos registrados (CantItems del SP; si no hay datos, los del listado). */
    public int getTotalProductos() {
        return montos != null ? (int) Math.round(montos.getCantItems()) : listaCompleta.size();
    }

    public double getUnidadesDisponibles() { return unidades; }

    public int getProductosAgotados() {
        return montos != null ? (int) Math.round(montos.getCantItemsSinStock()) : 0;
    }

    public int getProductosStockBajo() {
        return montos != null ? (int) Math.round(montos.getCantItemsStockMin()) : 0;
    }

    public int getProductosDisponibles() {
        return Math.max(getTotalProductos() - getProductosAgotados() - getProductosStockBajo(), 0);
    }

    public int getRequierenReposicion() { return getProductosAgotados() + getProductosStockBajo(); }

    public double getTotalValorizado() { return montos == null ? 0 : montos.getTotalValorizado(); }

    public int getPorcentajeDisponible() { return porcentaje(getProductosDisponibles()); }
    public int getPorcentajeStockBajo() { return porcentaje(getProductosStockBajo()); }
    public int getPorcentajeAgotado() { return porcentaje(getProductosAgotados()); }

    private int porcentaje(int parte) {
        int total = getTotalProductos();
        return total <= 0 ? 0 : Math.min(100, (int) Math.round(parte * 100.0 / total));
    }

    /** "1 producto" / "N productos". */
    public String textoProductos(int n) {
        return n + (n == 1 ? " producto" : " productos");
    }

    // ------------------------------------------------------------------ getters / setters
    
  
    public List<AlmacenDTO> getLista() { return lista; }
    public int getTotalResultados() { return lista.size(); }
    public String getTextoBusqueda() { return textoBusqueda; }
    public void setTextoBusqueda(String textoBusqueda) { this.textoBusqueda = textoBusqueda; }
    public String getEstadoFiltro() { return estadoFiltro; }
    public String getCriterio() { return criterio; }
    public void setCriterio(String criterio) { this.criterio = criterio == null || criterio.isBlank() ? CRIT_NOMBRE : criterio; }
    public int getCategoriaId() { return categoriaId; }
    public void setCategoriaId(int categoriaId) { this.categoriaId = categoriaId; }
    public int getMarcaId() { return marcaId; }
    public void setMarcaId(int marcaId) { this.marcaId = marcaId; }
    public List<CategoriaDTO> getListaCategorias() { return listaCategorias; }
    public List<MarcasDTO> getListaMarcas() { return listaMarcas; }
    public void setEstadoFiltro(String estadoFiltro) { this.estadoFiltro = estadoFiltro; }
}
