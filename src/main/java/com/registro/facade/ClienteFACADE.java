package com.registro.facade;

import com.registro.dto.AsistenciaDTO;
import com.registro.dto.ClienteDTO;
import com.registro.dto.MembresiaDTO;
import com.registro.dto.PortalClienteDTO;
import com.registro.dao.ClienteDAO;
import java.sql.Date;
import java.util.List;

public class ClienteFACADE {
    
    private final ClienteDAO dao = new ClienteDAO();
    
    public List<ClienteDTO> ObtenerListadoCliente() {
        return dao.ListaClientes();
    }
    
    /** Cantidad de socios activos (COUNT, sin descargar la lista). */
    public int ContarClientesActivos() {
        return dao.ContarClientesActivos();
    }

    public ClienteDTO buscarCliente(String id) {
        return dao.buscarPorId(id);
    }

    public ClienteDTO autogenera_CodCliente() {
        return dao.autogenera_CodCliente();
    }

    public boolean registrarCliente(ClienteDTO Cliente) {
        return dao.registrarCliente(Cliente);
    }

    public boolean actualizarCliente(ClienteDTO Cliente) {
        return dao.actualizarCliente(Cliente);
    }
    
    public boolean EliminarCliente(ClienteDTO Cliente) {
        return dao.EliminaCliente(Cliente);
    }
    
    public ClienteDTO ListaClienteXCod(String Cliente_ID)
    {
        return dao.ListaClienteXCod(Cliente_ID);
    }
    public ClienteDTO ListaClienteXRucDni(String RucDNI)
    {
        return dao.ListaClienteXRucDni(RucDNI);
    }
    public List<ClienteDTO> ListaClientesXNombre(String RazonSocial)
    {
        return dao.ListaClientesXNombre(RazonSocial);
    }
    
    public List<ClienteDTO> MuestraFechaCumpleañosActualSocioF(Date FechaActual)
    {
        return dao.MuestraFechaCumpleañosActualSocio(FechaActual);
    }
    public List<ClienteDTO> MuestraFechasProximasCumpleañosSocioF(Date FechaIni,Date FechaFin)
    {
        return dao.MuestraFechasProximasCumpleañosSocio(FechaIni,FechaFin);
    }

    /** Socios activos con huella registrada: [Cliente_ID, plantilla]. */
    public List<Object[]> ListaHuellasActivas() {
        return dao.ListaHuellasActivas();
    }

    public String VersionHuellasActivas() {
        return dao.VersionHuellasActivas();
    }
    
    public ClienteDTO lista_ClienteXCorreoCodigoF(String Correo,String cliente_id)
    {
        return dao.lista_ClienteXCorreoCodigo(Correo,cliente_id);
    }

    public List<PortalClienteDTO.Deuda> ListaDeudasXClienteF(String CodEmp, String Cliente_ID) {
        return dao.ListaDeudasXCliente(CodEmp, Cliente_ID);
    }

    /* =====================================================================================
     *  Portal del Cliente (CLIENTE.xhtml)
     * ===================================================================================== */

    /**
     * Arma todo lo que ve el socio en el portal a partir de su código (Cliente_ID):
     *  1. Suscripciones ACTIVAS (sp_ListaNroSuscripciones_MembresiaXAlumno). Se toma la primera que no esté
     *     Pendiente (misma regla que Registrar Asistencia); si todas están Pendientes, la primera.
     *  2. Plan, frecuencia, inicio y fin (sp_Listasuscripciones_MembresiaXAlumnoXRegistro).
     *  3. Valor de la membresía ACTIVA y su estado (sp_Listasuscripciones_MembresiaXRegistro: Total).
     *  4. Cronograma de clases (sp_ListaDetSuscripcionPeriodoClases) y clases asistidas
     *     (sp_ListaDetRegistroAsistenciasXRegistro); clases permitidas (sp_ListaCantMaximaRegistroAsistenciasXAlumno).
     *  5. Deudas: CtasXCobrar del socio con saldo.
     * Cada bloque es independiente: si uno falla, el resto se muestra igual.
     */
    public PortalClienteDTO CargarPortalClienteF(String CodEmp, ClienteDTO cli) {
        PortalClienteDTO p = new PortalClienteDTO();
        String clienteId = limpio(cli.getCliente_ID());
        p.setClienteId(clienteId);
        p.setNombre(limpio(cli.getRazonSocial()));
        p.setDni(limpio(cli.getRucDNI()));
        p.setTelefono(limpio(cli.getTelefono()));
        p.setCorreo(limpio(cli.getCorreo()));
        p.setDireccion(limpio(cli.getDireccion()));

        AsistenciaFACADE asistencia = new AsistenciaFACADE();
        MembresiaFACADE membresia = new MembresiaFACADE();

        // 1. Suscripción actual
        String nro = "";
        try {
            List<AsistenciaDTO> nros = asistencia.ListaNroSuscripciones_MembresiaXAlumnoF(CodEmp, clienteId);
            if (nros != null && !nros.isEmpty()) {
                AsistenciaDTO elegida = nros.stream()
                        .filter(n -> !"PENDIENTE".equalsIgnoreCase(limpio(n.getEstado())))
                        .findFirst().orElse(nros.get(0));
                nro = limpio(elegida.getNroSuscripcion_id());
                p.setEstado(limpio(elegida.getEstado()));
                p.setCondicion(limpio(elegida.getCondicion()));
            }
        } catch (RuntimeException ex) {
            nro = "";
        }
        if (nro.isEmpty()) {
            cargarDeudas(p, CodEmp, clienteId);
            return p;
        }
        p.setTieneMembresia(true);
        p.setNroSuscripcion(nro);

        // 2. Plan, frecuencia y vigencia
        try {
            AsistenciaDTO sus = asistencia.Listasuscripciones_MembresiaXAlumnoXRegistroF(CodEmp, clienteId, nro);
            if (sus != null) {
                p.setPlan(limpio(sus.getMembresia()));
                p.setFrecuencia(limpio(sus.getFrecuencia()));
                p.setFechaInicio(sus.getFechaInicio());
                p.setFechaFin(sus.getFechaFin() == null ? null : sus.getFechaFin().toLocalDate());
            }
        } catch (RuntimeException ex) {
            // se muestra lo demás
        }

        // 3. Valor de la membresía ACTIVA
        try {
            MembresiaDTO reg = membresia.Listasuscripciones_MembresiaXRegistroF(CodEmp, nro);
            if (reg != null) {
                p.setValorMembresia(reg.getTotalSusc());
                if (!limpio(reg.getEstadoSusc()).isEmpty()) p.setEstado(limpio(reg.getEstadoSusc()));
                if (p.getPlan().isEmpty() && !limpio(reg.getCodigoM()).isEmpty()) {
                    MembresiaDTO plan = membresia.ListaMembresiaXCodF(limpio(reg.getCodigoM()));
                    if (plan != null) p.setPlan(limpio(plan.getNombreMembresia()));
                }
                if (p.getFechaInicio() == null && reg.getFechaInicio() != null) {
                    p.setFechaInicio(new java.sql.Date(reg.getFechaInicio().getTime()).toLocalDate());
                }
                if (p.getFechaFin() == null && reg.getFechaFin() != null) {
                    p.setFechaFin(new java.sql.Date(reg.getFechaFin().getTime()).toLocalDate());
                }
            }
        } catch (RuntimeException ex) {
            // se muestra lo demás
        }

        // 4. Cronograma, clases asistidas y permitidas
        try {
            for (MembresiaDTO c : membresia.ListaCronogramaSuscripcionF(nro, clienteId)) {
                p.getCronograma().add(new PortalClienteDTO.Clase(c.getIDSecuencia(), c.getRutina(),
                        "SI".equalsIgnoreCase(limpio(c.getAsistio()))));
            }
        } catch (RuntimeException ex) {
            // sin cronograma
        }
        try {
            for (AsistenciaDTO a : asistencia.ListaDetRegistroAsistenciasXRegistroF(nro, clienteId)) {
                if (a.getFechaIngreso() == null && a.getHoraIngreso() == null) continue;
                p.getAsistencias().add(new PortalClienteDTO.Asistencia(a.getIDSecuencia(), a.getFechaIngreso(), a.getHoraIngreso()));
            }
            p.getAsistencias().sort((x, y) -> {
                if (x.getFecha() == null) return 1;
                if (y.getFecha() == null) return -1;
                return y.getFecha().compareTo(x.getFecha());     // la más reciente primero
            });
        } catch (RuntimeException ex) {
            // sin asistencias
        }
        int permitidas = 0, usadas = -1;
        try {
            AsistenciaDTO max = asistencia.ListaCantMaximaRegistroAsistenciasXAlumnoF(CodEmp, clienteId, nro);
            if (max != null) {
                try {
                    permitidas = (int) Double.parseDouble(limpio(max.getDia()));
                } catch (NumberFormatException ex) {
                    permitidas = 0;
                }
                usadas = max.getCANT();
            }
        } catch (RuntimeException ex) {
            // se calcula con el cronograma
        }
        long asistioCronograma = p.getCronograma().stream().filter(PortalClienteDTO.Clase::isAsistio).count();
        if (permitidas <= 0 && !p.getCronograma().isEmpty()) permitidas = p.getCronograma().size();
        int asistidas = Math.max(p.getAsistencias().size(), (int) asistioCronograma);
        if (usadas >= 0) asistidas = Math.max(asistidas, usadas);
        p.setClasesPermitidas(permitidas);
        p.setClasesAsistidas(asistidas);

        // 5. Deudas
        cargarDeudas(p, CodEmp, clienteId);
        return p;
    }

    private void cargarDeudas(PortalClienteDTO p, String CodEmp, String clienteId) {
        try {
            p.getDeudas().addAll(dao.ListaDeudasXCliente(CodEmp, clienteId));
        } catch (RuntimeException ex) {
            // sin deudas que mostrar
        }
    }

    private static String limpio(String s) {
        return s == null ? "" : s.trim();
    }
}
