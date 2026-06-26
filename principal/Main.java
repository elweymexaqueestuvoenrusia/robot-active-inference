package principal;

import modelo.Ambiente;
import controlador.ControladorCentral;
import vista.Visualizador;

public class Main {

    public static void main(String[] args) {
        System.out.println("=== INICIANDO SIMULACIÓN DE ROBOTS CON ACTIVE INFERENCE ===");

        // 1. Crear el ambiente
        Ambiente ambiente = new Ambiente(100.0, 100.0);

        // 2. Agregar obstáculos
        ambiente.agregarObstaculo(40.0, 40.0, 5.0);
        ambiente.agregarObstaculo(60.0, 60.0, 4.0);
        ambiente.agregarObstaculo(30.0, 70.0, 3.0);
        ambiente.agregarObstaculo(70.0, 30.0, 3.5);

        // 3. Crear controlador central
        ControladorCentral controlador = new ControladorCentral(ambiente);
        controlador.inicializar();

        // 4. Crear visualizador
        Visualizador visualizador = new Visualizador(ambiente);

        // 5. Iniciar simulación en un hilo separado
        Thread hiloSimulacion = new Thread(() -> {
            System.out.println("Simulación iniciada...");
            controlador.ejecutarSimulacion();
            System.out.println("Simulación completada. Pasos totales: " + controlador.getPasosTotales());
        });
        hiloSimulacion.start();

        // 6. Actualizar visualización en el hilo principal
        while (hiloSimulacion.isAlive()) {
            visualizador.actualizarPasos(controlador.getPasosTotales());
            visualizador.dibujar();
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }

        // 7. Mostrar resultados finales
        System.out.println("=== RESULTADOS FINALES ===");
        System.out.println("Pasos totales: " + controlador.getPasosTotales());
        System.out.println("Robot 1 - Acciones: " + controlador.getControlador1().getRobot().getHistorialAcciones().size());
        System.out.println("Robot 2 - Acciones: " + controlador.getControlador2().getRobot().getHistorialAcciones().size());

        // Esperar un momento y cerrar
        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        visualizador.cerrar();
        System.exit(0);
    }
}
