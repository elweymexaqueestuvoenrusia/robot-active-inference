package controlador;

import modelo.Robot;
import modelo.Ambiente;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ControladorRobot1 {

    // Variables de instancia
    private Robot robot;
    private Ambiente ambiente;
    private int contadorPasos;
    private List<Map<String, Object>> mensajesRecibidos;

    // Constructor
    public ControladorRobot1(Robot robot, Ambiente ambiente) {
        this.robot = robot;
        this.ambiente = ambiente;
        this.contadorPasos = 0;
        this.mensajesRecibidos = new ArrayList<>();
    }

    // METODO ejecutar_ciclo
    public String ejecutarCiclo() {
        // 1. Recibir mensajes de Robot2
        mensajesRecibidos = ambiente.recibirMensajes(robot.getNombre());
        if (!mensajesRecibidos.isEmpty()) {
            for (Map<String, Object> mensaje : mensajesRecibidos) {
                procesarMensajeDeRobot2(mensaje);
            }
        }

        // 2. Obtener observaciones del ambiente
        double[] observacion = ambiente.obtenerObservacion(robot.getPosicionX(), robot.getPosicionY());

        // 3. Actualizar modelo del robot con observación
        robot.actualizarConObservacion(observacion);

        // 4. Predecir próximo estado
        double[] estadoPredicho = robot.predecir();

        // 5. Seleccionar acción basada en predicción
        String accion = robot.seleccionarAccion();

        // 6. Ejecutar acción en el ambiente
        ambiente.ejecutarAccion(robot, accion);

        // 7. Incrementar contador
        contadorPasos++;

        // 8. Verificar si debe comunicarse con Robot 2
        if (contadorPasos % 5 == 0) {
            comunicarConRobot2();
        }

        return accion;
    }

    // METODO procesar_mensaje_de_robot2
    private void procesarMensajeDeRobot2(Map<String, Object> mensaje) {
        // Extraer información de Robot2
        double[] posRobot2 = (double[]) mensaje.get("posicion");
        double[] predRobot2 = (double[]) mensaje.get("prediccion");
        double energiaLibre = (double) mensaje.get("energia_libre");

        // Ajustar el modelo del robot basado en información del otro
        robot.ajustarModeloConInformacionExterna(posRobot2, predRobot2, energiaLibre);

        // Si Robot2 está en dificultades, cambiar comportamiento
        if (energiaLibre > 0.5) {
            robot.setEstado("cooperando");
            robot.planificarAsistencia(posRobot2);
        }
    }

    // METODO comunicar_con_robot2
    private void comunicarConRobot2() {
        Map<String, Object> mensaje = new java.util.HashMap<>();
        mensaje.put("tipo", "estado");
        mensaje.put("robot", "Robot1");
        mensaje.put("posicion", new double[]{robot.getPosicionX(), robot.getPosicionY()});
        mensaje.put("prediccion", robot.getVectorEstado());
        mensaje.put("energia_libre", robot.getEnergiaLibre());
        ambiente.enviarMensaje("Robot2", mensaje);
    }

    // GETTERS
    public Robot getRobot() {
        return robot;
    }

    public int getContadorPasos() {
        return contadorPasos;
    }
}
