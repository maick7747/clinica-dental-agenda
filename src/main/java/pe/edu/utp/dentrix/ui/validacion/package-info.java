/**
 * Validacion en vivo de formularios.
 *
 * <p>{@link pe.edu.utp.dentrix.ui.validacion.CampoValidado} envuelve un control
 * (texto, combo o fecha) con su etiqueta de error, evalua reglas de presencia y formato
 * al salir del campo y revalida desde ese momento en cada cambio;
 * {@link pe.edu.utp.dentrix.ui.validacion.Formulario} valida el conjunto, enfoca el
 * primer campo invalido y detiene el guardado. Las reglas puras estan en
 * {@link pe.edu.utp.dentrix.util.Validaciones}.</p>
 */
package pe.edu.utp.dentrix.ui.validacion;
