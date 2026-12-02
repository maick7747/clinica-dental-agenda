package pe.edu.utp.dentrix.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import pe.edu.utp.dentrix.config.UnidadDeTrabajo;
import pe.edu.utp.dentrix.dao.CierreCajaDAO;
import pe.edu.utp.dentrix.dao.ComprobanteDAO;
import pe.edu.utp.dentrix.dao.FichaClinicaDAO;
import pe.edu.utp.dentrix.dao.PacienteDAO;
import pe.edu.utp.dentrix.dao.PagoDAO;
import pe.edu.utp.dentrix.dao.PresupuestoDAO;
import pe.edu.utp.dentrix.dao.TratamientoDAO;
import pe.edu.utp.dentrix.dto.Imputacion;
import pe.edu.utp.dentrix.dto.ItemFacturado;
import pe.edu.utp.dentrix.dto.LineaBoleta;
import pe.edu.utp.dentrix.excepcion.DentrixException;
import pe.edu.utp.dentrix.model.CierreCaja;
import pe.edu.utp.dentrix.model.ComprobanteItem;
import pe.edu.utp.dentrix.model.FichaClinica;
import pe.edu.utp.dentrix.model.Pago;
import pe.edu.utp.dentrix.model.Presupuesto;
import pe.edu.utp.dentrix.model.PresupuestoItem;
import pe.edu.utp.dentrix.model.Tratamiento;
import pe.edu.utp.dentrix.seguridad.Accion;
import pe.edu.utp.dentrix.seguridad.Autorizador;
import pe.edu.utp.dentrix.util.PiezaFdi;
import pe.edu.utp.dentrix.util.Validaciones;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Servicio de caja (P5): comprobantes, boletas, abonos, imputaciones y cierre por turno.
 * <p>
 * Solo cobra items de un presupuesto ACEPTADO y no facturado; el abono no supera el saldo
 * (RF-08); el cierre exige motivo si la diferencia pasa la tolerancia (P6). Depende de
 * los DAO de pago, cierre, paciente, tratamiento, ficha, presupuesto y comprobante, y del
 * tarifario.
 */
public class CajaService {

    private static final Logger LOG = LoggerFactory.getLogger(CajaService.class);

    private static final Set<String> MODALIDADES = Set.of("EFECTIVO", "YAPE", "PLIN", "TARJETA");
    private static final Set<String> ESTADOS_COBRABLES =
            Set.of("ACEPTADO", "EN_EJECUCION", "EJECUTADO", "CONTROLADO");

    private final PagoDAO pagoDAO;
    private final CierreCajaDAO cierreCajaDAO;
    private final PacienteDAO pacienteDAO;
    private final TratamientoDAO tratamientoDAO;
    private final FichaClinicaDAO fichaClinicaDAO;
    private final PresupuestoDAO presupuestoDAO;
    private final ComprobanteDAO comprobanteDAO;
    private final TarifarioService tarifario;
    private final UnidadDeTrabajo unidadDeTrabajo;
    private final Autorizador autorizador;

    public CajaService(PagoDAO pagoDAO, CierreCajaDAO cierreCajaDAO, PacienteDAO pacienteDAO,
                       TratamientoDAO tratamientoDAO, FichaClinicaDAO fichaClinicaDAO,
                       PresupuestoDAO presupuestoDAO, TarifarioService tarifario,
                       ComprobanteDAO comprobanteDAO, Autorizador autorizador) {
        this(pagoDAO, cierreCajaDAO, pacienteDAO, tratamientoDAO, fichaClinicaDAO, presupuestoDAO,
                tarifario, comprobanteDAO, new UnidadDeTrabajo(), autorizador);
    }

    public CajaService(PagoDAO pagoDAO, CierreCajaDAO cierreCajaDAO, PacienteDAO pacienteDAO,
                       TratamientoDAO tratamientoDAO, FichaClinicaDAO fichaClinicaDAO,
                       PresupuestoDAO presupuestoDAO, TarifarioService tarifario,
                       ComprobanteDAO comprobanteDAO, UnidadDeTrabajo unidadDeTrabajo,
                       Autorizador autorizador) {
        this.pagoDAO = pagoDAO;
        this.cierreCajaDAO = cierreCajaDAO;
        this.pacienteDAO = pacienteDAO;
        this.tratamientoDAO = tratamientoDAO;
        this.fichaClinicaDAO = fichaClinicaDAO;
        this.presupuestoDAO = presupuestoDAO;
        this.comprobanteDAO = comprobanteDAO;
        this.tarifario = tarifario;
        this.unidadDeTrabajo = unidadDeTrabajo;
        this.autorizador = autorizador;
    }

    /**
     * Crea un comprobante BORRADOR para un paciente.
     * <p>
     * Nace tipo BOLETA, sin numero, modalidad EFECTIVO y montos en cero; el detalle se
     * agrega item por item y recien se numera al confirmar.
     *
     * @param pacienteId paciente del comprobante
     * @param fichaId ficha clinica asociada; puede ser nula
     * @param usuarioCajaId usuario de caja que lo crea
     * @param cierreId cierre de caja abierto al que se imputa; puede ser nulo
     * @return el borrador releido de la base de datos
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falta el paciente o el
     *         usuario, si el paciente no existe o si no pudo crearse
     */
    public Pago crearBorrador(Integer pacienteId, Long fichaId, Integer usuarioCajaId, Long cierreId)
            throws DentrixException {
        autorizador.exigir(Accion.CAJA_COBRAR);
        try {
            return unidadDeTrabajo.ejecutar(cn ->
                    crearBorrador(cn, pacienteId, fichaId, usuarioCajaId, cierreId));
        } catch (DentrixException e) {
            throw traducir(e);
        }
    }

    private Pago crearBorrador(Connection cn, Integer pacienteId, Long fichaId, Integer usuarioCajaId,
                               Long cierreId) throws DentrixException {
        if (pacienteId == null) {
            throw new DentrixException("El paciente es obligatorio para crear el comprobante");
        }
        pacienteDAO.buscarPorId(cn, pacienteId)
                .orElseThrow(() -> new DentrixException("Paciente no encontrado"));
        if (usuarioCajaId == null) {
            throw new DentrixException("El usuario de caja es obligatorio para crear el comprobante");
        }
        Pago pago = new Pago();
        pago.setNumero(null);
        pago.setTipo("BOLETA");
        pago.setEstado("BORRADOR");
        pago.setFecha(LocalDateTime.now());
        pago.setPacienteId(pacienteId);
        pago.setFichaId(fichaId);
        pago.setUsuarioCajaId(usuarioCajaId);
        pago.setCierreId(cierreId);
        pago.setModalidad("EFECTIVO");
        pago.setSubtotal(BigDecimal.ZERO);
        pago.setIgv(BigDecimal.ZERO);
        pago.setMonto(BigDecimal.ZERO);
        pago.setSaldoDeudor(BigDecimal.ZERO);
        pago.setEstadoPago("PENDIENTE");
        pago.setId(comprobanteDAO.crearBorrador(cn, pago));
        return pagoDAO.buscarPorId(cn, pago.getId())
                .orElseThrow(() -> new DentrixException("No se pudo releer el borrador creado"));
    }

    /**
     * Agrega una linea al detalle de un comprobante BORRADOR.
     * <p>
     * La cantidad debe ser mayor a cero y el precio no negativo. Si la linea referencia un
     * item de presupuesto, este debe pertenecer a un presupuesto ACEPTADO y no estar
     * facturado; en ese caso se completan descripcion y precio neto desde el item. Si es
     * venta directa, la descripcion es obligatoria.
     *
     * @param borradorId comprobante en BORRADOR
     * @param presupuestoItemId item de presupuesto a cobrar; nulo para venta directa
     * @param descripcion concepto de la linea
     * @param cantidad cantidad vendida
     * @param precioUnitario precio unitario; nulo toma el valor del item
     * @return la linea guardada, releida de la base de datos
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si el comprobante no esta
     *         BORRADOR, si la cantidad o el precio son invalidos, si el item o su
     *         presupuesto no existen, si el presupuesto no esta ACEPTADO, si el item ya
     *         fue facturado o si falta la descripcion
     */
    public ComprobanteItem agregarItem(Long borradorId, Long presupuestoItemId, String descripcion,
                                       BigDecimal cantidad, BigDecimal precioUnitario)
            throws DentrixException {
        autorizador.exigir(Accion.CAJA_COBRAR);
        try {
            return unidadDeTrabajo.ejecutar(cn ->
                    agregarItem(cn, borradorId, presupuestoItemId, descripcion, cantidad, precioUnitario));
        } catch (DentrixException e) {
            throw traducir(e);
        }
    }

    private ComprobanteItem agregarItem(Connection cn, Long borradorId, Long presupuestoItemId,
                                        String descripcion, BigDecimal cantidad, BigDecimal precioUnitario)
            throws DentrixException {
        if (borradorId == null) {
            throw new DentrixException("El comprobante en borrador es obligatorio");
        }
        Pago documento = pagoDAO.buscarPorId(cn, borradorId)
                .orElseThrow(() -> new DentrixException("Comprobante no encontrado: " + borradorId));
        if (!"BORRADOR".equals(documento.getEstado())) {
            throw new DentrixException("El comprobante " + borradorId + " esta " + documento.getEstado()
                    + "; solo se edita el detalle de un BORRADOR");
        }
        if (cantidad == null || cantidad.signum() <= 0) {
            throw new DentrixException("La cantidad del item debe ser mayor a 0");
        }
        if (precioUnitario != null && precioUnitario.signum() < 0) {
            throw new DentrixException("El precio unitario del item no puede ser negativo");
        }
        String texto = descripcion == null ? "" : descripcion.trim();
        BigDecimal precio = precioUnitario;
        if (presupuestoItemId != null) {
            PresupuestoItem item = presupuestoDAO.buscarItem(cn, presupuestoItemId)
                    .orElseThrow(() -> new DentrixException(
                            "Item del presupuesto no encontrado: " + presupuestoItemId));
            Presupuesto presupuesto = presupuestoDAO.buscarPorId(cn, item.getPresupuestoId())
                    .orElseThrow(() -> new DentrixException(
                            "Presupuesto no encontrado: " + item.getPresupuestoId()));
            if (!"ACEPTADO".equals(presupuesto.getEstado())) {
                throw new DentrixException("El presupuesto " + presupuesto.getId() + " esta en "
                        + presupuesto.getEstado() + "; solo se cobran items de un presupuesto ACEPTADO");
            }
            if (presupuestoDAO.estaFacturado(cn, item.getId())
                    || yaEstaEnElDetalle(cn, borradorId, item.getId())) {
                throw new DentrixException("El item " + item.getId() + " ya fue facturado");
            }
            if (texto.isEmpty()) {
                texto = item.getTratamientoNombre() == null || item.getTratamientoNombre().isBlank()
                        ? "Item " + item.getId() : item.getTratamientoNombre();
            }
            if (precio == null) {
                precio = item.getMontoNeto() == null ? item.getSubtotal() : item.getMontoNeto();
            }
        }
        if (texto.isEmpty()) {
            throw new DentrixException("La descripcion del item es obligatoria");
        }
        if (precio == null) {
            precio = BigDecimal.ZERO;
        }
        ComprobanteItem item = new ComprobanteItem();
        item.setPagoId(borradorId);
        item.setPresupuestoItemId(presupuestoItemId);
        item.setDescripcion(texto);
        item.setCantidad(cantidad);
        item.setPrecioUnitario(precio);
        item.setAfectacionIgv("10");
        Long id = comprobanteDAO.insertarItem(cn, item);
        for (ComprobanteItem guardado : comprobanteDAO.listarItems(cn, borradorId)) {
            if (id.equals(guardado.getId())) {
                return guardado;
            }
        }
        throw new DentrixException("No se pudo releer el item del comprobante");
    }

    private boolean yaEstaEnElDetalle(Connection cn, Long borradorId, Long presupuestoItemId)
            throws DentrixException {
        for (ComprobanteItem existente : comprobanteDAO.listarItems(cn, borradorId)) {
            if (presupuestoItemId.equals(existente.getPresupuestoItemId())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Confirma un comprobante BORRADOR y lo emite con numero correlativo de la serie B001.
     * <p>
     * Exige al menos una linea de detalle y una modalidad valida; Yape, Plin y tarjeta
     * requieren numero de operacion.
     *
     * @param borradorId comprobante a confirmar
     * @param modalidad modalidad de pago: EFECTIVO, YAPE, PLIN o TARJETA
     * @param operacionRef referencia de la operacion; obligatoria salvo en efectivo
     * @return el comprobante EMITIDO, releido de la base de datos
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si el comprobante no esta
     *         BORRADOR, si no tiene items, si la modalidad no es valida o falta la
     *         operacion, o si falla la actualizacion
     */
    public Pago confirmar(Long borradorId, String modalidad, String operacionRef) throws DentrixException {
        autorizador.exigir(Accion.CAJA_COBRAR);
        try {
            Pago confirmado = unidadDeTrabajo.ejecutar(cn -> confirmar(cn, borradorId, modalidad, operacionRef));
            LOG.info("Pago confirmado id={} numero={} modalidad={}", confirmado.getId(), confirmado.getNumero(), confirmado.getModalidad());
            return confirmado;
        } catch (DentrixException e) {
            throw traducir(e);
        }
    }

    private Pago confirmar(Connection cn, Long borradorId, String modalidad, String operacionRef)
            throws DentrixException {
        if (borradorId == null) {
            throw new DentrixException("El comprobante en borrador es obligatorio");
        }
        Pago documento = pagoDAO.buscarPorId(cn, borradorId)
                .orElseThrow(() -> new DentrixException("Comprobante no encontrado: " + borradorId));
        if (!"BORRADOR".equals(documento.getEstado())) {
            throw new DentrixException("El comprobante " + borradorId + " esta " + documento.getEstado()
                    + "; solo se confirma un BORRADOR");
        }
        if (comprobanteDAO.listarItems(cn, borradorId).isEmpty()) {
            throw new DentrixException("El comprobante " + borradorId
                    + " no tiene items; no se puede confirmar");
        }
        String mod = validarModalidad(modalidad, operacionRef);
        comprobanteDAO.bloquearSerie(cn, "B001");
        documento.setNumero(comprobanteDAO.siguienteNumero(cn, "B001"));
        documento.setModalidad(mod);
        documento.setOperacionRef(operacionRef);
        documento.setEstado("EMITIDO");
        pagoDAO.actualizar(cn, documento);
        return pagoDAO.buscarPorId(cn, borradorId)
                .orElseThrow(() -> new DentrixException("No se pudo releer el comprobante emitido"));
    }

    /**
     * Anula un comprobante emitido con motivo.
     * <p>
     * Solo aplica a documentos, no a abonos, y no admite un comprobante ya ANULADO. La
     * anulacion exige motivo y usuario y no borra la fila.
     *
     * @param pagoId comprobante a anular
     * @param motivo razon de la anulacion; obligatoria
     * @param usuarioId usuario que anula
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falta el comprobante o el
     *         motivo, si el id corresponde a un abono, si ya esta ANULADO o si falla la
     *         operacion
     */
    public void anular(Long pagoId, String motivo, Integer usuarioId) throws DentrixException {
        autorizador.exigir(Accion.CAJA_ANULAR);
        if (pagoId == null) {
            throw new DentrixException("El comprobante a anular es obligatorio");
        }
        if (motivo == null || motivo.isBlank()) {
            throw new DentrixException("El motivo de anulacion es obligatorio");
        }
        Pago documento = pagoDAO.buscarPorId(pagoId)
                .orElseThrow(() -> new DentrixException("Comprobante no encontrado: " + pagoId));
        if (documento.esAbono()) {
            throw new DentrixException("El id " + pagoId
                    + " corresponde a un abono; solo se anulan documentos");
        }
        if ("ANULADO".equals(documento.getEstado())) {
            throw new DentrixException("El comprobante " + pagoId + " ya esta ANULADO");
        }
        try {
            comprobanteDAO.anular(pagoId, motivo.trim(), usuarioId);
            LOG.warn("Pago anulado id={} motivo={}", pagoId, motivo.trim());
        } catch (DentrixException e) {
            throw traducir(e);
        }
    }

    /**
     * Lista el detalle de un comprobante.
     *
     * @param pagoId identificador del comprobante
     * @return lineas del comprobante
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falta el comprobante o si
     *         falla la consulta
     */
    public List<ComprobanteItem> itemsComprobante(Long pagoId) throws DentrixException {
        autorizador.exigir(Accion.CAJA_VER);
        if (pagoId == null) {
            throw new DentrixException("El comprobante es obligatorio");
        }
        return comprobanteDAO.listarItems(pagoId);
    }

    /**
     * Emite una boleta completa en un solo paso: crea el borrador, agrega el detalle, lo
     * confirma y lo devuelve emitido.
     * <p>
     * Las lineas pueden ser items de presupuesto o venta directa, pero no ambas cosas a la
     * vez. Todas las lineas de item deben pertenecer al mismo presupuesto, que debe estar
     * ACEPTADO y del mismo paciente; el item debe estar cobrable y no facturado. En venta
     * directa el precio sale del tarifario vigente y la pieza debe ser FDI valida. Si hay
     * ficha, su derivacion debe estar ACEPTADA (RF-07).
     *
     * @param pacienteId paciente de la boleta
     * @param modalidad modalidad de pago
     * @param operacionRef referencia de la operacion; obligatoria salvo en efectivo
     * @param fichaId ficha clinica; puede ser nula
     * @param odontologoId odontologo que atendio; puede ser nulo
     * @param usuarioCajaId usuario de caja que emite
     * @param cierreId cierre de caja asociado; puede ser nulo
     * @param lineas lineas de la boleta; al menos una
     * @return la boleta emitida
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falta un dato, si se
     *         mezclan items y venta directa, si los items son de presupuestos distintos o
     *         no estan cobrables, si la derivacion no esta ACEPTADA o si falla el registro
     */
    public Pago emitirBoleta(Integer pacienteId, String modalidad, String operacionRef, Long fichaId,
                             Integer odontologoId, Integer usuarioCajaId, Long cierreId,
                             List<LineaBoleta> lineas) throws DentrixException {
        autorizador.exigir(Accion.CAJA_COBRAR);
        if (pacienteId == null) {
            throw new DentrixException("El paciente es obligatorio para emitir la boleta");
        }
        pacienteDAO.buscarPorId(pacienteId)
                .orElseThrow(() -> new DentrixException("Paciente no encontrado"));
        if (usuarioCajaId == null) {
            throw new DentrixException("El usuario de caja es obligatorio para emitir la boleta");
        }
        if (lineas == null || lineas.isEmpty()) {
            throw new DentrixException("La boleta debe incluir al menos un tratamiento");
        }
        String mod = validarModalidad(modalidad, operacionRef);
        List<LineaBoleta> lineasItem = new ArrayList<>();
        List<LineaBoleta> lineasDirectas = new ArrayList<>();
        for (LineaBoleta linea : lineas) {
            if (linea == null) {
                throw new DentrixException("Cada linea de la boleta es obligatoria");
            }
            if (linea.esItem()) {
                lineasItem.add(linea);
            } else {
                lineasDirectas.add(linea);
            }
        }
        if (!lineasItem.isEmpty() && !lineasDirectas.isEmpty()) {
            throw new DentrixException(
                    "No se puede mezclar items del presupuesto con venta directa en la misma boleta");
        }
        Long fichaFinal = fichaId;
        List<ComprobanteItem> detalles = new ArrayList<>();
        if (!lineasItem.isEmpty()) {
            Long presupuestoId = null;
            Presupuesto presupuesto = null;
            for (LineaBoleta linea : lineasItem) {
                PresupuestoItem item = presupuestoDAO.buscarItem(linea.presupuestoItemId())
                        .orElseThrow(() -> new DentrixException(
                                "Item del presupuesto no encontrado: " + linea.presupuestoItemId()));
                if (presupuestoId == null) {
                    presupuestoId = item.getPresupuestoId();
                    Long presupuestoIdLeido = presupuestoId;
                    presupuesto = presupuestoDAO.buscarPorId(presupuestoIdLeido)
                            .orElseThrow(() -> new DentrixException(
                                    "Presupuesto no encontrado: " + presupuestoIdLeido));
                    if (!presupuesto.estaAceptado()) {
                        throw new DentrixException("El presupuesto " + presupuestoId + " esta en "
                                + presupuesto.getEstado()
                                + "; solo se cobran items de un presupuesto ACEPTADO");
                    }
                    if (!pacienteId.equals(presupuesto.getPacienteId())) {
                        throw new DentrixException("El presupuesto " + presupuestoId + " pertenece al paciente "
                                + presupuesto.getPacienteId() + " y no al paciente " + pacienteId);
                    }
                    if (fichaFinal == null) {
                        fichaFinal = presupuesto.getFichaId();
                    }
                } else if (!presupuestoId.equals(item.getPresupuestoId())) {
                    throw new DentrixException("Todos los items de la boleta deben ser del mismo presupuesto; "
                            + "el item " + item.getId() + " es del presupuesto " + item.getPresupuestoId());
                }
                if (!ESTADOS_COBRABLES.contains(item.getEstado())) {
                    throw new DentrixException("El item " + item.getId() + " esta en estado " + item.getEstado()
                            + "; solo se cobra un item ACEPTADO, EN_EJECUCION, EJECUTADO o CONTROLADO");
                }
                if (presupuestoDAO.estaFacturado(item.getId())) {
                    throw new DentrixException("El item " + item.getId() + " ya fue facturado");
                }
                BigDecimal monto = item.getMontoNeto() == null ? item.getSubtotal() : item.getMontoNeto();
                if (monto == null) {
                    monto = BigDecimal.ZERO;
                }
                ComprobanteItem detalle = new ComprobanteItem();
                detalle.setPresupuestoItemId(item.getId());
                detalle.setDescripcion(item.getTratamientoNombre() == null
                        || item.getTratamientoNombre().isBlank()
                        ? "Item " + item.getId() : item.getTratamientoNombre());
                detalle.setCantidad(BigDecimal.ONE);
                detalle.setPrecioUnitario(monto.setScale(2, RoundingMode.HALF_UP));
                detalles.add(detalle);
            }
        } else {
            if (fichaFinal != null) {
                FichaClinica ficha = fichaClinicaDAO.buscarPorId(fichaFinal)
                        .orElseThrow(() -> new DentrixException("Ficha clinica no encontrada"));
                if (!"ACEPTADA".equals(ficha.getEstadoDerivacion())) {
                    throw new DentrixException("La ficha está en derivación " + ficha.getEstadoDerivacion()
                            + "; solo se factura con derivación ACEPTADA (RF-07)");
                }
            }
            for (LineaBoleta linea : lineasDirectas) {
                if (linea.tratamientoId() == null) {
                    throw new DentrixException("Cada linea de la boleta debe indicar el tratamiento");
                }
                if (linea.cantidad() == null || linea.cantidad() < 1) {
                    throw new DentrixException("La cantidad de cada linea debe ser al menos 1");
                }
                if (!PiezaFdi.esValida(linea.piezaFdi())) {
                    throw new DentrixException("La pieza FDI " + linea.piezaFdi()
                            + " no es valida: debe estar entre 11 y 48 (diente 1-8) "
                            + "o entre 51 y 85 (diente 1-5)");
                }
                BigDecimal precio = tarifario.precioVigente(linea.tratamientoId());
                ComprobanteItem detalle = new ComprobanteItem();
                detalle.setDescripcion(tratamientoDAO.buscarPorId(linea.tratamientoId())
                        .map(Tratamiento::getNombre)
                        .orElse("Tratamiento " + linea.tratamientoId()));
                detalle.setCantidad(BigDecimal.valueOf(linea.cantidad()));
                detalle.setPrecioUnitario(precio);
                detalles.add(detalle);
            }
        }
        Long fichaBoleta = fichaFinal;
        try {
            return unidadDeTrabajo.ejecutar(cn -> {
                Pago borrador = crearBorrador(cn, pacienteId, fichaBoleta, usuarioCajaId, cierreId);
                if (odontologoId != null) {
                    Pago guardado = pagoDAO.buscarPorId(cn, borrador.getId()).orElse(borrador);
                    guardado.setOdontologoId(odontologoId);
                    pagoDAO.actualizar(cn, guardado);
                }
                for (ComprobanteItem detalle : detalles) {
                    agregarItem(cn, borrador.getId(), detalle.getPresupuestoItemId(),
                            detalle.getDescripcion(), detalle.getCantidad(), detalle.getPrecioUnitario());
                }
                return confirmar(cn, borrador.getId(), mod, operacionRef);
            });
        } catch (DentrixException e) {
            throw traducir(e);
        }
    }

    /**
     * Registra un abono sobre un comprobante emitido.
     * <p>
     * El abono apunta siempre a la boleta de origen, nunca a otro abono (RF-08), y solo se
     * admite si el documento esta EMITIDO con estado de pago PENDIENTE o PARCIAL. El monto
     * debe ser mayor a cero y no superar el saldo deudor. La imputacion se reparte entre
     * los items facturados del documento sin exceder el saldo de cada item.
     *
     * @param documentoId comprobante que recibe el pago
     * @param monto monto del abono; mayor a cero
     * @param modalidad modalidad de pago
     * @param operacionRef referencia de la operacion; obligatoria salvo en efectivo
     * @param usuarioCajaId usuario de caja que registra
     * @return el abono registrado, releido de la base de datos
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si el documento no existe, si
     *         es un abono, si esta BORRADOR o ANULADO, si ya esta pagado, si el monto es
     *         invalido o excede el saldo, o si falla el registro
     */
    public Pago registrarAbono(Long documentoId, BigDecimal monto, String modalidad, String operacionRef,
                               Integer usuarioCajaId) throws DentrixException {
        autorizador.exigir(Accion.CAJA_COBRAR);
        try {
            return unidadDeTrabajo.ejecutar(cn -> {
                Pago documento = pagoDAO.buscarPorId(cn, documentoId)
                        .orElseThrow(() -> new DentrixException("Documento de pago no encontrado"));
                if (documento.getPagoOrigenId() != null) {
                    throw new DentrixException("El id " + documentoId
                            + " corresponde a un abono; el abono debe apuntar a la boleta (RF-08)");
                }
                if ("BORRADOR".equals(documento.getEstado()) || "ANULADO".equals(documento.getEstado())) {
                    throw new DentrixException("El documento " + documentoId + " esta " + documento.getEstado()
                            + "; solo se abona sobre un comprobante EMITIDO");
                }
                if (usuarioCajaId == null) {
                    throw new DentrixException("El usuario de caja es obligatorio para registrar el abono");
                }
                if (monto == null || monto.signum() <= 0) {
                    throw new DentrixException("El monto del abono debe ser mayor a 0 (RF-08)");
                }
                String mod = validarModalidad(modalidad, operacionRef);
                if (!"PENDIENTE".equals(documento.getEstadoPago())
                        && !"PARCIAL".equals(documento.getEstadoPago())) {
                    throw new DentrixException("El documento " + documento.getNumero()
                            + " no admite abonos porque su estado de pago es " + documento.getEstadoPago()
                            + " (RF-08)");
                }
                if (monto.compareTo(documento.getSaldoDeudor()) > 0) {
                    throw new DentrixException("RF-08: el abono excede el saldo pendiente (monto S/ " + monto
                            + " sobre saldo S/ " + documento.getSaldoDeudor() + ")");
                }
                Pago abono = new Pago();
                abono.setNumero(null);
                abono.setTipo("BOLETA");
                abono.setEstado("EMITIDO");
                abono.setPagoOrigenId(documentoId);
                abono.setFecha(LocalDateTime.now());
                abono.setPacienteId(documento.getPacienteId());
                abono.setUsuarioCajaId(usuarioCajaId);
                abono.setCierreId(documento.getCierreId());
                abono.setModalidad(mod);
                abono.setOperacionRef(operacionRef);
                abono.setSubtotal(BigDecimal.ZERO);
                abono.setIgv(BigDecimal.ZERO);
                abono.setMonto(monto);
                abono.setSaldoDeudor(BigDecimal.ZERO);
                abono.setEstadoPago("PENDIENTE");
                List<ItemFacturado> facturados = pagoDAO.listarItemsFacturados(cn, documentoId);
                List<Imputacion> imputaciones = new ArrayList<>();
                BigDecimal restante = monto;
                for (ItemFacturado item : facturados) {
                    if (restante.signum() <= 0) {
                        break;
                    }
                    BigDecimal ya = presupuestoDAO.imputadoDeItem(cn, item.presupuestoItemId());
                    BigDecimal saldo = item.monto().subtract(ya == null ? BigDecimal.ZERO : ya);
                    if (saldo.signum() <= 0) {
                        continue;
                    }
                    BigDecimal asignado = restante.min(saldo);
                    imputaciones.add(new Imputacion(item.presupuestoItemId(), asignado));
                    restante = restante.subtract(asignado);
                }
                if (imputaciones.isEmpty()) {
                    abono.setId(pagoDAO.insertar(cn, abono));
                } else {
                    abono.setId(pagoDAO.insertarConImputaciones(cn, abono, imputaciones, usuarioCajaId));
                }
                return pagoDAO.buscarPorId(cn, abono.getId())
                        .orElseThrow(() -> new DentrixException("No se pudo releer el abono registrado"));
            });
        } catch (DentrixException e) {
            throw traducir(e);
        }
    }

    /**
     * Lista las boletas de un dia ordenadas por fecha e identificador.
     *
     * @param fecha dia a consultar; obligatorio
     * @return boletas emitidas en esa fecha
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falta la fecha o si falla
     *         la consulta
     */
    public List<Pago> boletasDelDia(LocalDate fecha) throws DentrixException {
        autorizador.exigir(Accion.CAJA_VER);
        if (fecha == null) {
            throw new DentrixException("La fecha de las boletas es obligatoria");
        }
        List<Pago> boletas = new ArrayList<>(pagoDAO.listarBoletasPorFecha(fecha));
        boletas.sort(Comparator.comparing(Pago::getFecha).thenComparing(Pago::getId));
        return boletas;
    }

    /**
     * Busca una boleta por su numero de comprobante.
     *
     * @param numero numero del comprobante
     * @return la boleta encontrada
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falta el numero, si no
     *         existe esa boleta o si falla la consulta
     */
    public Pago buscarBoleta(String numero) throws DentrixException {
        autorizador.exigir(Accion.CAJA_VER);
        if (numero == null || numero.isBlank()) {
            throw new DentrixException("El numero de la boleta es obligatorio");
        }
        return pagoDAO.buscarPorNumero(numero.trim())
                .orElseThrow(() -> new DentrixException("No existe la boleta " + numero));
    }

    /**
     * Lista los abonos registrados sobre un documento.
     *
     * @param documentoId identificador de la boleta de origen
     * @return abonos del documento
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falla la consulta
     */
    public List<Pago> abonosDe(Long documentoId) throws DentrixException {
        autorizador.exigir(Accion.CAJA_VER);
        return pagoDAO.listarAbonos(documentoId);
    }

    /**
     * Abre el cierre de caja de una fecha y turno con estado ABIERTO.
     * <p>
     * No se admite otro cierre para la misma fecha y turno. El turno vacio equivale a
     * DIURNO y la tolerancia del arqueo parte en 1.00. El fondo inicial se graba en un
     * segundo paso porque el trigger del historial lo exige en cero al insertar.
     *
     * @param fecha fecha del cierre; obligatoria
     * @param turno turno del cierre; nulo o vacio usa DIURNO
     * @param cajeroId cajero responsable
     * @param fondoInicial fondo de caja inicial; nulo equivale a cero
     * @return el cierre ABIERTO
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falta la fecha o el cajero,
     *         si el fondo es negativo, si ya existe el cierre de esa fecha y turno o si
     *         falla el registro
     */
    public CierreCaja abrirCierre(LocalDate fecha, String turno, Integer cajeroId,
                                  BigDecimal fondoInicial) throws DentrixException {
        autorizador.exigir(Accion.CIERRE_CAJA);
        if (fecha == null) {
            throw new DentrixException("La fecha del cierre es obligatoria");
        }
        if (cajeroId == null) {
            throw new DentrixException("El cajero del cierre es obligatorio");
        }
        String t = (turno == null || turno.isBlank()) ? "DIURNO" : turno.trim().toUpperCase(Locale.ROOT);
        BigDecimal fondo = fondoInicial == null ? BigDecimal.ZERO : fondoInicial;
        if (fondo.signum() < 0) {
            throw new DentrixException("El fondo inicial no puede ser negativo");
        }
        try {
            return unidadDeTrabajo.ejecutar(cn -> {
                if (cierreCajaDAO.buscarPorFechaYTurno(cn, fecha, t).isPresent()) {
                    throw new DentrixException("Ya existe un cierre para esa fecha y turno");
                }
                CierreCaja cierre = new CierreCaja();
                cierre.setFecha(fecha);
                cierre.setTurno(t);
                cierre.setCajeroId(cajeroId);
                cierre.setFondoInicial(BigDecimal.ZERO);
                cierre.setHistorialFondos("[]");
                cierre.setEfectivoSistema(BigDecimal.ZERO);
                cierre.setBilleterasSistema(BigDecimal.ZERO);
                cierre.setTotalSistema(BigDecimal.ZERO);
                cierre.setEfectivoContado(null);
                cierre.setTolerancia(BigDecimal.ONE);
                cierre.setMotivoDiferencia(null);
                cierre.setEstado("ABIERTO");
                cierre.setActaGenerada(false);
                cierreCajaDAO.insertar(cn, cierre);
                CierreCaja abierto = cierreCajaDAO.buscarPorId(cn, cierre.getId())
                        .orElseThrow(() -> new DentrixException(
                                "Cierre de caja no encontrado: " + cierre.getId()));
                abierto.setFondoInicial(fondo);
                cierreCajaDAO.actualizar(cn, abierto);
                return cierreCajaDAO.buscarPorId(cn, cierre.getId())
                        .orElseThrow(() -> new DentrixException(
                                "Cierre de caja no encontrado: " + cierre.getId()));
            });
        } catch (DentrixException e) {
            throw traducir(e);
        }
    }

    /**
     * Obtiene el cierre de caja de una fecha.
     *
     * @param fecha fecha del cierre; obligatoria
     * @return el cierre registrado para esa fecha
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si falta la fecha, si no hay
     *         cierre para esa fecha o si falla la consulta
     */
    public CierreCaja buscarCierre(LocalDate fecha) throws DentrixException {
        autorizador.exigir(Accion.CIERRE_CAJA);
        if (fecha == null) {
            throw new DentrixException("La fecha del cierre es obligatoria");
        }
        return cierreCajaDAO.buscarPorFecha(fecha)
                .orElseThrow(() -> new DentrixException("Sin cierre de caja para esa fecha"));
    }

    /**
     * Cambia el fondo inicial de un cierre que sigue ABIERTO.
     *
     * @param cierreId identificador del cierre
     * @param nuevoFondo nuevo fondo inicial; no puede ser negativo
     * @return el cierre actualizado
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si el cierre no existe, si su
     *         estado no es ABIERTO, si el fondo es nulo o negativo, o si falla la
     *         actualizacion
     */
    public CierreCaja cambiarFondo(Long cierreId, BigDecimal nuevoFondo) throws DentrixException {
        autorizador.exigir(Accion.CIERRE_CAJA);
        CierreCaja cierre = cierrePorId(cierreId);
        if (!"ABIERTO".equals(cierre.getEstado())) {
            throw new DentrixException("Solo se cambia el fondo de un cierre en estado ABIERTO; el estado actual es "
                    + cierre.getEstado());
        }
        if (nuevoFondo == null || nuevoFondo.signum() < 0) {
            throw new DentrixException("El fondo inicial no puede ser negativo");
        }
        cierre.setFondoInicial(nuevoFondo);
        try {
            cierreCajaDAO.actualizar(cierre);
        } catch (DentrixException e) {
            throw traducir(e);
        }
        return cierrePorId(cierreId);
    }

    /**
     * Consolida el cierre sin tolerancia ni motivo explicitos.
     * <p>
     * Variante de conveniencia que delega en {@code consolidar} con tolerancia y motivo
     * nulos; se usan la tolerancia ya guardada en el cierre y no se registra motivo.
     *
     * @param cierreId identificador del cierre
     * @param efectivoContado efectivo contado en caja
     * @param usuarioId usuario que consolida
     * @return el cierre CONSOLIDADO
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si el cierre no esta ABIERTO,
     *         si falta el efectivo o el usuario, o si la diferencia supera la tolerancia
     *         sin motivo
     */
    public CierreCaja consolidar(Long cierreId, BigDecimal efectivoContado, Integer usuarioId)
            throws DentrixException {
        autorizador.exigir(Accion.CIERRE_CAJA);
        return consolidar(cierreId, efectivoContado, null, null, usuarioId);
    }

    /**
     * Consolida el cierre comparando el efectivo contado con el sistema.
     * <p>
     * Calcula los totales en Java desde los abonos del cierre (efectivo, Yape mas Plin y
     * total), obtiene la diferencia contra el efectivo esperado y, si supera la
     * tolerancia, exige motivo del arqueo (P6). El cierre pasa a CONSOLIDADO con usuario y
     * fecha de consolidacion.
     *
     * @param cierreId identificador del cierre
     * @param efectivoContado efectivo contado en caja; obligatorio
     * @param tolerancia tolerancia del arqueo; nula usa la del cierre
     * @param motivoDiferencia justificacion de la diferencia; obligatoria si se excede la
     *        tolerancia
     * @param usuarioId usuario que consolida
     * @return el cierre CONSOLIDADO
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si el cierre no esta ABIERTO,
     *         si falta el efectivo o el usuario, si la tolerancia es negativa o si la
     *         diferencia supera la tolerancia sin motivo
     */
    public CierreCaja consolidar(Long cierreId, BigDecimal efectivoContado, BigDecimal tolerancia,
                                 String motivoDiferencia, Integer usuarioId)
            throws DentrixException {
        autorizador.exigir(Accion.CIERRE_CAJA);
        CierreCaja cierre = cierrePorId(cierreId);
        if (!"ABIERTO".equals(cierre.getEstado())) {
            throw new DentrixException("Solo se consolida un cierre en estado ABIERTO; el estado actual es "
                    + cierre.getEstado());
        }
        if (efectivoContado == null) {
            throw new DentrixException("El efectivo contado es obligatorio para consolidar el cierre");
        }
        if (usuarioId == null) {
            throw new DentrixException("El usuario que consolida el cierre es obligatorio");
        }
        BigDecimal tol = tolerancia != null ? tolerancia
                : (cierre.getTolerancia() == null ? BigDecimal.ONE : cierre.getTolerancia());
        if (tol.signum() < 0) {
            throw new DentrixException("La tolerancia del arqueo no puede ser negativa");
        }
        String motivo = motivoDiferencia == null ? null : motivoDiferencia.trim();
        TotalesCierre totales = calcularTotales(pagoDAO.listarPorCierre(cierreId));
        BigDecimal fondo = cierre.getFondoInicial() == null ? BigDecimal.ZERO : cierre.getFondoInicial();
        BigDecimal diferencia = efectivoContado.subtract(fondo).subtract(totales.efectivo());
        if (diferencia.abs().compareTo(tol) > 0 && (motivo == null || motivo.isEmpty())) {
            throw new DentrixException("P6: la diferencia S/ " + diferencia.toPlainString()
                    + " supera la tolerancia S/ " + tol.toPlainString() + "; registra el motivo del arqueo");
        }
        cierre.setEfectivoSistema(totales.efectivo());
        cierre.setBilleterasSistema(totales.billeteras());
        cierre.setTotalSistema(totales.total());
        cierre.setEfectivoContado(efectivoContado);
        cierre.setTolerancia(tol);
        cierre.setMotivoDiferencia(motivo == null || motivo.isEmpty() ? null : motivo);
        cierre.setEstado("CONSOLIDADO");
        cierre.setConsolidadoPor(usuarioId);
        cierre.setConsolidadoEn(LocalDateTime.now());
        try {
            cierreCajaDAO.actualizar(cierre);
        } catch (DentrixException e) {
            throw traducir(e);
        }
        return cierrePorId(cierreId);
    }

    /**
     * Marca que el acta del cierre ya fue generada.
     * <p>
     * Solo se admite sobre un cierre CONSOLIDADO.
     *
     * @param cierreId identificador del cierre
     * @throws pe.edu.utp.dentrix.excepcion.DentrixException si el cierre no existe, si su
     *         estado no es CONSOLIDADO o si falla la actualizacion
     */
    public void marcarActaGenerada(Long cierreId) throws DentrixException {
        autorizador.exigir(Accion.CIERRE_CAJA);
        CierreCaja cierre = cierrePorId(cierreId);
        if (!"CONSOLIDADO".equals(cierre.getEstado())) {
            throw new DentrixException("El acta solo se marca en un cierre CONSOLIDADO; el estado actual es "
                    + cierre.getEstado());
        }
        cierre.setActaGenerada(true);
        try {
            cierreCajaDAO.actualizar(cierre);
        } catch (DentrixException e) {
            throw traducir(e);
        }
    }

    private String validarModalidad(String modalidad, String operacionRef) throws DentrixException {
        String mod = (modalidad == null || modalidad.isBlank())
                ? "EFECTIVO" : modalidad.trim().toUpperCase(Locale.ROOT);
        if (!MODALIDADES.contains(mod)) {
            throw new DentrixException("Modalidad de pago no valida: " + modalidad);
        }
        String errorOperacion = Validaciones.validarNumeroOperacion(mod, operacionRef);
        if (errorOperacion != null) {
            throw new DentrixException(errorOperacion);
        }
        return mod;
    }

    static TotalesCierre calcularTotales(List<Pago> pagos) {
        BigDecimal efectivo = BigDecimal.ZERO;
        BigDecimal billeteras = BigDecimal.ZERO;
        BigDecimal total = BigDecimal.ZERO;
        if (pagos == null) {
            return new TotalesCierre(efectivo, billeteras, total);
        }
        for (Pago pago : pagos) {
            if (pago == null || pago.getPagoOrigenId() == null) {
                continue;
            }
            BigDecimal monto = pago.getMonto() == null ? BigDecimal.ZERO : pago.getMonto();
            total = total.add(monto);
            if ("EFECTIVO".equals(pago.getModalidad())) {
                efectivo = efectivo.add(monto);
            } else if ("YAPE".equals(pago.getModalidad()) || "PLIN".equals(pago.getModalidad())) {
                billeteras = billeteras.add(monto);
            }
        }
        return new TotalesCierre(efectivo, billeteras, total);
    }

    record TotalesCierre(BigDecimal efectivo, BigDecimal billeteras, BigDecimal total) {
    }

    private CierreCaja cierrePorId(Long cierreId) throws DentrixException {
        if (cierreId == null) {
            throw new DentrixException("El identificador del cierre de caja es obligatorio");
        }
        return cierreCajaDAO.buscarPorId(cierreId)
                .orElseThrow(() -> new DentrixException("Cierre de caja no encontrado: " + cierreId));
    }

    private DentrixException traducir(DentrixException e) {
        if (e.getCause() instanceof SQLException sqle) {
            String estado = sqle.getSQLState();
            String mensaje = sqle.getMessage() == null ? "" : sqle.getMessage();
            if (mensaje.contains("RF-07")) {
                return new DentrixException(
                        "No se puede facturar la ficha: la derivacion no esta ACEPTADA (RF-07).", e);
            }
            if (mensaje.contains("RF-08")) {
                return new DentrixException("Regla de caja infringida (RF-08): " + mensaje, e);
            }
            if (mensaje.contains("pagos registrados")) {
                return new DentrixException("R5: el documento tiene pagos registrados; "
                        + "requiere nota de credito (fuera de alcance v3).", e);
            }
            if (mensaje.contains("P5:")) {
                return new DentrixException("Regla del comprobante (P5): " + mensaje, e);
            }
            if ("23505".equals(estado)) {
                return new DentrixException("Ya existe un comprobante con los mismos datos (duplicado).", e);
            }
            if ("23514".equals(estado)) {
                return new DentrixException("Los datos de caja no cumplen una regla de validacion.", e);
            }
        }
        return e;
    }
}
