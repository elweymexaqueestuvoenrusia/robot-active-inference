package controlador;

import modelo.Robot;
import modelo.Ambiente;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ControladorRobot2 {

    // Variables de instancia
    private Robot robot;
    private Ambiente ambiente;
    private List<Map<String, Object>> mensajesRecibidos;
    private int contadorPasos;

    // Constructor
    public ControladorRobot2(Robot robot, Ambiente ambiente) {
        this.robot = robot;
        this.ambiente = ambiente;
        this.mensajesRecibidos = new ArrayList<>();
        this.contadorPasos = 0;
    }

    // METODO ejecutar_ciclo
    public String ejecutarCiclo() {
        // 1. Obtener observaciones del ambiente
        double[] observacion = ambiente.obtenerObservacion(robot.getPosicionX(), robot.getPosicionY());

        // 2. Actualizar modelo del robot con observación
        robot.actualizarConObservacion(observacion);

        // 3. Si hay mensajes de Robot1, procesarlos
        mensajesRecibidos = ambiente.recibirMensajes(robot.getNombre());
        if (!mensajesRecibidos.isEmpty()) {
            for (Map<String, Object> mensaje : mensajesRecibidos) {
                procesarMensajeDeRobot1(mensaje);
            }
            mensajesRecibidos.clear();
        }

        // 4. Predecir próximo estado (con influencia de Robot1)
        double[] estadoPredicho = robot.predecir();

        // 5. Seleccionar acción cooperativa
        // Obtener posición del Robot1 del ambiente
        double[] posRobot1 = obtenerPosicionRobot1();
        String accion = robot.seleccionarAccionCooperativa(posRobot1);

        // 6. Ejecutar acción
        ambiente.ejecutarAccion(robot, accion);

        // 7. Incrementar contador
        contadorPasos++;

        // 8. Comunicar con Robot1 cada 7 pasos
        if (contadorPasos % 7 == 0) {
            comunicarConRobot1();
        }

        return accion;
    }

    // METODO obtener_posicion_robot1
    private double[] obtenerPosicionRobot1() {
        for (Robot r : ambiente.getRobots()) {
            if (r != robot) {
                return new double[]{r.getPosicionX(), r.getPosicionY()};
            }
        }
        return new double[]{0.0, 0.0};
    }

    // METODO procesar_mensaje_de_robot1
    private void procesarMensajeDeRobot1(Map<String, Object> mensaje) {
        // Extraer información de Robot1
        double[] posRobot1 = (double[]) mensaje.get("posicion");
        double[] predRobot1 = (double[]) mensaje.get("prediccion");
        double energiaLibre = (double) mensaje.get("energia_libre");

        // Ajustar el modelo del robot basado en información del otro
        robot.ajustarModeloConInformacionExterna(posRobot1, predRobot1, energiaLibre);

        // Si Robot1 está en dificultades, cambiar comportamiento
        if (energiaLibre > 0.5) {
            robot.setEstado("asistiendo");
            // Generar acción de asistencia
            robot.planificarAsistencia(posRobot1);
        }
    }

    // METODO comunicar_con_robot1
    private void comunicarConRobot1() {
        Map<String, Object> mensaje = new java.util.HashMap<>();
        mensaje.put("tipo", "estado");
        mensaje.put("robot", "Robot2");
        mensaje.put("posicion", new double[]{robot.getPosicionX(), robot.getPosicionY()});
        mensaje.put("prediccion", robot.getVectorEstado());
        mensaje.put("energia_libre", robot.getEnergiaLibre());
        ambiente.enviarMensaje("Robot1", mensaje);
    }

    // GETTERS
    public Robot getRobot() {
        return robot;
    }

    public int getContadorPasos() {
        return contadorPasos;
    }
}
