package pe.edu.utp.dentrix.controller;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import pe.edu.utp.dentrix.config.AppContext;
import pe.edu.utp.dentrix.config.SesionActual;
import pe.edu.utp.dentrix.model.Paciente;
import pe.edu.utp.dentrix.seguridad.Accion;
import pe.edu.utp.dentrix.ui.Navegador;

import java.io.IOException;
import java.util.List;

public class MenuPrincipalController {

    private static final String FXML_LOGIN = "/pe/edu/utp/dentrix/fxml/login.fxml";
    private static final String FXML_SALA_ESPERA = "/pe/edu/utp/dentrix/fxml/sala-espera.fxml";
    private static final String FXML_PACIENTES = "/pe/edu/utp/dentrix/fxml/pacientes.fxml";
    private static final String FXML_AGENDA = "/pe/edu/utp/dentrix/fxml/agenda.fxml";
    private static final String FXML_FICHA = "/pe/edu/utp/dentrix/fxml/ficha-clinica.fxml";
    private static final String FXML_CAJA = "/pe/edu/utp/dentrix/fxml/caja.fxml";
    private static final String FXML_REPORTES = "/pe/edu/utp/dentrix/fxml/reportes.fxml";
    private static final String FXML_CONFIGURACION = "/pe/edu/utp/dentrix/fxml/configuracion.fxml";
    private static final String FXML_USUARIOS = "/pe/edu/utp/dentrix/fxml/usuarios.fxml";

    @FXML
    private Label etiquetaUsuario;

    @FXML
    private Label etiquetaRol;

    @FXML
    private Label etiquetaAvatar;

    @FXML
    private Label etiquetaPantalla;

    @FXML
    private HBox chipPacienteBox;

    @FXML
    private Label chipPacienteTexto;

    @FXML
    private Button btnQuitarPaciente;

    @FXML
    private StackPane panelContenido;

    @FXML
    private Button btnInicio;

    @FXML
    private Button btnSalaEspera;

    @FXML
    private Button btnPacientes;

    @FXML
    private Button btnAgenda;

    @FXML
    private Button btnFicha;

    @FXML
    private Button btnPresupuestos;

    @FXML
    private Button btnEjecucion;

    @FXML
    private Button btnCaja;

    @FXML
    private Button btnReportes;

    @FXML
    private Button btnUsuarios;

    @FXML
    private Button btnConfiguracion;

    private List<Button> botonesNav;

    @FXML
    private void initialize() {
        SesionActual sesion = AppContext.get().sesion();
        if (!sesion.activa()) {
            return;
        }
        botonesNav = List.of(btnInicio, btnSalaEspera, btnPacientes, btnAgenda, btnFicha, btnPresupuestos,
                btnEjecucion, btnCaja, btnReportes, btnUsuarios, btnConfiguracion);
        String nombre = sesion.getNombreCompleto() == null ? "" : sesion.getNombreCompleto().trim();
        etiquetaUsuario.setText(nombre);
        etiquetaAvatar.setText(nombre.isEmpty() ? "" : nombre.substring(0, 1).toUpperCase());
        etiquetaRol.setText(sesion.getRol().getNombre());
        String codigo = sesion.getCodigoRol();
        boolean esAdmin = "ADMINISTRADOR".equals(codigo);
        boolean esOdontologo = "ODONTOLOGO".equals(codigo);
        boolean esRecepcion = "RECEPCION".equals(codigo);
        mostrar(btnSalaEspera, esAdmin || esOdontologo || esRecepcion);
        mostrar(btnPacientes, esAdmin || esRecepcion);
        mostrar(btnAgenda, esAdmin || esOdontologo || esRecepcion);
        mostrar(btnFicha, esAdmin || esOdontologo);
        mostrar(btnPresupuestos, esAdmin || esOdontologo || esRecepcion);
        mostrar(btnEjecucion, esAdmin || esOdontologo);
        mostrar(btnCaja, esAdmin || esRecepcion);
        mostrar(btnReportes, esAdmin);
        mostrar(btnUsuarios, esAdmin);
        mostrar(btnConfiguracion, esAdmin);
        Navegador.reiniciar();
        Navegador.registrar(this::cargar);
        cargar(Navegador.INICIO);
    }

    private void mostrar(Button boton, boolean visible) {
        boton.setVisible(visible);
        boton.setManaged(visible);
    }

    private void activar(Button boton) {
        for (Button b : botonesNav) {
            b.getStyleClass().remove("nav-activo");
        }
        if (boton != null) {
            boton.getStyleClass().add("nav-activo");
        }
    }

    private void cargar(String fxml) {
        Accion accionPantalla = accionDePantalla(fxml);
        if (accionPantalla != null && !AppContext.get().autorizador().puede(accionPantalla)) {
            mostrarAlerta("Tu rol no accede a esta pantalla.");
            return;   // NO navega
        }
        try {
            Parent raiz = FXMLLoader.load(getClass().getResource(fxml));
            panelContenido.getChildren().setAll(raiz);
        } catch (IOException e) {
            mostrarAlerta("No se pudo abrir la pantalla: " + e.getMessage());
        }
        reflejarPantalla(fxml);
        refrescarChipPaciente();
    }

    /**
     * Refleja en la barra superior el paciente que esta en atencion, o lo oculta si no hay.
     */
    public void refrescarChipPaciente() {
        Paciente p = AppContext.get().sesion().getPacienteEnAtencion();
        boolean hay = p != null;
        chipPacienteBox.setVisible(hay);
        chipPacienteBox.setManaged(hay);
        btnQuitarPaciente.setVisible(hay);
        btnQuitarPaciente.setManaged(hay);
        if (hay) {
            chipPacienteTexto.setText("Paciente en atención: "
                    + p.getApellidos() + ", " + p.getNombres() + " (" + p.getDni() + ")");
        } else {
            chipPacienteTexto.setText("");
        }
    }

    @FXML
    private void onQuitarPacienteClick() {
        AppContext.get().sesion().setPacienteEnAtencion(null);
        refrescarChipPaciente();
    }

    /**
     * Refleja en la sidebar y en el titulo la pantalla que se acaba de cargar, venga
     * del menu, del dashboard o de un controlador.
     */
    private void reflejarPantalla(String fxml) {
        Button boton = botonDePantalla(fxml);
        if (boton == null) {
            return;   // pantalla sin entrada en el menu: deja el resaltado como esta
        }
        activar(boton);
        String titulo = tituloDePantalla(fxml);
        if (titulo != null) {
            etiquetaPantalla.setText(titulo);
        }
    }

    private Button botonDePantalla(String fxml) {
        if (fxml == null) {
            return null;
        }
        return switch (fxml) {
            case Navegador.INICIO -> btnInicio;
            case FXML_SALA_ESPERA -> btnSalaEspera;
            case Navegador.PACIENTES -> btnPacientes;
            case FXML_AGENDA -> btnAgenda;
            case FXML_FICHA -> btnFicha;
            case Navegador.PRESUPUESTOS -> btnPresupuestos;
            case Navegador.EJECUCION -> btnEjecucion;
            case FXML_CAJA -> btnCaja;
            case FXML_REPORTES -> btnReportes;
            case FXML_USUARIOS -> btnUsuarios;
            case FXML_CONFIGURACION -> btnConfiguracion;
            default -> null;
        };
    }

    private String tituloDePantalla(String fxml) {
        return switch (fxml) {
            case Navegador.INICIO -> "— Consola Principal";
            case FXML_SALA_ESPERA -> "— Sala de espera";
            case Navegador.PACIENTES -> "— Pacientes";
            case FXML_AGENDA -> "— Agenda";
            case FXML_FICHA -> "— Ficha clínica";
            case Navegador.PRESUPUESTOS -> "— Presupuestos";
            case Navegador.EJECUCION -> "— Ejecución de sesiones";
            case FXML_CAJA -> "— Caja / Cobros";
            case FXML_REPORTES -> "— Reportes";
            case FXML_USUARIOS -> "— Usuarios y accesos";
            case FXML_CONFIGURACION -> "— Configuración";
            default -> null;
        };
    }

    /**
     * Accion de pantalla que protege cada modulo; {@code null} = libre para todos
     * (dashboard y login).
     */
    private Accion accionDePantalla(String fxml) {
        if (fxml == null) {
            return null;
        }
        return switch (fxml) {
            case FXML_SALA_ESPERA -> Accion.SALA_VER;
            case Navegador.PACIENTES -> Accion.PACIENTES_VER;
            case FXML_AGENDA -> Accion.AGENDA_VER;
            case FXML_FICHA -> Accion.FICHA_VER;
            case Navegador.PRESUPUESTOS -> Accion.PRESUPUESTO_VER;
            case Navegador.EJECUCION -> Accion.EJECUCION_VER;
            case FXML_CAJA -> Accion.CAJA_VER;
            case FXML_REPORTES -> Accion.REPORTES_VER;
            case FXML_USUARIOS -> Accion.USUARIO_VER;
            case FXML_CONFIGURACION -> Accion.CONFIG_VER;
            default -> null;
        };
    }

    @FXML
    private void onModuloClick(ActionEvent evento) {
        Button boton = (Button) evento.getSource();
        if (boton == btnInicio) {
            Navegador.ir(Navegador.INICIO);
        } else if (boton == btnSalaEspera) {
            Navegador.ir(FXML_SALA_ESPERA);
        } else if (boton == btnPacientes) {
            Navegador.ir(FXML_PACIENTES);
        } else if (boton == btnAgenda) {
            Navegador.ir(FXML_AGENDA);
        } else if (boton == btnFicha) {
            Navegador.ir(FXML_FICHA);
        } else if (boton == btnPresupuestos) {
            Navegador.ir(Navegador.PRESUPUESTOS);
        } else if (boton == btnEjecucion) {
            Navegador.ir(Navegador.EJECUCION);
        } else if (boton == btnCaja) {
            Navegador.ir(FXML_CAJA);
        } else if (boton == btnReportes) {
            Navegador.ir(FXML_REPORTES);
        } else if (boton == btnUsuarios) {
            Navegador.ir(FXML_USUARIOS);
        } else if (boton == btnConfiguracion) {
            Navegador.ir(FXML_CONFIGURACION);
        }
    }

    private void mostrarAlerta(String mensaje) {
        Alert alerta = new Alert(Alert.AlertType.INFORMATION);
        alerta.setTitle("Dentrix");
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    }

    @FXML
    private void onSalirClick() throws IOException {
        AppContext.get().sesion().cerrar();
        Navegador.limpiar();
        Navegador.reiniciar();
        Parent root = FXMLLoader.load(getClass().getResource(FXML_LOGIN));
        btnInicio.getScene().setRoot(root);
    }
}
