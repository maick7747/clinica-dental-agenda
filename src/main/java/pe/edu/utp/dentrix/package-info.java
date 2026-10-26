/**
 * Raiz de la aplicacion Dentrix.
 *
 * <p>Contiene {@link pe.edu.utp.dentrix.DentrixApp}, el punto de entrada JavaFX, y
 * organiza el sistema en capas: {@code config}, {@code controller}, {@code dao},
 * {@code dto}, {@code model}, {@code service}, {@code ui} y {@code util}. La direccion
 * de las dependencias es vista -&gt; servicio -&gt; DAO -&gt; base de datos, de modo que
 * ningun controlador escribe SQL ni conoce la conexion.</p>
 *
 * <p>El proyecto aplica MVC (FXML + controlador + modelo), el patron DAO con
 * interfaces e implementaciones JDBC, pruebas con JUnit 5 y los principios SOLID
 * (responsabilidad unica y dependencia de abstracciones).</p>
 */
package pe.edu.utp.dentrix;
