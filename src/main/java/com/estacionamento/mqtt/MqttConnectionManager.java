package com.estacionamento.mqtt;

import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;

import java.util.HashMap;
import java.util.Map;

public class MqttConnectionManager {

    private static MqttConnectionManager instance;
    private final String brokerUrl;
    private final Map<String, MqttClient> clients = new HashMap<>();

    private MqttConnectionManager(String brokerUrl) {
        this.brokerUrl = brokerUrl;
    }

    public static synchronized MqttConnectionManager getInstance(String brokerUrl) {
        if (instance == null) {
            instance = new MqttConnectionManager(brokerUrl);
        }
        return instance;
    }

    public static synchronized MqttConnectionManager getInstance() {
        if (instance == null) {
            throw new IllegalStateException("MqttConnectionManager ainda não foi inicializado. " +
                    "Chame getInstance(brokerUrl) primeiro.");
        }
        return instance;
    }

    public MqttClient connect(String clientId) throws MqttException {

        MqttClient existingClient = clients.get(clientId);
        if (existingClient != null && existingClient.isConnected()) {
            return existingClient;
        }

        MemoryPersistence persistence = new MemoryPersistence();
        MqttClient client = new MqttClient(brokerUrl, clientId, persistence);

        MqttConnectOptions options = new MqttConnectOptions();
        options.setCleanSession(true);
        options.setAutomaticReconnect(true);
        options.setConnectionTimeout(10);

        System.out.println("[MQTT] Conectando ao broker: " + brokerUrl + " (clientId: " + clientId + ")");
        client.connect(options);
        System.out.println("[MQTT] Conectado com sucesso! ClientId: " + clientId);

        clients.put(clientId, client);
        return client;
    }

    public String getBrokerUrl() {
        return brokerUrl;
    }

    public boolean isConnected(String clientId) {
        MqttClient client = clients.get(clientId);
        return client != null && client.isConnected();
    }

    public void disconnect() {
        for (Map.Entry<String, MqttClient> entry : clients.entrySet()) {
            try {
                if (entry.getValue().isConnected()) {
                    entry.getValue().disconnect();
                    System.out.println("[MQTT] Desconectado: " + entry.getKey());
                }
            } catch (MqttException e) {
                System.err.println("[MQTT] Erro ao desconectar " + entry.getKey() + ": " + e.getMessage());
            }
        }
        clients.clear();
    }
}
