package com.estacionamento;

import com.estacionamento.model.Vaga;
import com.estacionamento.mqtt.MqttAdapter;
import com.estacionamento.mqtt.MqttConnectionManager;
import com.estacionamento.observer.LogObserver;
import com.estacionamento.observer.PainelObserver;
import com.estacionamento.service.EstacionamentoService;
import com.estacionamento.simulator.SensorSimulator;
import org.eclipse.paho.client.mqttv3.MqttException;

import java.util.Scanner;
import java.util.concurrent.TimeUnit;

public class Main {

    private static final String BROKER_URL = "tcp://localhost:1883";

    public static void main(String[] args) {
        System.out.println("========================================================");
        System.out.println("   SISTEMA DE MONITORAMENTO DE ESTACIONAMENTO (MQTT)    ");
        System.out.println("   Broker: Eclipse Mosquitto (Docker)                   ");
        System.out.println("========================================================\n");

        try {
            // 1. SINGLETON — Inicializa o gerenciador de conexão MQTT
            MqttConnectionManager.getInstance(BROKER_URL);

            // 2. BUILDER — Constrói as 5 vagas do estacionamento
            EstacionamentoService service = criarEstacionamentoInicial();

            // 3. OBSERVER — Registra os observers para reagir às alterações das vagas
            service.adicionarObserver(new PainelObserver());
            service.adicionarObserver(new LogObserver());

            // 4. ADAPTER (Subscriber) — Escuta o broker Mosquitto e adapta mensagens para o
            // serviço
            MqttAdapter adapter = new MqttAdapter(service);
            adapter.iniciarEscuta();

            // 5. PUBLISHER — Inicializa o simulador de sensores conectado ao Mosquitto
            SensorSimulator simulator = new SensorSimulator();

            // Modo demonstração automática opcional via argumento --demo
            if (args.length > 0 && "--demo".equalsIgnoreCase(args[0])) {
                executarDemonstracaoAutomatica(service, adapter, simulator);
            } else {
                executarMenuInterativo(service, adapter, simulator);
            }

        } catch (MqttException e) {
            System.err.println("\n[ERRO MQTT] Não foi possível conectar ao broker em " + BROKER_URL);
            System.err.println("Verifique se o container Docker do Mosquitto está em execução:");
            System.err.println("  docker compose up -d");
            System.err.println("Detalhes: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("Erro inesperado na execução: " + e.getMessage());
            e.printStackTrace();
        } finally {
            try {
                MqttConnectionManager.getInstance().disconnect();
            } catch (IllegalStateException ignored) {

            }
        }
    }

    private static EstacionamentoService criarEstacionamentoInicial() {
        EstacionamentoService service = new EstacionamentoService();

        service.registrarVaga(new Vaga.Builder(1).setor("A").build());
        service.registrarVaga(new Vaga.Builder(2).setor("A").build());
        service.registrarVaga(new Vaga.Builder(3).setor("B").build());
        service.registrarVaga(new Vaga.Builder(4).setor("B").build());
        service.registrarVaga(new Vaga.Builder(5).setor("C").build());

        return service;
    }

    private static void executarMenuInterativo(
            EstacionamentoService service,
            MqttAdapter adapter,
            SensorSimulator simulator) throws Exception {

        try (Scanner scanner = new Scanner(System.in)) {
            boolean executando = true;

            while (executando) {
                service.exibirResumoVagas();

                System.out.println("\n1 - Ocupar vaga");
                System.out.println("2 - Liberar vaga");
                System.out.println("3 - Consultar estacionamento");
                System.out.println("0 - Sair");
                System.out.print("Escolha uma opção: ");

                if (!scanner.hasNextLine()) {
                    break;
                }
                String opcao = scanner.nextLine().trim();

                switch (opcao) {
                    case "1" -> {
                        Integer vagaId = lerNumeroVaga(scanner, service);
                        if (vagaId != null) {
                            System.out.print("Informe a placa do veículo (ou Enter para gerar automática): ");
                            String placa = scanner.hasNextLine() ? scanner.nextLine() : "";

                            adapter.prepararEsperaMensagem();
                            simulator.simularOcupacao(vagaId, placa);
                            aguardarEntregaBroker(adapter);
                        }
                    }
                    case "2" -> {
                        Integer vagaId = lerNumeroVaga(scanner, service);
                        if (vagaId != null) {
                            adapter.prepararEsperaMensagem();
                            simulator.simularLiberacao(vagaId);
                            aguardarEntregaBroker(adapter);
                        }
                    }
                    case "3" -> service.exibirStatus();
                    case "0" -> {
                        System.out.println("\nEncerrando o sistema de estacionamento...");
                        executando = false;
                    }
                    default -> System.out.println("\n[AVISO] Opção inválida! Escolha 1, 2, 3 ou 0.");
                }
            }
        }
    }

    private static Integer lerNumeroVaga(Scanner scanner, EstacionamentoService service) {
        System.out.printf("Informe o número da vaga (1 a %d): ", service.getTotalVagas());
        if (!scanner.hasNextLine()) {
            return null;
        }
        String entrada = scanner.nextLine().trim();
        try {
            int vagaId = Integer.parseInt(entrada);
            if (!service.existeVaga(vagaId)) {
                System.out.printf("[AVISO] Vaga %d não existe. Escolha entre 1 e %d.%n",
                        vagaId, service.getTotalVagas());
                return null;
            }
            return vagaId;
        } catch (NumberFormatException e) {
            System.out.println("[AVISO] Número de vaga inválido! Digite apenas números.");
            return null;
        }
    }

    private static void aguardarEntregaBroker(MqttAdapter adapter) throws InterruptedException {
        boolean processada = adapter.aguardarProcessamento(3, TimeUnit.SECONDS);
        if (!processada) {
            System.out.println("[AVISO] Tempo esgotado aguardando confirmação do broker MQTT.");
        }
    }

    private static void executarDemonstracaoAutomatica(
            EstacionamentoService service,
            MqttAdapter adapter,
            SensorSimulator simulator) throws Exception {

        service.exibirResumoVagas();

        System.out.println("\n--- [DEMO] Ocupando Vaga 01 e Vaga 04 via MQTT ---");
        adapter.prepararEsperaMensagem();
        simulator.simularOcupacao(1, "ABC-1234");
        aguardarEntregaBroker(adapter);

        adapter.prepararEsperaMensagem();
        simulator.simularOcupacao(4, "XYZ-9876");
        aguardarEntregaBroker(adapter);

        service.exibirStatus();

        System.out.println("--- [DEMO] Liberando Vaga 01 via MQTT ---");
        adapter.prepararEsperaMensagem();
        simulator.simularLiberacao(1);
        aguardarEntregaBroker(adapter);

        service.exibirResumoVagas();
    }
}
