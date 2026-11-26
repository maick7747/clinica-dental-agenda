/**
 * Reglas de negocio y casos de uso del sistema.
 *
 * <p>Los controladores solo hablan con esta capa, nunca con los DAO ni con SQL. Cada
 * servicio valida lo que depende del contexto (presencia, estados permitidos, permisos),
 * coordina uno o varios DAO dentro de una transaccion y traduce los errores de la base
 * de datos a mensajes entendibles. La base sigue siendo la autoridad final de las
 * reglas criticas: estados, inmutabilidad, saldos y precios congelados.</p>
 */
package pe.edu.utp.dentrix.service;
