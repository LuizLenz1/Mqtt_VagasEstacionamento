# Sistema de Monitoramento de Estacionamento com MQTT

**Nome completo:** Luiz Gustavo Ploner Lenzi  
**Matrícula:** 202410004663

---

## Descrição

Sistema de monitoramento de vagas de estacionamento integrado ao broker **MQTT Eclipse Mosquitto** via **Docker**.

O sistema é dividido em três partes integradas:
1. **Simulador de sensores (Publisher):** parte Java (`SensorSimulator`) onde o usuário escolhe uma vaga pelo terminal e publica mensagens MQTT informando ocupação ou liberação.
2. **Broker MQTT (Mosquitto em Docker):** intermediário (`eclipse-mosquitto:2`) que recebe as mensagens publicadas pelos sensores e as encaminha aos inscritos no tópico `estacionamento/vagas/#`.
3. **Sistema de estacionamento (Subscriber):** parte Java (`MqttAdapter` + `EstacionamentoService`) que recebe as mensagens do broker, atualiza o estado das vagas e notifica os observers (`PainelObserver` e `LogObserver`).

## Tecnologias

- **Java 17+**
- **Maven / Maven Wrapper (`mvnw.cmd`)**
- **Eclipse Paho MQTT Client** (`org.eclipse.paho.client.mqttv3`)
- **Eclipse Mosquitto 2** (`eclipse-mosquitto:2` via Docker)
- **Gson** (serialização/deserialização JSON)
- **Docker & Docker Compose**

## Design Patterns Utilizados

| Padrão | Tipo | Classe | Descrição |
|---|---|---|---|
| **Singleton** | Criacional | `MqttConnectionManager` | Centraliza e garante instância única do gerenciador de conexão MQTT |
| **Builder** | Criacional | `Vaga.Builder` | Construção fluente de objetos `Vaga` |
| **Adapter** | Estrutural | `MqttAdapter` | Adapta mensagens JSON recebidas do MQTT para chamadas ao `EstacionamentoService` |
| **Observer** | Comportamental | `VagaObserver` (`PainelObserver`, `LogObserver`) | Notifica componentes automaticamente quando uma vaga muda de estado |

## Pré-requisitos

- Java 17+
- Docker e Docker Compose

## Como Executar

### 1. Subir o broker MQTT (Mosquitto no Docker)

```bash
docker compose up -d
```

Para conferir os logs do broker Mosquitto em tempo real:

```bash
docker compose logs -f mosquitto
```

### 2. Compilar e gerar o JAR executável

No Windows (usando o Maven Wrapper incluso no projeto):

```powershell
.\mvnw.cmd clean package
```

### 3. Executar a aplicação interativa

```powershell
java -jar target/estacionamento-mqtt-1.0-SNAPSHOT.jar
```

Ao iniciar, o menu interativo será exibido:

```text
===== ESTACIONAMENTO =====

Vaga 01: LIVRE
Vaga 02: LIVRE
Vaga 03: LIVRE
Vaga 04: LIVRE
Vaga 05: LIVRE

Livres: 5 | Ocupadas: 0 | Total: 5

1 - Ocupar vaga
2 - Liberar vaga
3 - Consultar estacionamento
0 - Sair
Escolha uma opção:
```

> **Modo demonstração automática (opcional):**
> `java -jar target/estacionamento-mqtt-1.0-SNAPSHOT.jar --demo`

### 4. (Opcional) Testar enviando mensagens diretamente pelo broker Mosquitto

Com o sistema rodando, você também pode simular um sensor externo publicando direto no container Docker do Mosquitto:

```bash
docker exec mosquitto-estacionamento mosquitto_pub -t "estacionamento/vagas/2" -m '{"vagaId":2,"ocupada":true,"placa":"XYZ-0001"}'
```

Ou executar apenas o simulador em um segundo terminal:

```powershell
.\mvnw.cmd exec:java "-Dexec.mainClass=com.estacionamento.simulator.SensorSimulator"
```

### 5. Parar o broker Docker

```bash
docker compose down
```

## Estrutura do Projeto

```
estacionamento-mqtt/
├── pom.xml
├── mvnw / mvnw.cmd
├── README.md
├── docker-compose.yml
├── doc/
│   └── design-patterns.md
├── mosquitto/
│   └── config/
│       └── mosquitto.conf
└── src/main/java/com/estacionamento/
    ├── Main.java
    ├── model/
    │   └── Vaga.java                  (Builder)
    ├── mqtt/
    │   ├── MqttConnectionManager.java (Singleton)
    │   └── MqttAdapter.java           (Adapter)
    ├── observer/
    │   ├── VagaObserver.java          (Observer - Interface)
    │   ├── PainelObserver.java        (Observer - Concreto)
    │   └── LogObserver.java           (Observer - Concreto)
    ├── service/
    │   └── EstacionamentoService.java (Subject do Observer)
    └── simulator/
        └── SensorSimulator.java       (Publisher MQTT)
```
