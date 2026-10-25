/**
 * Contratos de acceso a datos (patron DAO).
 *
 * <p>Cada interfaz declara las operaciones de una tabla o vista del esquema
 * {@code dentrix}. Los servicios dependen de estas abstracciones, no de JDBC, lo que
 * permite probarlos con dobles y sustituir la implementacion sin tocar la logica.
 * Las implementaciones viven en {@link pe.edu.utp.dentrix.dao.impl}.</p>
 */
package pe.edu.utp.dentrix.dao;
