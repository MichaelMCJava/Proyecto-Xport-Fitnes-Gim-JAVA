package com.registro.controller;

import com.registro.config.AlmacenImagenesProducto;
import com.registro.dto.CategoriaDTO;
import com.registro.dto.MarcasDTO;
import com.registro.dto.CatalogoDTO;
import com.registro.dto.UsuarioDTO;
import com.registro.facade.CatalogoFACADE;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.SessionScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;
import jakarta.servlet.http.Part;
import java.io.IOException;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**

 * Lo usan dos páginas:
 *  - RegistrarProducto.xhtml: solo el formulario para grabar y actualizar.
 *  - Productos.xhtml: el listado con los filtros de búsqueda, editar y eliminar.
 *  - Nuevo (F2): limpia el formulario y autogenera el código (sp_autogenera_codprod).
 *  - Grabar (F3): sp_Insert_Productos.
 *  - Actualizar (F4): sp_Update_Productos, o sp_Update_Productos2 (sin stock) si el producto ya tiene ventas.
 *  - Eliminar (botón de cada fila): no borra, deja el producto Inactivo (sp_Update_Estado_Producto).
 *  - Buscar (F5) según la condición marcada: nombre (sp_buscaProdxNomTotAct), marca
 *    (sp_buscaProdxMarcaActivo), código de barra o categoría (filtrando sp_Lista_ProductosGral_Activos).
 *  - Listar (F7): productos activos (sp_Lista_ProductosGral_Activos).
 *  - Imagen (Productos.Imagen): se sube un archivo (se guarda en el servidor y se graba su nombre) o se
 *    pega una URL externa (se graba la URL). Ver AlmacenImagenesProducto e ImagenProductoServlet.
 *  - Tipo de bien (combo: CatalogoFACADE.ListaTipoBien = sp_ListaTipo_Bien) y Stock mínimo se graban
 *    con sp_Insert_Productos / sp_Update_Productos (@TipoBien_ID, @StockMinimo).
 *  - Estado del inventario (Productos.xhtml): cuenta los productos activos sin stock, con stock bajo
 *    (StockFinal <= StockMinimo) y con stock, según el stock mínimo de cada producto.
 */
@Named("catalogoBean")
@SessionScoped
public class CatalogoBean implements Serializable {
    private static final long serialVersionUID = 1L;

    private static final String FILTRO_GENERAL = "GENERAL";
    private static final String FILTRO_NOMBRE = "NOMBRE";
    private static final String FILTRO_BARRA = "BARRA";
    private static final String FILTRO_CATEGORIA = "CATEGORIA";
    private static final String FILTRO_MARCA = "MARCA";

    private CatalogoDTO producto;
    private boolean edicion;
    private boolean stockEditable = true;

    private List<CatalogoDTO> lista = new ArrayList<>();
    private List<CategoriaDTO> listaCategorias = new ArrayList<>();
    private List<MarcasDTO> listaMarcas = new ArrayList<>();
    private List<CatalogoDTO> listaTiposBien = new ArrayList<>();

    // Estado del inventario (productos activos de la empresa, sin aplicar el filtro de búsqueda)
    private int resumenTotal;
    private int resumenConStock;
    private int resumenStockBajo;
    private int resumenSinStock;
    private double resumenUnidades;

    /** Condición marcada en la búsqueda: NOMBRE, BARRA, CATEGORIA o MARCA. */
    private String criterioBusqueda = FILTRO_NOMBRE;
    private String textoBusqueda;
    private int categoriaBusqueda;
    private int marcaBusqueda;
    /** Filtro aplicado al listado actual (GENERAL o uno de los criterios). */
    private String filtro = FILTRO_GENERAL;

    // Paginación (igual que ListaClientes): la lista se consulta una vez (Listar / Buscar / al entrar)
    // y se muestra por partes. Cambiar de página o de tamaño es un postback: no vuelve a consultar la BD.
    private static final int[] TAMANOS_PAGINA = {10, 25, 50, 100};
    private static final int PAGINAS_VISIBLES = 5;
    private int pagina = 1;
    private int tamPagina = 10;

    /** "editar" cuando se llega desde el botón Editar de Productos.xhtml (?modo=editar). */
    private String modo;

    @PostConstruct
    public void init() {
        cargarCombos();
        nuevo();
    }

    /**
     * Al abrir RegistrarProducto.xhtml: recarga categorías y marcas y, salvo que se venga a editar
     * un producto, prepara uno nuevo con su código (como al abrir frm_Productos).
     */
    public void prepararFormulario() {
        FacesContext ctx = FacesContext.getCurrentInstance();
        if (ctx.isPostback()) return;
        // Se lee de la petición: entrar desde el menú (sin ?modo=editar) siempre abre un producto nuevo.
        modo = ctx.getExternalContext().getRequestParameterMap().get("modo");
        cargarCombos();
        if (!"editar".equals(modo) || !edicion) nuevo();
    }

    /** Al abrir Productos.xhtml: consulta el listado con el último filtro usado. */
    public void prepararListado() {
        if (FacesContext.getCurrentInstance().isPostback()) return;
        limpiarCategoriaMarca();   // al volver a entrar, la grilla aparece normal (sin combos)
        cargarCombos();
        refrescarLista();
    }

    private void cargarCombos() {
        CatalogoFACADE f = new CatalogoFACADE();
        listaCategorias = f.ListaCategorias();
        listaMarcas = f.ListaMarcas();
        listaTiposBien = f.ListaTipoBien();
    }

    // ------------------------------------------------------------------ acciones

    public String nuevo() {
        producto = new CatalogoDTO();
        producto.setEstadoProducto("Activo");
        producto.setUnidadMedida("UND");
        producto.setTipoProd("V");
        producto.setStockMinimo(0);
        // Tipo de bien por defecto: el primero del combo
        producto.setTipoBien_ID(listaTiposBien.isEmpty() ? null : listaTiposBien.get(0).getTipoBien_ID());
        CatalogoDTO cod = new CatalogoFACADE().AutogeneraProducto();
        producto.setProducto_ID(cod == null ? null : cod.getProducto_ID());
        edicion = false;
        stockEditable = true;
        limpiarImagen();
        return null;
    }

    public String grabar() {
        if (!validar()) return null;
        if (producto.getProducto_ID() == null || producto.getProducto_ID().isBlank()) {
            error("No se pudo generar el código del producto. Revise la conexión y pulse Nuevo.");
            return null;
        }
        prepararParaGuardar();
        String subida = resolverImagen();
        if (subida == null) return null;
        String provisional = producto.getProducto_ID();
        // El DAO asigna el código definitivo al grabar (otro terminal pudo usar el provisional)
        if (new CatalogoFACADE().Insert_ProductosD(producto)) {
            imagenGrabada();
            info("Se grabó correctamente el producto " + producto.getProducto_ID() + "."
                    + (producto.getProducto_ID().equals(provisional) ? ""
                       : " (El código " + provisional + " lo usó otro usuario; se asignó el siguiente)."));
            nuevo();
        } else {
            AlmacenImagenesProducto.borrar(subida);   // el producto no se grabó: no queda el archivo suelto
            error("No se pudo grabar el producto. Revise el registro de Tomcat para ver el detalle.");
        }
        return null;
    }

    public String actualizar() {
        if (!edicion) {
            error("Para actualizar, elija el producto con el botón Editar en Ver Productos.");
            return null;
        }
        if (!validar()) return null;
        prepararParaGuardar();
        String subida = resolverImagen();
        if (subida == null) return null;
        if (new CatalogoFACADE().Update_Productos(producto, stockEditable)) {
            imagenGrabada();
            info("Se hicieron los cambios correctamente en el producto " + producto.getProducto_ID() + ".");
            nuevo();
            // Vuelve al listado, donde se eligió el producto.
            return "/Productos.xhtml?faces-redirect=true";
        } else {
            AlmacenImagenesProducto.borrar(subida);
            error("No se pudo actualizar el producto. Revise el registro de Tomcat para ver el detalle.");
        }
        return null;
    }

    /**
     * Botón Editar de Productos.xhtml: pasa la fila al formulario (doble clic / Enter en la grilla
     * de frm_Productos) y abre RegistrarProducto.xhtml en modo edición.
     */
    public String editar(CatalogoDTO fila) {
        CatalogoDTO p = new CatalogoDTO();
        p.setProducto_ID(fila.getProducto_ID());
        p.setDescripcion(fila.getDescripcion());
        p.setNombreProducto(fila.getNombreProducto());
        p.setEstadoProducto(fila.getEstadoProducto());
        p.setCategoria_ID(idCategoria(fila.getCategoria()));
        p.setMarcaProducto_ID(idMarca(fila.getMarca()));
        p.setUnidadMedida(fila.getUnidadMedida());
        p.setStockFinal(fila.getStockFinal());
        p.setPrecioCosto(fila.getPrecioCosto());
        p.setPrecioVenta(fila.getPrecioVenta());
        p.setPrecioLimite(fila.getPrecioLimite());
        p.setMargenUtil(fila.getMargenUtil());
        p.setPeso(fila.getPeso());
        p.setImagen(fila.getImagen());
        p.setCodigoBarra(fila.getCodigoBarra());
        p.setTipoProd(fila.getTipoProd() == null || fila.getTipoProd().isBlank() ? "V" : fila.getTipoProd());
        p.setStockMinimo(Math.max(0, fila.getStockMinimo()));
        p.setTipoBien_ID(fila.getTipoBien_ID());
        p.setUsuarioMod(fila.getUsuarioMod());
        producto = p;
        edicion = true;
        limpiarImagen();
        urlImagen = AlmacenImagenesProducto.esUrlExterna(p.getImagen()) ? p.getImagen().trim() : "";
        // Con ventas registradas el stock ya no se modifica desde aquí (se mueve con compras/ventas).
        stockEditable = !new CatalogoFACADE().TieneVentas(p.getProducto_ID());
        return "/RegistrarProducto.xhtml?faces-redirect=true&modo=editar";
    }

    /** "Eliminar" de frm_Productos: cambia el estado a Inactivo. */
    public String eliminar(CatalogoDTO fila) {
        if (new CatalogoFACADE().Update_Estado_Producto(fila.getProducto_ID(), "Inactivo", codEmp())) {
            info("Se eliminó el producto " + fila.getProducto_ID() + " (quedó Inactivo).");
            if (edicion && fila.getProducto_ID().equals(producto.getProducto_ID())) nuevo();
            refrescarLista();
        } else {
            error("No se pudo eliminar el producto " + fila.getProducto_ID() + ".");
        }
        return null;
    }

    public String listar() {
        filtro = FILTRO_GENERAL;
        pagina = 1;
        refrescarLista();
        return null;
    }

    /** Cambia de página sin consultar la base de datos. */
    public String irAPagina(int numero) {
        pagina = numero;
        return null;
    }

    /** Buscar (F5) según la condición marcada: nombre, código de barra, categoría o marca. */
    public String buscar() {
        String criterio = criterioBusqueda == null ? FILTRO_NOMBRE : criterioBusqueda;
        switch (criterio) {
            case FILTRO_CATEGORIA:
                if (categoriaBusqueda <= 0) {
                    error("Seleccione la categoría a buscar.");
                    return null;
                }
                break;
            case FILTRO_MARCA:
                if (marcaBusqueda <= 0) {
                    error("Seleccione la marca a buscar.");
                    return null;
                }
                break;
            case FILTRO_BARRA:
            case FILTRO_NOMBRE:
                if (vacio(textoBusqueda)) {
                    error(FILTRO_BARRA.equals(criterio) ? "Ingrese el código de barra a buscar."
                                                        : "Ingrese el nombre del producto a buscar.");
                    return null;
                }
                break;
            default:
                criterio = FILTRO_NOMBRE;
        }
        filtro = criterio;
        pagina = 1;
        refrescarLista();
        if (lista.isEmpty()) info("No se encontraron productos con esa condición.");
        return null;
    }

    public String salir() {
        return Navegacion.salir("/Productos.xhtml?faces-redirect=true");
    }

    // ------------------------------------------------------------------ imagen del producto

    /** Archivo elegido en "Subir imagen" (solo vive durante la petición de Grabar / Actualizar). */
    private transient Part archivoImagen;
    /** URL externa pegada en el formulario. */
    private String urlImagen = "";
    /** "Quitar imagen": el producto queda sin imagen. */
    private boolean quitarImagen;

    private void limpiarImagen() {
        archivoImagen = null;
        urlImagen = "";
        quitarImagen = false;
    }

    /**
     * Deja en producto.imagen el valor que se va a grabar, en este orden:
     *  1. archivo subido (se guarda en el servidor; se graba su nombre),
     *  2. URL externa (se valida y se graba tal cual),
     *  3. "Quitar imagen" (vacío),
     *  4. si no se tocó nada, se conserva la imagen que ya tenía.
     * Devuelve el nombre del archivo recién subido ("" si no se subió) o null si hubo un error de validación.
     */
    private String resolverImagen() {
        Part archivo = archivoImagen;
        archivoImagen = null;
        try {
            if (archivo != null && archivo.getSize() > 0) {
                String nombre = AlmacenImagenesProducto.guardar(archivo, producto.getProducto_ID());
                producto.setImagen(nombre);
                urlImagen = "";
                return nombre;
            }
            if (!vacio(urlImagen)) {
                producto.setImagen(AlmacenImagenesProducto.validarUrl(urlImagen));
            } else if (quitarImagen) {
                producto.setImagen("");
            }
            return "";
        } catch (AlmacenImagenesProducto.ImagenInvalidaException ex) {
            error(ex.getMessage());
        } catch (IOException ex) {
            error("No se pudo guardar la imagen en el servidor: " + ex.getMessage());
        }
        return null;
    }

    /** Producto grabado: se borran las imágenes subidas que ya no usa (solo queda la actual, si es un archivo). */
    private void imagenGrabada() {
        String imagen = producto.getImagen() == null ? "" : producto.getImagen().trim();
        AlmacenImagenesProducto.borrarAnteriores(producto.getProducto_ID(),
                AlmacenImagenesProducto.esNombreArchivo(imagen) ? imagen : "");
    }

    /** Dirección para la vista previa de la imagen guardada ("" si no tiene). */
    public String getUrlImagenActual() {
        return AlmacenImagenesProducto.url(
                FacesContext.getCurrentInstance().getExternalContext().getRequestContextPath(), producto.getImagen());
    }

    public Part getArchivoImagen() { return archivoImagen; }
    public void setArchivoImagen(Part archivoImagen) { this.archivoImagen = archivoImagen; }
    public String getUrlImagen() { return urlImagen; }
    public void setUrlImagen(String urlImagen) { this.urlImagen = urlImagen == null ? "" : urlImagen.trim(); }
    public boolean isQuitarImagen() { return quitarImagen; }
    public void setQuitarImagen(boolean quitarImagen) { this.quitarImagen = quitarImagen; }

    // ------------------------------------------------------------------ Actualizar Categorías y Marcas

    /*
     * Edición rápida en la grilla de Productos.xhtml:
     *  1. "Actualizar Categorías y Marcas" cambia las celdas Categoría y Marca por combos.
     *  2. Se eligen los valores (en cualquier página: los cambios se guardan por código de producto).
     *  3. "Guardar Cambios" graba solo las filas cambiadas con CatalogoFACADE.UpdateProductosCategoriaMarcaF
     *     (sp_UpdateProductosCategoriaMarca) y vuelve a consultar la lista.
     */
    private boolean modoCategoriaMarca;
    /** Valor elegido en el combo, por Producto_ID. */
    private final Map<String, Integer> nuevaCategoria = new HashMap<>();
    private final Map<String, Integer> nuevaMarca = new HashMap<>();
    /** Valor que tenía el producto al activar la edición, por Producto_ID. */
    private final Map<String, Integer> originalCategoria = new HashMap<>();
    private final Map<String, Integer> originalMarca = new HashMap<>();

    public String activarCategoriaMarca() {
        if (lista == null || lista.isEmpty()) {
            error("No hay productos en la lista para actualizar su categoría y marca.");
            return null;
        }
        limpiarCategoriaMarca();
        for (CatalogoDTO p : lista) {
            // El listado trae el nombre de la categoría y la marca: se pasa a su ID para el combo.
            int cat = idCategoria(p.getCategoria());
            int mar = idMarca(p.getMarca());
            originalCategoria.put(p.getProducto_ID(), cat);
            originalMarca.put(p.getProducto_ID(), mar);
            nuevaCategoria.put(p.getProducto_ID(), cat);
            nuevaMarca.put(p.getProducto_ID(), mar);
        }
        modoCategoriaMarca = true;
        return null;
    }

    public String cancelarCategoriaMarca() {
        limpiarCategoriaMarca();
        info("Se cancelaron los cambios de categoría y marca.");
        return null;
    }

    public String guardarCategoriaMarca() {
        if (!modoCategoriaMarca) return null;
        String emp = codEmp();
        List<CatalogoDTO> cambios = new ArrayList<>();
        for (CatalogoDTO p : lista) {
            String id = p.getProducto_ID();
            if (!cambio(id)) continue;
            int cat = valor(nuevaCategoria.get(id));
            int mar = valor(nuevaMarca.get(id));
            if (cat <= 0 || mar <= 0) {
                error("El producto " + id + " (" + p.getNombreProducto() + ") debe tener categoría y marca. No se grabó ningún cambio.");
                return null;
            }
            CatalogoDTO c = new CatalogoDTO();
            c.setCodEmp(emp);
            c.setProducto_ID(id);
            c.setCategoria_ID(cat);
            c.setMarcaProducto_ID(mar);
            cambios.add(c);
        }
        if (cambios.isEmpty()) {
            info("No hay cambios de categoría o marca para guardar.");
            return null;
        }

        CatalogoFACADE f = new CatalogoFACADE();
        int grabados = 0;
        List<String> fallidos = new ArrayList<>();
        for (CatalogoDTO c : cambios) {
            if (f.UpdateProductosCategoriaMarcaF(c)) grabados++;
            else fallidos.add(c.getProducto_ID());
        }

        limpiarCategoriaMarca();
        refrescarLista();
        if (grabados > 0) {
            info("Se actualizó la categoría y marca de " + grabados + (grabados == 1 ? " producto." : " productos."));
        }
        if (!fallidos.isEmpty()) {
            error("No se pudo actualizar: " + String.join(", ", fallidos) + ". Vuelva a intentarlo.");
        }
        return null;
    }

    /** true si en la fila se eligió una categoría o marca distinta a la que tenía. */
    private boolean cambio(String id) {
        if (!originalCategoria.containsKey(id)) return false;
        return valor(nuevaCategoria.get(id)) != valor(originalCategoria.get(id))
            || valor(nuevaMarca.get(id)) != valor(originalMarca.get(id));
    }

    private static int valor(Integer v) {
        return v == null ? 0 : v;
    }

    private void limpiarCategoriaMarca() {
        modoCategoriaMarca = false;
        nuevaCategoria.clear();
        nuevaMarca.clear();
        originalCategoria.clear();
        originalMarca.clear();
    }

    public boolean isModoCategoriaMarca() { return modoCategoriaMarca; }
    public Map<String, Integer> getNuevaCategoria() { return nuevaCategoria; }
    public Map<String, Integer> getNuevaMarca() { return nuevaMarca; }
    public Map<String, Integer> getOriginalCategoria() { return originalCategoria; }
    public Map<String, Integer> getOriginalMarca() { return originalMarca; }

    /** Filas cambiadas en toda la lista (todas las páginas). */
    public int getCambiosCategoriaMarca() {
        int n = 0;
        for (String id : originalCategoria.keySet()) if (cambio(id)) n++;
        return n;
    }

    // ------------------------------------------------------------------ apoyo

    /** Repite el último listado (general, por nombre o por marca), como frm_Productos tras grabar. */
    private void refrescarLista() {
        CatalogoFACADE f = new CatalogoFACADE();
        String emp = codEmp();
        if (FILTRO_NOMBRE.equals(filtro)) {
            lista = f.BuscaProductosXNombre(emp, textoBusqueda.trim());
        } else if (FILTRO_MARCA.equals(filtro)) {
            lista = f.BuscaProductosXMarca(emp, marcaBusqueda);
        } else if (FILTRO_BARRA.equals(filtro)) {
            // No hay procedimiento de búsqueda por código de barra: se filtra el listado de activos.
            String buscado = textoBusqueda.trim().toUpperCase();
            lista = new ArrayList<>();
            for (CatalogoDTO p : f.ListaProductosActivos(emp)) {
                if (p.getCodigoBarra() != null && p.getCodigoBarra().trim().toUpperCase().contains(buscado)) {
                    lista.add(p);
                }
            }
        } else if (FILTRO_CATEGORIA.equals(filtro)) {
            // El listado devuelve el nombre de la categoría: se compara con la categoría elegida.
            String nombre = nombreCategoria(categoriaBusqueda);
            lista = new ArrayList<>();
            for (CatalogoDTO p : f.ListaProductosActivos(emp)) {
                if (p.getCategoria() != null && p.getCategoria().trim().equalsIgnoreCase(nombre)) {
                    lista.add(p);
                }
            }
        } else {
            lista = f.ListaProductosActivos(emp);
        }
        // El listado general ya trae todos los activos; con un filtro se consultan aparte
        calcularResumen(FILTRO_GENERAL.equals(filtro) ? lista : f.ListaProductosActivos(emp));
    }

    /** Estado del inventario: sin stock (<= 0), stock bajo (<= stock mínimo) y con stock. */
    private void calcularResumen(List<CatalogoDTO> activos) {
        resumenTotal = activos.size();
        resumenConStock = resumenStockBajo = resumenSinStock = 0;
        resumenUnidades = 0;
        for (CatalogoDTO p : activos) {
            switch (p.getNivelStock()) {
                case "agotado": resumenSinStock++; break;
                case "bajo": resumenStockBajo++; break;
                default: resumenConStock++;
            }
            if (p.getStockFinal() > 0) resumenUnidades += p.getStockFinal();
        }
        calcularCategorias(activos);
    }

    // ------------------------------------------------------------------ Productos por categoría

    /** Colores de las categorías (de mayor a menor cantidad); el último es para "Otras categorías". */
    private static final String[] COLORES_CATEGORIA =
            {"#102653", "#2864F0", "#18BD70", "#F0AD38", "#7950C9", "#0EA5B7", "#E35454", "#94A3B8"};
    /** Categorías que se muestran por separado; el resto se suma en "Otras categorías". */
    private static final int MAX_CATEGORIAS = 7;

    private List<CategoriaResumen> resumenCategorias = new ArrayList<>();
    private int totalCategorias;

    /** Una fila del cuadro Productos por categoría. */
    public static class CategoriaResumen implements Serializable {
        private static final long serialVersionUID = 1L;
        private final String nombre;
        private final int cantidad;
        private final double porcentaje;
        private final String color;

        CategoriaResumen(String nombre, int cantidad, int total, String color) {
            this.nombre = nombre;
            this.cantidad = cantidad;
            this.porcentaje = total == 0 ? 0 : Math.round(cantidad * 1000.0 / total) / 10.0;   // 1 decimal
            this.color = color;
        }

        public String getNombre() { return nombre; }
        public int getCantidad() { return cantidad; }
        /** Porcentaje real (0-100, un decimal): ancho de las barras. */
        public double getPorcentaje() { return porcentaje; }
        public String getPorcentajeTexto() { return String.format(java.util.Locale.US, "%.1f%%", porcentaje); }
        public String getColor() { return color; }
    }

    /**
     * Cuenta los productos activos por la categoría que tienen (la que devuelve el listado de productos),
     * de mayor a menor. Solo aparecen las categorías que tienen productos.
     */
    private void calcularCategorias(List<CatalogoDTO> activos) {
        Map<String, Integer> cuenta = new HashMap<>();
        for (CatalogoDTO p : activos) {
            String cat = p.getCategoria() == null || p.getCategoria().isBlank() ? "Sin categoría" : p.getCategoria().trim();
            cuenta.merge(cat, 1, Integer::sum);
        }
        List<Map.Entry<String, Integer>> orden = new ArrayList<>(cuenta.entrySet());
        orden.sort((a, b) -> b.getValue() != a.getValue().intValue()
                ? Integer.compare(b.getValue(), a.getValue()) : a.getKey().compareToIgnoreCase(b.getKey()));

        int total = activos.size();
        totalCategorias = orden.size();
        resumenCategorias = new ArrayList<>();
        int otras = 0;
        for (int i = 0; i < orden.size(); i++) {
            if (i < MAX_CATEGORIAS || orden.size() == MAX_CATEGORIAS + 1) {
                resumenCategorias.add(new CategoriaResumen(orden.get(i).getKey(), orden.get(i).getValue(), total,
                        COLORES_CATEGORIA[Math.min(i, COLORES_CATEGORIA.length - 1)]));
            } else {
                otras += orden.get(i).getValue();
            }
        }
        if (otras > 0) {
            resumenCategorias.add(new CategoriaResumen("Otras categorías (" + (orden.size() - MAX_CATEGORIAS) + ")",
                    otras, total, COLORES_CATEGORIA[COLORES_CATEGORIA.length - 1]));
        }
    }

    public List<CategoriaResumen> getResumenCategorias() { return resumenCategorias; }
    public int getTotalCategorias() { return totalCategorias; }

    /** Ancho (%) de las barras del Estado del inventario. */
    private int porcentaje(int cantidad) {
        return resumenTotal == 0 ? 0 : (int) Math.round(cantidad * 100.0 / resumenTotal);
    }

    private String nombreCategoria(int id) {
        for (CategoriaDTO c : listaCategorias) {
            if (c.getCategoria_ID() == id) return c.getNombre() == null ? "" : c.getNombre().trim();
        }
        return "";
    }

    private String nombreMarca(int id) {
        for (MarcasDTO m : listaMarcas) {
            if (m.getMarca_ID() == id) return m.getNombre() == null ? "" : m.getNombre().trim();
        }
        return "";
    }

    private boolean validar() {
        // En frm_Productos, al dar Enter en Descripción se copia al Nombre del producto.
        // NombreProducto es VARCHAR(50): al copiar la descripción (hasta 100) se corta a 50.
        if (vacio(producto.getNombreProducto()) && !vacio(producto.getDescripcion())) {
            String d = producto.getDescripcion().trim();
            producto.setNombreProducto(d.length() > 50 ? d.substring(0, 50).trim() : d);
        }
        if (vacio(producto.getDescripcion()) && !vacio(producto.getNombreProducto())) {
            producto.setDescripcion(producto.getNombreProducto().trim());
        }
        if (vacio(producto.getNombreProducto())) {
            error("Ingrese los datos completos: la descripción o el nombre del producto.");
            return false;
        }
        // Longitudes de sp_Insert_Productos / sp_Update_Productos: si se pasan, el SP falla (RETURN -1)
        if (largo(producto.getNombreProducto()) > 50) {
            error("El nombre del producto no puede tener más de 50 caracteres.");
            return false;
        }
        if (largo(producto.getDescripcion()) > 100) {
            error("La descripción no puede tener más de 100 caracteres.");
            return false;
        }
        if (largo(producto.getCodigoBarra()) > 50) {
            error("El código de barra no puede tener más de 50 caracteres.");
            return false;
        }
        if (producto.getCategoria_ID() <= 0) {
            error("Seleccione la categoría del producto.");
            return false;
        }
        if (producto.getMarcaProducto_ID() <= 0) {
            error("Seleccione la marca del producto.");
            return false;
        }
        if (vacio(producto.getTipoBien_ID())) {
            error("Seleccione el tipo de bien del producto.");
            return false;
        }
        if (producto.getPrecioCosto() < 0 || producto.getPrecioVenta() < 0 || producto.getPrecioLimite() < 0
                || producto.getStockFinal() < 0 || producto.getStockMinimo() < 0 || producto.getPeso() < 0) {
            error("Los precios, el stock, el stock mínimo y el peso no pueden ser negativos.");
            return false;
        }
        return true;
    }

    /** Margen % = (PrecioVenta / PrecioCosto - 1) * 100, como CalculoUtilidad() de frm_Productos. */
    private void prepararParaGuardar() {
        double costo = producto.getPrecioCosto();
        double venta = producto.getPrecioVenta();
        double margen = costo > 0 ? Math.round((venta / costo - 1) * 100 * 100.0) / 100.0 : 0;
        producto.setMargenUtil(margen);
        producto.setNombreProducto(producto.getNombreProducto().trim());
        producto.setDescripcion(producto.getDescripcion().trim());
        producto.setCodEmp(codEmp());
        Object u = FacesContext.getCurrentInstance().getExternalContext().getSessionMap().get("usuarioAutenticado");
        if (u instanceof UsuarioDTO dto) producto.setUsuarioMod(dto.getPersonal_ID());   // quién graba o modifica
        if (!"S".equals(producto.getTipoProd())) producto.setTipoProd("V");
    }

    private int idCategoria(String nombre) {
        for (CategoriaDTO c : listaCategorias) {
            if (c.getNombre() != null && c.getNombre().trim().equalsIgnoreCase(nombre == null ? "" : nombre.trim())) {
                return c.getCategoria_ID();
            }
        }
        return 0;
    }

    private int idMarca(String nombre) {
        for (MarcasDTO m : listaMarcas) {
            if (m.getNombre() != null && m.getNombre().trim().equalsIgnoreCase(nombre == null ? "" : nombre.trim())) {
                return m.getMarca_ID();
            }
        }
        return 0;
    }

    /** Empresa del usuario que inició sesión; "01" como en frm_Productos si no tiene. */
    private String codEmp() {
        Object u = FacesContext.getCurrentInstance().getExternalContext().getSessionMap().get("usuarioAutenticado");
        if (u instanceof UsuarioDTO dto && dto.getCodEmp() != null && !dto.getCodEmp().isBlank()) {
            return dto.getCodEmp().trim();
        }
        return "01";
    }

    private static int largo(String s) {
        return s == null ? 0 : s.trim().length();
    }

    private static boolean vacio(String s) {
        return s == null || s.isBlank();
    }

    /** Los mensajes se conservan aunque la acción redirija a otra página. */
    private static void info(String texto) {
        FacesContext ctx = FacesContext.getCurrentInstance();
        ctx.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_INFO, texto, null));
        ctx.getExternalContext().getFlash().setKeepMessages(true);
    }

    private static void error(String texto) {
        FacesContext ctx = FacesContext.getCurrentInstance();
        ctx.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, texto, null));
        ctx.getExternalContext().getFlash().setKeepMessages(true);
    }

    // ------------------------------------------------------------------ getters / setters

    public CatalogoDTO getProducto() { return producto; }
    public String getModo() { return modo; }
    public void setModo(String modo) { this.modo = modo; }
    public boolean isEdicion() { return edicion; }
    public boolean isStockEditable() { return stockEditable; }
    public List<CatalogoDTO> getLista() { return lista; }
    public int getTotalItems() { return lista == null ? 0 : lista.size(); }

    /** Filas de la página actual. */
    public List<CatalogoDTO> getListaPagina() {
        if (lista == null || lista.isEmpty()) return lista;
        int desde = (getPagina() - 1) * tamPagina;
        return lista.subList(desde, Math.min(desde + tamPagina, lista.size()));
    }

    /** Como en ListaClientes, la barra de paginación se muestra siempre que haya registros. */
    public boolean isConPaginacion() { return getTotalItems() > 0; }

    public int getTotalPaginas() { return Math.max(1, (getTotalItems() + tamPagina - 1) / tamPagina); }

    public int getTamPagina() { return tamPagina; }

    /** Solo 10, 25, 50 o 100; al cambiar el tamaño se vuelve a la primera página. */
    public void setTamPagina(int tam) {
        for (int permitido : TAMANOS_PAGINA) {
            if (permitido == tam) {
                if (tam != tamPagina) pagina = 1;
                tamPagina = tam;
                return;
            }
        }
    }

    public List<Integer> getTamanosPagina() {
        List<Integer> tamanos = new ArrayList<>();
        for (int t : TAMANOS_PAGINA) tamanos.add(t);
        return tamanos;
    }

    public int getPagina() {
        if (pagina > getTotalPaginas()) pagina = getTotalPaginas();
        if (pagina < 1) pagina = 1;
        return pagina;
    }
 
    public int getDesde() { return getTotalItems() == 0 ? 0 : (getPagina() - 1) * tamPagina + 1; }
    public int getHasta() { return Math.min(getPagina() * tamPagina, getTotalItems()); }

    /** Hasta 5 números de página alrededor de la actual. */
    public List<Integer> getPaginasVisibles() {
        int total = getTotalPaginas();
        int inicio = Math.max(1, getPagina() - PAGINAS_VISIBLES / 2);
        int fin = Math.min(total, inicio + PAGINAS_VISIBLES - 1);
        inicio = Math.max(1, fin - PAGINAS_VISIBLES + 1);
        List<Integer> paginas = new ArrayList<>();
        for (int i = inicio; i <= fin; i++) paginas.add(i);
        return paginas;
    }
    public List<CategoriaDTO> getListaCategorias() { return listaCategorias; }
    public List<MarcasDTO> getListaMarcas() { return listaMarcas; }
    public List<CatalogoDTO> getListaTiposBien() { return listaTiposBien; }

    public int getResumenTotal() { return resumenTotal; }
    public int getResumenConStock() { return resumenConStock; }
    public int getResumenStockBajo() { return resumenStockBajo; }
    public int getResumenSinStock() { return resumenSinStock; }
    public double getResumenUnidades() { return resumenUnidades; }
    public int getPorcConStock() { return porcentaje(resumenConStock); }
    public int getPorcStockBajo() { return porcentaje(resumenStockBajo); }
    public int getPorcSinStock() { return porcentaje(resumenSinStock); }
    public String getTextoBusqueda() { return textoBusqueda; }
    public void setTextoBusqueda(String textoBusqueda) { this.textoBusqueda = textoBusqueda; }
    public int getMarcaBusqueda() { return marcaBusqueda; }
    public void setMarcaBusqueda(int marcaBusqueda) { this.marcaBusqueda = marcaBusqueda; }
    public int getCategoriaBusqueda() { return categoriaBusqueda; }
    public void setCategoriaBusqueda(int categoriaBusqueda) { this.categoriaBusqueda = categoriaBusqueda; }
    public String getCriterioBusqueda() { return criterioBusqueda; }
    public void setCriterioBusqueda(String criterioBusqueda) { this.criterioBusqueda = criterioBusqueda; }

    public String getDescripcionFiltro() {
        if (FILTRO_NOMBRE.equals(filtro)) return "Búsqueda por nombre: " + textoBusqueda;
        if (FILTRO_BARRA.equals(filtro)) return "Búsqueda por código de barra: " + textoBusqueda;
        if (FILTRO_CATEGORIA.equals(filtro)) return "Búsqueda por categoría: " + nombreCategoria(categoriaBusqueda);
        if (FILTRO_MARCA.equals(filtro)) return "Búsqueda por marca: " + nombreMarca(marcaBusqueda);
        return "Productos activos";
    }
}
