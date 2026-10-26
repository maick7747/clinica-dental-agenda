/**
 * Implementaciones JDBC de los DAO.
 *
 * <p>Cada clase {@code *DAOImpl} traduce las operaciones del contrato a SQL sobre el
 * esquema {@code dentrix}, mapea {@code ResultSet} a modelos y envuelve los errores de
 * PostgreSQL en {@link pe.edu.utp.dentrix.excepcion.DentrixException}. Las operaciones
 * que deben ser atomicas (aceptar un presupuesto, emitir un comprobante, imputar un
 * pago) abren una transaccion propia sobre una conexion del pool.</p>
 */
package pe.edu.utp.dentrix.dao.impl;
