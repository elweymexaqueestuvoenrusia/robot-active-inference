package vista;

import modelo.Ambiente;
import modelo.Robot;
import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.Map;

public class Visualizador {

    // Variables de instancia
    private Ambiente ambiente;
    private JFrame ventana;
    private PanelDibujo panelDibujo;
    private int anchoVentana = 800;
    private int altoVentana = 600;
    private int pasosTotales = 0;

    // Constructor
    public Visualizador(Ambiente ambiente) {
        this.ambiente = ambiente;
        this.ventana = new JFrame("Simulación de Robots con Active Inference");
        this.ventana.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        this.ventana.setSize(anchoVentana, altoVentana);
        this.ventana.setResizable(false);

        this.panelDibujo = new PanelDibujo();
        this.ventana.add(panelDibujo);
        this.ventana.setVisible(true);
    }

    // Clase interna para el panel de dibujo
    private class PanelDibujo extends JPanel {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2d = (Graphics2D) g;

            // Dibujar fondo
            g2d.setColor(Color.WHITE);
            g2d.fillRect(0, 0, anchoVentana, altoVentana);

            // Dibujar grid
            g2d.setColor(new Color(230, 230, 230));
            for (int i = 0; i < anchoVentana; i += 40) {
                g2d.drawLine(i, 0, i, altoVentana);
            }
            for (int i = 0; i < altoVentana; i += 40) {
                g2d.drawLine(0, i, anchoVentana, i);
            }

            // Dibujar obstáculos
            for (Map<String, Double> obstaculo : ambiente.getObstaculos()) {
                double x = obstaculo.get("x") * 8;  // Escala 8x
                double y = obstaculo.get("y") * 8;
                double radio = obstaculo.get("radio") * 8;

                g2d.setColor(Color.GRAY);
                g2d.fillOval((int)(x - radio), (int)(y - radio), (int)(radio * 2), (int)(radio * 2));
                g2d.setColor(Color.BLACK);
                g2d.drawOval((int)(x - radio), (int)(y - radio), (int)(radio * 2), (int)(radio * 2));
                g2d.drawString("O", (int)x - 4, (int)y + 4);
            }

            // Dibujar robots y sus trayectorias
            for (Robot robot : ambiente.getRobots()) {
                // Dibujar trayectoria
                List<double[]> historico = ambiente.obtenerHistoricoPosiciones(robot.getNombre());
                if (historico != null && historico.size() > 1) {
                    g2d.setColor(new Color(200, 200, 200));
                    for (int i = 1; i < historico.size(); i++) {
                        double[] p1 = historico.get(i - 1);
                        double[] p2 = historico.get(i);
                        g2d.drawLine((int)(p1[0] * 8), (int)(p1[1] * 8),
                                (int)(p2[0] * 8), (int)(p2[1] * 8));
                    }
                }

                // Dibujar robot como círculo
                double x = robot.getPosicionX() * 8;
                double y = robot.getPosicionY() * 8;

                if (robot.getNombre().equals("Robot1")) {
                    g2d.setColor(Color.BLUE);
                } else {
                    g2d.setColor(Color.GREEN);
                }
                g2d.fillOval((int)x - 5, (int)y - 5, 10, 10);
                g2d.setColor(Color.BLACK);
                g2d.drawOval((int)x - 5, (int)y - 5, 10, 10);

                // Dibujar orientación (flecha)
                double angulo = robot.getOrientacion();
                int longitud = 10;
                int finX = (int)(x + Math.cos(angulo) * longitud);
                int finY = (int)(y + Math.sin(angulo) * longitud);
                g2d.setColor(Color.RED);
                g2d.drawLine((int)x, (int)y, finX, finY);
                // Punta de flecha
                int puntaX = (int)(finX - Math.cos(angulo - 0.5) * 4);
                int puntaY = (int)(finY - Math.sin(angulo - 0.5) * 4);
                g2d.drawLine(finX, finY, puntaX, puntaY);
                puntaX = (int)(finX - Math.cos(angulo + 0.5) * 4);
                puntaY = (int)(finY - Math.sin(angulo + 0.5) * 4);
                g2d.drawLine(finX, finY, puntaX, puntaY);

                // Dibujar nombre del robot
                g2d.setColor(Color.BLACK);
                g2d.drawString(robot.getNombre(), (int)x - 15, (int)y - 10);

                // Dibujar estado
                g2d.drawString("Estado: " + robot.getEstado(), (int)x - 20, (int)y + 20);

                // Dibujar nivel de batería (barra)
                double bateria = robot.getBateria() / 100.0;
                g2d.setColor(Color.GRAY);
                g2d.fillRect((int)x - 15, (int)y + 30, 30, 5);
                if (bateria > 0.3) {
                    g2d.setColor(Color.GREEN);
                } else {
                    g2d.setColor(Color.RED);
                }
                g2d.fillRect((int)x - 15, (int)y + 30, (int)(30 * bateria), 5);

                // Dibujar energía libre
                g2d.setColor(Color.BLACK);
                g2d.drawString("EL: " + String.format("%.2f", robot.getEnergiaLibre()),
                        (int)x - 20, (int)y + 50);
            }

            // Dibujar leyenda
            g2d.setColor(Color.BLACK);
            g2d.drawString("LEYENDA:", 10, 20);
            g2d.drawString("Robot 1 (Azul)", 10, 40);
            g2d.drawString("Robot 2 (Verde)", 10, 55);
            g2d.drawString("Obstáculo (Gris)", 10, 70);
            g2d.drawString("Trayectoria (Gris claro)", 10, 85);
            g2d.drawString("Flecha = Orientación", 10, 100);
            g2d.drawString("Barra = Batería", 10, 115);
            g2d.drawString("EL = Energía Libre", 10, 130);
            g2d.drawString("Pasos: " + pasosTotales, 10, altoVentana - 20);
        }
    }

    // METODO dibujar
    public void dibujar() {
        panelDibujo.repaint();
    }

    // METODO actualizar_pasos
    public void actualizarPasos(int pasos) {
        this.pasosTotales = pasos;
    }

    // METODO ejecutar
    public void ejecutar() {
        // Bucle principal de visualización
        while (ventana.isVisible()) {
            dibujar();
            try {
                Thread.sleep(50); // 20 fps
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }

    // METODO cerrar
    public void cerrar() {
        ventana.dispose();
    }
}
