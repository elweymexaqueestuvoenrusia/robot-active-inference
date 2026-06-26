package modelo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Ambiente {

    // Variables de instancia
    private double ancho;
    private double alto;
    private List<Robot> robots;
    private List<Map<String, Double>> obstaculos;
    private List<Map<String, Object>> mensajes;
    private Map<String, List<double[]>> historicoPosiciones;
    private int tiempoActual;

    // Constructor
    public Ambiente(double ancho, double alto) {
        this.ancho = ancho;
        this.alto = alto;
        this.robots = new ArrayList<>();
        this.obstaculos = new ArrayList<>();
        this.mensajes = new ArrayList<>();
        this.historicoPosiciones = new HashMap<>();
        this.tiempoActual = 0;
    }

    // METODO agregar_robot
    public void agregarRobot(Robot robot) {
        robots.add(robot);
        historicoPosiciones.put(robot.getNombre(), new ArrayList<>());
        // Registrar posición inicial
        historicoPosiciones.get(robot.getNombre()).add(new double[]{robot.getPosicionX(), robot.getPosicionY()});
    }

    // METODO agregar_obstaculo
    public void agregarObstaculo(double x, double y, double radio) {
        Map<String, Double> obstaculo = new HashMap<>();
        obstaculo.put("x", x);
        obstaculo.put("y", y);
        obstaculo.put("radio", radio);
        obstaculos.add(obstaculo);
    }

    // METODO obtener_observacion - CORREGIDO: solo devuelve posición (2 elementos)
    public double[] obtenerObservacion(double posicionX, double posicionY) {
        // Solo devolver la posición del robot (2 elementos)
        // Esto coincide con el vector_estado que tiene [posición, velocidad]
        return new double[]{posicionX, posicionY};
    }

    // METODO ejecutar_accion
    public void ejecutarAccion(Robot robot, String accion) {
        // Guardar posición anterior para historial
        historicoPosiciones.get(robot.getNombre()).add(new double[]{robot.getPosicionX(), robot.getPosicionY()});

        // Ejecutar según la acción
        switch (accion) {
            case "avanzar":
                robot.setPosicionX(robot.getPosicionX() + Math.cos(robot.getOrientacion()) * 2.0);
                robot.setPosicionY(robot.getPosicionY() + Math.sin(robot.getOrientacion()) * 2.0);
                robot.setBateria(robot.getBateria() - 0.5);
                break;

            case "girar_izquierda":
                robot.setOrientacion(robot.getOrientacion() - 0.1);
                robot.setBateria(robot.getBateria() - 0.2);
                break;

            case "girar_derecha":
                robot.setOrientacion(robot.getOrientacion() + 0.1);
                robot.setBateria(robot.getBateria() - 0.2);
                break;

            case "acercarse":
                // Calcular dirección al robot más cercano
                double orientacionHaciaOtro = calcularOrientacionHaciaOtroRobot(robot);
                robot.setOrientacion(orientacionHaciaOtro);
                robot.setPosicionX(robot.getPosicionX() + Math.cos(robot.getOrientacion()) * 1.5);
                robot.setPosicionY(robot.getPosicionY() + Math.sin(robot.getOrientacion()) * 1.5);
                robot.setBateria(robot.getBateria() - 0.4);
                break;

            case "alejarse":
                double orientacionAlejarse = calcularOrientacionHaciaOtroRobot(robot) + Math.PI;
                robot.setOrientacion(orientacionAlejarse);
                robot.setPosicionX(robot.getPosicionX() + Math.cos(robot.getOrientacion()) * 1.5);
                robot.setPosicionY(robot.getPosicionY() + Math.sin(robot.getOrientacion()) * 1.5);
                robot.setBateria(robot.getBateria() - 0.4);
                break;

            case "detenerse":
                // No hacer nada
                break;

            default:
                break;
        }

        // Verificar límites del ambiente
        robot.setPosicionX(Math.max(0, Math.min(ancho, robot.getPosicionX())));
        robot.setPosicionY(Math.max(0, Math.min(alto, robot.getPosicionY())));

        // Verificar colisiones con obstáculos
        verificarColisiones(robot);

        // Registrar posición en historial
        historicoPosiciones.get(robot.getNombre()).add(new double[]{robot.getPosicionX(), robot.getPosicionY()});

        // Incrementar tiempo
        tiempoActual++;
    }

    // METODO calcular_orientacion_hacia_otro_robot
    private double calcularOrientacionHaciaOtroRobot(Robot robot) {
        // Encontrar el otro robot
        Robot otroRobot = null;
        for (Robot r : robots) {
            if (r != robot) {
                otroRobot = r;
                break;
            }
        }
        if (otroRobot == null) return 0.0;

        double dx = otroRobot.getPosicionX() - robot.getPosicionX();
        double dy = otroRobot.getPosicionY() - robot.getPosicionY();
        return Math.atan2(dy, dx);
    }

    // METODO verificar_colisiones
    private void verificarColisiones(Robot robot) {
        for (Map<String, Double> obstaculo : obstaculos) {
            double distancia = calcularDistancia(robot.getPosicionX(), robot.getPosicionY(),
                    obstaculo.get("x"), obstaculo.get("y"));
            double radioObstaculo = obstaculo.get("radio");
            if (distancia < radioObstaculo + 2.0) {
                // Rebote simple
                double angulo = Math.atan2(robot.getPosicionY() - obstaculo.get("y"),
                        robot.getPosicionX() - obstaculo.get("x"));
                robot.setPosicionX(robot.getPosicionX() + Math.cos(angulo) * 2.0);
                robot.setPosicionY(robot.getPosicionY() + Math.sin(angulo) * 2.0);
                robot.setOrientacion(angulo);
            }
        }
    }

    // METODO calcular_distancia
    private double calcularDistancia(double x1, double y1, double x2, double y2) {
        return Math.sqrt(Math.pow(x2 - x1, 2) + Math.pow(y2 - y1, 2));
    }

    // METODO enviar_mensaje
    public void enviarMensaje(String destinatario, Map<String, Object> mensaje) {
        Map<String, Object> mensajeCompleto = new HashMap<>();
        mensajeCompleto.put("destinatario", destinatario);
        mensajeCompleto.put("contenido", mensaje);
        mensajeCompleto.put("timestamp", tiempoActual);
        mensajes.add(mensajeCompleto);
    }

    // METODO recibir_mensajes
    public List<Map<String, Object>> recibirMensajes(String robotNombre) {
        List<Map<String, Object>> mensajesParaRobot = new ArrayList<>();
        List<Map<String, Object>> mensajesAEliminar = new ArrayList<>();

        for (Map<String, Object> mensaje : mensajes) {
            if (mensaje.get("destinatario").equals(robotNombre)) {
                mensajesParaRobot.add((Map<String, Object>) mensaje.get("contenido"));
                mensajesAEliminar.add(mensaje);
            }
        }

        mensajes.removeAll(mensajesAEliminar);
        return mensajesParaRobot;
    }

    // METODO obtener_historico_posiciones
    public List<double[]> obtenerHistoricoPosiciones(String nombre) {
        return historicoPosiciones.get(nombre);
    }

    // GETTERS
    public List<Robot> getRobots() {
        return robots;
    }

    public List<Map<String, Double>> getObstaculos() {
        return obstaculos;
    }

    public int getTiempoActual() {
        return tiempoActual;
    }

    public double getAncho() {
        return ancho;
    }

    public double getAlto() {
        return alto;
    }
}
