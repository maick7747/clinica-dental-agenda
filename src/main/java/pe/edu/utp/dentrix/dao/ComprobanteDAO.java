package pe.edu.utp.dentrix.dao;

import pe.edu.utp.dentrix.excepcion.DentrixException;
import pe.edu.utp.dentrix.model.ComprobanteItem;
import pe.edu.utp.dentrix.model.Pago;

import java.sql.Connection;
import java.util.List;

public interface ComprobanteDAO {

    Long insertarItem(ComprobanteItem item) throws DentrixException;

    Long insertarItem(Connection cn, ComprobanteItem item) throws DentrixException;

    List<ComprobanteItem> listarItems(Long pagoId) throws DentrixException;

    List<ComprobanteItem> listarItems(Connection cn, Long pagoId) throws DentrixException;

    boolean eliminarItem(Long id) throws DentrixException;

    Long crearBorrador(Pago pago) throws DentrixException;

    Long crearBorrador(Connection cn, Pago pago) throws DentrixException;

    String siguienteNumero(String serie) throws DentrixException;

    String siguienteNumero(Connection cn, String serie) throws DentrixException;

    void bloquearSerie(Connection cn, String serie) throws DentrixException;

    void anular(Long pagoId, String motivo, Integer usuarioId) throws DentrixException;
}
