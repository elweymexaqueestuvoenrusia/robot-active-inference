package controlador;

import modelo.Robot;
import modelo.Ambiente;
import java.util.ArrayList;
import java.util.List;

public class ControladorCentral {

    // Variables de instancia
    private ControladorRobot1 controlador1;
    private ControladorRobot2 controlador2;
    private Ambiente ambiente;
    private boolean corriendo;
    private int pasosTotales;

    // Constructor
    public ControladorCentral(Ambiente ambiente) {
        this.ambiente = ambiente;
        this.corriendo = true;
        this.pasosTotales = 0;
    }

    // METODO inicializar
    public void inicializar() {
        // Crear robots con orientaciones diferentes
        Robot robot1 = new Robot("Robot1", 20.0, 30.0);
        robot1.setOrientacion(0.5);  // Orientación diferente para Robot1
        
        Robot robot2 = new Robot("Robot2", 70.0, 80.0);
        robot2.setOrientacion(2.0);  // Orientación diferente para Robot2

        // Agregar robots al ambiente
        ambiente.agregarRobot(robot1);
        ambiente.agregarRobot(robot2);

        // Crear controladores
        controlador1 = new ControladorRobot1(robot1, ambiente);
        controlador2 = new ControladorRobot2(robot2, ambiente);
    }

    // METODO ejecutar_paso
    public String[] ejecutarPaso() {
        // Ejecutar un paso de cada robot
        String accion1 = controlador1.ejecutarCiclo();
        String accion2 = controlador2.ejecutarCiclo();

        // Incrementar contador
        pasosTotales++;

        // Verificar condiciones de parada
        if (pasosTotales > 1000) {
            corriendo = false;
        }

        return new String[]{accion1, accion2};
    }

    // METODO ejecutar_simulacion
    public List<String[]> ejecutarSimulacion() {
        List<String[]> historialAcciones = new ArrayList<>();

        while (corriendo) {
            String[] acciones = ejecutarPaso();
            historialAcciones.add(acciones);

            // Esperar 50ms (20 fps)
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }

        return historialAcciones;
    }

    // GETTERS
    public ControladorRobot1 getControlador1() {
        return controlador1;
    }

    public ControladorRobot2 getControlador2() {
        return controlador2;
    }

    public Ambiente getAmbiente() {
        return ambiente;
    }

    public boolean isCorriendo() {
        return corriendo;
    }

    public int getPasosTotales() {
        return pasosTotales;
    }
}
