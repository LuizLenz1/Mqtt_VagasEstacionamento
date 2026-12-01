package com.estacionamento.simulator;

import com.estacionamento.mqtt.MqttConnectionManager;
import com.google.gson.JsonObject;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;

import java.nio.charset.StandardCharsets;
import java.util.Random;
import java.util.Scanner;

public class SensorSimulator {

    private static final String TOPICO_BASE = "estacionamento/vagas/";
    private static final String DEFAULT_BROKER_URL = "tcp://localhost:1883";
    private static final Random RANDOM = new Random();

    // Placas fictícias para simulação quando nenhuma placa é informada
    private static final String[] PLACAS = {
            "ABC-1234", "DEF-5678", "GHI-9012", "JKL-3456",
            "MNO-7890", "PQR-1357", "STU-2468", "VWX-9876",
            "BRA2E19", "RIO4F22", "SAO1C55", "CUR3D77"
    };

    private final MqttClient client;

    public SensorSimulator() throws MqttException {
        MqttConnectionManager manager = MqttConnectionManager.getInstance();
        this.client = manager.connect("sensor-simulator");
    }

    /**
     * Gera uma placa aleatória para simulação.
     */
    public static String gerarPlacaAleatoria() {
        return PLACAS[RANDOM.nextInt(PLACAS.length)];
    }

    public void simularOcupacao(int vagaId) throws MqttException {
        simularOcupacao(vagaId, gerarPlacaAleatoria());
    }

    public void simularOcupacao(int vagaId, String placa) throws MqttException {
        String placaFinal = (placa == null || placa.isBlank()) ? gerarPlacaAleatoria() : placa.trim().toUpperCase();

        JsonObject json = new JsonObject();
        json.addProperty("vagaId", vagaId);
        json.addProperty("ocupada", true);
        json.addProperty("placa", placaFinal);

        System.out.printf("%n[SENSOR - PUBLISHER] Vaga %02d -> OCUPADA (Placa: %s) publicada no tópico %s%d%n",
                vagaId, placaFinal, TOPICO_BASE, vagaId);
        publicar(vagaId, json);
    }

    public void simularLiberacao(int vagaId) throws MqttException {
        JsonObject json = new JsonObject();
        json.addProperty("vagaId", vagaId);
        json.addProperty("ocupada", false);

        System.out.printf("%n[SENSOR - PUBLISHER] Vaga %02d -> LIVRE publicada no tópico %s%d%n",
                vagaId, TOPICO_BASE, vagaId);
        publicar(vagaId, json);
    }

    private void publicar(int vagaId, JsonObject json) throws MqttException {
        String topico = TOPICO_BASE + vagaId;
        MqttMessage message = new MqttMessage(json.toString().getBytes(StandardCharsets.UTF_8));
        message.setQos(1);
        message.setRetained(false);
        client.publish(topico, message);
    }

    public static void main(String[] args) {
        System.out.println("=== SIMULADOR DE SENSORES MQTT (PUBLISHER) ===");
        try {
            MqttConnectionManager.getInstance(DEFAULT_BROKER_URL);
            SensorSimulator simulator = new SensorSimulator();

            try (Scanner scanner = new Scanner(System.in)) {
                boolean executando = true;
                while (executando) {
                    System.out.println("\n1 - Simular ocupação de vaga");
                    System.out.println("2 - Simular liberação de vaga");
                    System.out.println("0 - Sair");
                    System.out.print("Escolha uma opção: ");

                    String opcao = scanner.nextLine().trim();
                    switch (opcao) {
                        case "1" -> {
                            System.out.print("Número da vaga (1 a 5): ");
                            int vagaId = Integer.parseInt(scanner.nextLine().trim());
                            System.out.print("Placa do veículo (Enter para gerar automática): ");
                            String placa = scanner.nextLine();
                            simulator.simularOcupacao(vagaId, placa);
                        }
                        case "2" -> {
                            System.out.print("Número da vaga (1 a 5): ");
                            int vagaId = Integer.parseInt(scanner.nextLine().trim());
                            simulator.simularLiberacao(vagaId);
                        }
                        case "0" -> executando = false;
                        default -> System.out.println("Opção inválida.");
                    }
                }
            }
            MqttConnectionManager.getInstance().disconnect();
        } catch (Exception e) {
            System.err.println("Erro no simulador de sensores: " + e.getMessage());
        }
    }
}
