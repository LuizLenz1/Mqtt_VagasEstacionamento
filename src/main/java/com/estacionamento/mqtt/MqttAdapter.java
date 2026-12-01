package com.estacionamento.mqtt;

import com.estacionamento.service.EstacionamentoService;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class MqttAdapter implements MqttCallback {

    private static final String TOPICO_VAGAS = "estacionamento/vagas/#";
    private final EstacionamentoService estacionamentoService;
    private final MqttClient client;
    private volatile CountDownLatch processamentoLatch;

    public MqttAdapter(EstacionamentoService estacionamentoService) throws MqttException {
        this.estacionamentoService = estacionamentoService;

        MqttConnectionManager manager = MqttConnectionManager.getInstance();
        this.client = manager.connect("estacionamento-subscriber");
        this.client.setCallback(this);
    }

    public void iniciarEscuta() throws MqttException {
        client.subscribe(TOPICO_VAGAS, 1);
        System.out.println("[ADAPTER] Subscriber inscrito no tópico: " + TOPICO_VAGAS);
    }

    public void prepararEsperaMensagem() {
        this.processamentoLatch = new CountDownLatch(1);
    }

    public boolean aguardarProcessamento(long timeout, TimeUnit unit) throws InterruptedException {
        CountDownLatch latch = this.processamentoLatch;
        if (latch == null) {
            return true;
        }
        return latch.await(timeout, unit);
    }

    @Override
    public void connectionLost(Throwable cause) {
        System.err.println("[ADAPTER] Conexão MQTT perdida: " + cause.getMessage());
        System.err.println("[ADAPTER] Tentando reconectar automaticamente...");
    }

    @Override
    public void messageArrived(String topic, MqttMessage message) {
        try {
            String payload = new String(message.getPayload(), StandardCharsets.UTF_8);
            System.out.println("[ADAPTER] Mensagem recebida via Mosquitto no tópico '" + topic + "': " + payload);

            // Parse do JSON
            JsonObject json = JsonParser.parseString(payload).getAsJsonObject();
            int vagaId = json.get("vagaId").getAsInt();
            boolean ocupada = json.get("ocupada").getAsBoolean();
            String placa = json.has("placa") && !json.get("placa").isJsonNull()
                    ? json.get("placa").getAsString()
                    : null;

            if (ocupada) {
                estacionamentoService.ocuparVaga(vagaId, placa);
            } else {
                estacionamentoService.liberarVaga(vagaId);
            }
        } catch (Exception e) {
            System.err.println("[ADAPTER] Erro ao processar mensagem: " + e.getMessage());
        } finally {
            CountDownLatch latch = this.processamentoLatch;
            if (latch != null) {
                latch.countDown();
            }
        }
    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken token) {

    }
}
