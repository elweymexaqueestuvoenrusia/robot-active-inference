package modelo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Arrays;
import java.lang.Math;

public class Robot {

    // Variables de instancia para clase robot
    private String nombre = "RobotX";
    private double posicion_x = 0.0;
    private double posicion_y = 0.0;
    private double orientacion = 0.0;
    private double velocidad = 0.0;
    private double bateria = 100.0;
    private String estado = "inactivo";
    private double energia_libre = 0.0;

    // Modelo corporal interno (world model)
    private Map<String, Object> ModeloInterno = new HashMap<>() {
        {
            put("dimensiones", List.of(1.0, 0.5, 0.3));
            put("centro_masa", List.of(0.0, 0.0, 0.0));
            put("sensores", List.of("camaras", "lidar", "ultrasonido"));
            put("actuadores", List.of("ruedas", "brazo"));
            put("capacidad_bateria", List.of(100.0));
        }
    };

    // Matriz de prediccion de sensores (A) - Relaciona estado con observaciones
    private double[][] matriz_observacion = {{1.0, 0.0}, {0.0, 1.0}};

    // Matriz de transicion de estados (B) - CORREGIDA para permitir movimiento
    private double[][] matriz_transicion = {{1.0, 0.1}, {0.0, 1.0}};

    // Matriz de covarianza de proceso (Q) - Incertidumbre del modelo
    private double[][] covarianza_proceso = {{0.01, 0.0}, {0.0, 0.01}};

    // Matriz de covarianza de observacion (R) - Incertidumbre de sensores
    private double[][] covarianza_observacion = {{0.1, 0.0}, {0.0, 0.1}};

    // Vector de estado actual [posicionX, posicionY]
    private double[] vector_estado = {0.0, 0.0};

    // Matriz de covarianza del estado (P) - Incertidumbre inicial
    private double[][] matriz_covarianza = {{1.0, 0.0}, {0.0, 0.1}};

    // Historial de observaciones y acciones
    private List<String> historialAcciones = new ArrayList<>();
    private List<double[]> historialObservaciones = new ArrayList<>();
    private List<double[]> historialPredicciones = new ArrayList<>();

    // Metodo constructor
    public Robot(String nombre, double posicion_x, double posicion_y) {
        this.nombre = nombre;
        this.posicion_x = posicion_x;
        this.posicion_y = posicion_y;
        this.orientacion = 0.0;
        this.velocidad = 0.0;
        this.bateria = 100.0;
        this.estado = "inactivo";
        this.energia_libre = 0.0;
        this.vector_estado = new double[]{posicion_x, posicion_y};

        // Inicializacion de matrices
        this.matriz_transicion = new double[][]{{1.0, 0.1}, {0.0, 1.0}};
        this.matriz_observacion = new double[][]{{1.0, 0.0}, {0.0, 1.0}};
        this.covarianza_proceso = new double[][]{{0.01, 0.0}, {0.0, 0.01}};
        this.covarianza_observacion = new double[][]{{0.1, 0.0}, {0.0, 0.1}};
        this.matriz_covarianza = new double[][]{{1.0, 0.0}, {0.0, 1.0}};

        // Inicializar historiales vacíos
        this.historialAcciones = new ArrayList<>();
        this.historialObservaciones = new ArrayList<>();
        this.historialPredicciones = new ArrayList<>();

        // Inicializar modelo interno
        this.ModeloInterno = new HashMap<>();
        this.ModeloInterno.put("dimensiones", new double[]{1.0, 0.5, 0.3});
        this.ModeloInterno.put("centro_masa", new double[]{0.0, 0.0, 0.0});
        this.ModeloInterno.put("sensores", List.of("camara", "lidar", "ultrasonido"));
        this.ModeloInterno.put("actuadores", List.of("ruedas", "brazo"));
        this.ModeloInterno.put("capacidad_bateria", 100.0);
    }

    // MÉTODO PREDECIR - Predictive Coding
    public double[] predecir() {
        // 1. Predicción del estado: x = B * x
        vector_estado = multiplicarMatrizVector(matriz_transicion, vector_estado);

        // 2. Predicción de la covarianza: P = B * P * B^T + Q
        double[][] B_P = multiplicarMatrices(matriz_transicion, matriz_covarianza);
        double[][] B_P_BT = multiplicarMatricesYTranspuesta(B_P, matriz_transicion);
        matriz_covarianza = sumarMatrices(B_P_BT, covarianza_proceso);

        // 3. Guardar predicción en historial
        historialPredicciones.add(vector_estado.clone());

        return vector_estado;
    }

    // MÉTODO ACTUALIZAR CON OBSERVACIÓN - Active Inference
    public double[] actualizarConObservacion(double[] observacion) {
        // 1. Calcular innovacion (diferencia entre observacion y prediccion)
        double[] innovacion = restarVectores(observacion, vector_estado);

        // 2. Calcular ganancia de Kalman
        // S = R + H * P * H^T
        double[][] S = sumarMatrices(covarianza_observacion, 
                multiplicarMatricesYTranspuesta(matriz_observacion, matriz_covarianza));

        // K = P * H^T * S^(-1)
        double[][] gananciaKalman = multiplicarMatrices(
                multiplicarMatrices(matriz_covarianza, transponer(matriz_observacion)),
                invertirMatriz(S));

        // 3. Actualizar estado: x = x + K * innovacion
        double[] correccion = multiplicarMatrizVector(gananciaKalman, innovacion);
        vector_estado = sumarVectores(vector_estado, correccion);

        // 4. Actualizar covarianza: P = (I - K*H) * P
        double[][] KH = multiplicarMatrices(gananciaKalman, matriz_observacion);
        double[][] I = matrizIdentidad(KH.length);
        matriz_covarianza = multiplicarMatrices(restarMatrices(I, KH), matriz_covarianza);

        // 5. Actualizar modelo interno basado en error
        double error = calcularError(innovacion);
        ajustarModeloInterno(error);

        // 6. Guardar observacion en historial
        historialObservaciones.add(observacion);

        // 7. Calcular energia libre (free energy)
        double energiaLibre = calcularEnergiaLibre(innovacion, observacion);
        this.energia_libre = energiaLibre;

        return vector_estado;
    }

    // MÉTODO SELECCIONAR ACCIÓN - Active Inference
    public String seleccionarAccion() {
        // 1. Generar acciones posibles
        String[] accionesPosibles = {"avanzar", "girar_izquierda", "girar_derecha", "detenerse"};

        // 2. Para cada accion, predecir el estado resultante
        Map<String, Double> tablaValores = new HashMap<>();

        for (String accion : accionesPosibles) {
            double[] estadoPredicho = simularAccion(accion);

            // Calcular la energia esperada
            double energiaEsperada = calcularEnergiaLibreEsperada(estadoPredicho);

            // Calcular la sorpresa
            double sorpresa = calcularSorpresa(estadoPredicho);

            // Calcular el valor de la accion (accion esperada)
            double valorAccion = sorpresa + energiaEsperada;

            tablaValores.put(accion, valorAccion);
        }

        // 3. Seleccionar la accion con menor valor (minimizar energia libre)
        String mejorAccion = obtenerMenorValor(tablaValores);

        // 4. Guardar accion en historial
        historialAcciones.add(mejorAccion);

        // 5. Ejecutar la accion
        ejecutarAccion(mejorAccion);

        return mejorAccion;
    }

    // MÉTODO SELECCIONAR ACCIÓN COOPERATIVA
    public String seleccionarAccionCooperativa(double[] estadoOtroRobot) {
        // Similar a seleccionar_accion pero considera la posicion del otro robot
        String[] accionesPosibles = {"avanzar", "girar_izquierda", "girar_derecha", 
                                      "acercarse", "alejarse", "detenerse"};

        // Calcular distancia al otro robot
        double distancia = calcularDistancia(this.posicion_x, this.posicion_y, 
                estadoOtroRobot[0], estadoOtroRobot[1]);

        Map<String, Double> tablaValores = new HashMap<>();

        for (String accion : accionesPosibles) {
            double[] estadoPredicho = simularAccion(accion);

            double nuevaDistancia = calcularDistancia(estadoPredicho[0], estadoPredicho[1],
                    estadoOtroRobot[0], estadoOtroRobot[1]);

            // Valor cooperativo: minimizar distancia y energía libre
            double valorCooperativo = (nuevaDistancia / 100.0) + calcularEnergiaLibreEsperada(estadoPredicho);

            tablaValores.put(accion, valorCooperativo);
        }

        String mejorAccion = obtenerMenorValor(tablaValores);
        historialAcciones.add(mejorAccion);
        ejecutarAccion(mejorAccion);

        return mejorAccion;
    }

    // MÉTODO PARA AJUSTAR MODELO CON INFORMACIÓN EXTERNA
    public void ajustarModeloConInformacionExterna(double[] posOtroRobot, double[] predOtroRobot, double energiaLibreOtro) {
        // Ajustar el vector de estado basado en información del otro robot
        double[] influencia = new double[vector_estado.length];
        for (int i = 0; i < vector_estado.length; i++) {
            influencia[i] = (posOtroRobot[i] - vector_estado[i]) * 0.1;
        }
        vector_estado = sumarVectores(vector_estado, influencia);
        
        // Ajustar energía libre considerando la del otro robot
        this.energia_libre = (this.energia_libre + energiaLibreOtro) / 2.0;
    }

    // MÉTODO PARA PLANIFICAR ASISTENCIA
    public void planificarAsistencia(double[] posOtroRobot) {
        this.estado = "asistiendo";
        // Calcular dirección hacia el otro robot
        double dx = posOtroRobot[0] - this.posicion_x;
        double dy = posOtroRobot[1] - this.posicion_y;
        this.orientacion = Math.atan2(dy, dx);
    }

    // ============ MÉTODOS AUXILIARES ============

    private double[] multiplicarMatrizVector(double[][] matriz, double[] vector) {
        int filas = matriz.length;
        int columnas = matriz[0].length;
        double[] resultado = new double[filas];

        for (int i = 0; i < filas; i++) {
            resultado[i] = 0.0;
            for (int j = 0; j < columnas; j++) {
                resultado[i] += matriz[i][j] * vector[j];
            }
        }
        return resultado;
    }

    private double[][] multiplicarMatrices(double[][] A, double[][] B) {
        int filasA = A.length;
        int columnasA = A[0].length;
        int columnasB = B[0].length;
        double[][] resultado = new double[filasA][columnasB];

        for (int i = 0; i < filasA; i++) {
            for (int j = 0; j < columnasB; j++) {
                resultado[i][j] = 0.0;
                for (int k = 0; k < columnasA; k++) {
                    resultado[i][j] += A[i][k] * B[k][j];
                }
            }
        }
        return resultado;
    }

    private double[][] transponer(double[][] matriz) {
        int filas = matriz.length;
        int columnas = matriz[0].length;
        double[][] resultado = new double[columnas][filas];

        for (int i = 0; i < filas; i++) {
            for (int j = 0; j < columnas; j++) {
                resultado[j][i] = matriz[i][j];
            }
        }
        return resultado;
    }

    private double[][] sumarMatrices(double[][] A, double[][] B) {
        int filas = A.length;
        int columnas = A[0].length;
        double[][] resultado = new double[filas][columnas];

        for (int i = 0; i < filas; i++) {
            for (int j = 0; j < columnas; j++) {
                resultado[i][j] = A[i][j] + B[i][j];
            }
        }
        return resultado;
    }

    private double[] restarVectores(double[] a, double[] b) {
        double[] resultado = new double[a.length];
        for (int i = 0; i < a.length; i++) {
            resultado[i] = a[i] - b[i];
        }
        return resultado;
    }

    private double[] sumarVectores(double[] a, double[] b) {
        double[] resultado = new double[a.length];
        for (int i = 0; i < a.length; i++) {
            resultado[i] = a[i] + b[i];
        }
        return resultado;
    }

    private double[][] multiplicarMatricesYTranspuesta(double[][] A, double[][] B) {
        double[][] BT = transponer(B);
        return multiplicarMatrices(A, BT);
    }

    private double[][] invertirMatriz(double[][] matriz) {
        double a = matriz[0][0];
        double b = matriz[0][1];
        double c = matriz[1][0];
        double d = matriz[1][1];
        double det = a * d - b * c;
        return new double[][]{{d / det, -b / det}, {-c / det, a / det}};
    }

    private double[][] matrizIdentidad(int tamaño) {
        double[][] I = new double[tamaño][tamaño];
        for (int i = 0; i < tamaño; i++) {
            I[i][i] = 1.0;
        }
        return I;
    }

    private double[][] restarMatrices(double[][] A, double[][] B) {
        int filas = A.length;
        int columnas = A[0].length;
        double[][] resultado = new double[filas][columnas];
        for (int i = 0; i < filas; i++) {
            for (int j = 0; j < columnas; j++) {
                resultado[i][j] = A[i][j] - B[i][j];
            }
        }
        return resultado;
    }

    private double calcularError(double[] innovacion) {
        double error = 0.0;
        for (double v : innovacion) {
            error += v * v;
        }
        return Math.sqrt(error);
    }

    private void ajustarModeloInterno(double error) {
        this.energia_libre = error;
    }

    private double calcularEnergiaLibre(double[] innovacion, double[] observacion) {
        double energia = 0.0;
        for (double v : innovacion) {
            energia += v * v;
        }
        return Math.sqrt(energia) / (observacion.length + 1);
    }

    // MÉTODO SIMULAR ACCIÓN - CORREGIDO para usar orientación
    private double[] simularAccion(String accion) {
        double[] estadoActual = vector_estado.clone();
        double[] nuevoEstado = new double[2];

        switch (accion) {
            case "avanzar":
                nuevoEstado[0] = estadoActual[0] + Math.cos(orientacion) * 2.0;
                nuevoEstado[1] = estadoActual[1] + Math.sin(orientacion) * 2.0;
                break;
            case "girar_izquierda":
                nuevoEstado[0] = estadoActual[0];
                nuevoEstado[1] = estadoActual[1];
                break;
            case "girar_derecha":
                nuevoEstado[0] = estadoActual[0];
                nuevoEstado[1] = estadoActual[1];
                break;
            case "detenerse":
                nuevoEstado[0] = estadoActual[0];
                nuevoEstado[1] = estadoActual[1];
                break;
            case "acercarse":
                nuevoEstado[0] = estadoActual[0] + Math.cos(orientacion) * 1.5;
                nuevoEstado[1] = estadoActual[1] + Math.sin(orientacion) * 1.5;
                break;
            case "alejarse":
                nuevoEstado[0] = estadoActual[0] - Math.cos(orientacion) * 1.5;
                nuevoEstado[1] = estadoActual[1] - Math.sin(orientacion) * 1.5;
                break;
            default:
                nuevoEstado[0] = estadoActual[0];
                nuevoEstado[1] = estadoActual[1];
        }
        return nuevoEstado;
    }

    private double calcularEnergiaLibreEsperada(double[] estado) {
        double energia = 0.0;
        for (double v : estado) {
            energia += v * v;
        }
        return Math.sqrt(energia) / (estado.length + 1);
    }

    private double calcularSorpresa(double[] estado) {
        double sorpresa = 0.0;
        for (double v : estado) {
            sorpresa += Math.abs(v);
        }
        return sorpresa / estado.length;
    }

    private String obtenerMenorValor(Map<String, Double> tabla) {
        String mejorAccion = null;
        double menorValor = Double.MAX_VALUE;

        for (Map.Entry<String, Double> entrada : tabla.entrySet()) {
            if (entrada.getValue() < menorValor) {
                menorValor = entrada.getValue();
                mejorAccion = entrada.getKey();
            }
        }
        return mejorAccion;
    }

    private double calcularDistancia(double x1, double y1, double x2, double y2) {
        return Math.sqrt(Math.pow(x2 - x1, 2) + Math.pow(y2 - y1, 2));
    }

    // MÉTODO EJECUTAR ACCIÓN - CORREGIDO con actualización de vector_estado
    private void ejecutarAccion(String accion) {
        switch (accion) {
            case "avanzar":
                this.posicion_x += Math.cos(orientacion) * 2.0;
                this.posicion_y += Math.sin(orientacion) * 2.0;
                this.velocidad = 0.1;
                this.bateria -= 0.5;
                break;
            case "girar_izquierda":
                this.orientacion -= 0.1;
                this.bateria -= 0.2;
                break;
            case "girar_derecha":
                this.orientacion += 0.1;
                this.bateria -= 0.2;
                break;
            case "detenerse":
                this.velocidad = 0.0;
                break;
            case "acercarse":
                this.posicion_x += Math.cos(orientacion) * 1.5;
                this.posicion_y += Math.sin(orientacion) * 1.5;
                this.velocidad = 0.1;
                this.bateria -= 0.4;
                break;
            case "alejarse":
                this.posicion_x -= Math.cos(orientacion) * 1.5;
                this.posicion_y -= Math.sin(orientacion) * 1.5;
                this.velocidad = -0.1;
                this.bateria -= 0.4;
                break;
            default:
                break;
        }
        this.estado = "activo";
        
        // ACTUALIZAR VECTOR_ESTADO con la nueva posición (CORRECCIÓN CLAVE)
        vector_estado[0] = this.posicion_x;
        vector_estado[1] = this.posicion_y;
    }

    // ============ GETTERS Y SETTERS ============

    public String getNombre() {
        return nombre;
    }

    public double getPosicionX() {
        return posicion_x;
    }

    public double getPosicionY() {
        return posicion_y;
    }

    public double getOrientacion() {
        return orientacion;
    }

    public double getBateria() {
        return bateria;
    }

    public String getEstado() {
        return estado;
    }

    public double getEnergiaLibre() {
        return energia_libre;
    }

    public double[] getVectorEstado() {
        return vector_estado;
    }

    public List<String> getHistorialAcciones() {
        return historialAcciones;
    }

    public List<double[]> getHistorialObservaciones() {
        return historialObservaciones;
    }

    public void setPosicionX(double posicion_x) {
        this.posicion_x = posicion_x;
    }

    public void setPosicionY(double posicion_y) {
        this.posicion_y = posicion_y;
    }

    public void setOrientacion(double orientacion) {
        this.orientacion = orientacion;
    }

    public void setBateria(double bateria) {
        this.bateria = bateria;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }
}
