/**
 * Controladores JavaFX de las pantallas (capa C de MVC).
 *
 * <p>Cada controlador corresponde a un archivo FXML, escucha los eventos de la vista,
 * valida presencia y formato con {@link pe.edu.utp.dentrix.ui.validacion.Formulario} y
 * delega el trabajo real en la capa de servicios a traves de
 * {@link pe.edu.utp.dentrix.config.AppContext}. No ejecutan SQL ni reglas de negocio.</p>
 */
package pe.edu.utp.dentrix.controller;
