# Documento de Design Patterns — Sistema de Estacionamento MQTT

## Introdução

Este documento descreve os Design Patterns utilizados no **Sistema de Monitoramento de Estacionamento com MQTT**, justificando a aplicabilidade de cada padrão no contexto do projeto.

---

## 1. Singleton — `MqttConnectionManager`

**Categoria:** Criacional

**Definição:** O padrão Singleton garante que uma classe tenha apenas uma instância e fornece um ponto de acesso global a ela.

**Aplicação no projeto:** A classe `MqttConnectionManager` implementa o Singleton para gerenciar a conexão com o broker MQTT (Eclipse Mosquitto). Como o sistema inteiro utiliza uma única conexão com o broker, o Singleton evita a criação de múltiplas conexões desnecessárias, centraliza o gerenciamento do ciclo de vida da conexão (conectar, reconectar, desconectar) e garante que tanto o subscriber (Adapter) quanto o publisher (Simulator) compartilhem a mesma instância de gerenciamento.

**Justificativa:** Em sistemas IoT com MQTT, manter múltiplas conexões simultâneas ao broker é ineficiente e pode causar conflitos. O Singleton é a solução natural para garantir uma única instância de conexão compartilhada por toda a aplicação.

```
┌──────────────────────────────────┐
│     MqttConnectionManager        │
│──────────────────────────────────│
│ - instance: MqttConnectionManager│
│ - client: MqttClient             │
│──────────────────────────────────│
│ + getInstance(): ...Manager      │
│ + connect(clientId): MqttClient  │
│ + disconnect(): void             │
└──────────────────────────────────┘
```

---

## 2. Builder — `Vaga.Builder`

**Categoria:** Criacional

**Definição:** O padrão Builder separa a construção de um objeto complexo de sua representação, permitindo criar diferentes representações com o mesmo processo de construção.

**Aplicação no projeto:** A classe `Vaga` utiliza uma classe interna `Builder` para construir objetos de vaga de estacionamento. Cada vaga possui múltiplos atributos (id, setor, status, placa), e o Builder permite construí-las de forma fluente e legível, definindo apenas os atributos necessários. Por exemplo:

```java
Vaga vaga = new Vaga.Builder(1)
    .setor("A")
    .build();
```

**Justificativa:** O estacionamento possui várias vagas em diferentes setores, podendo iniciar livres ou já ocupadas com placa. O Builder torna a criação dessas variações limpa e expressiva, evitando construtores com muitos parâmetros (anti-pattern "telescoping constructor").

---

## 3. Adapter — `MqttAdapter`

**Categoria:** Estrutural

**Definição:** O padrão Adapter converte a interface de uma classe em outra interface esperada pelos clientes, permitindo que classes com interfaces incompatíveis trabalhem juntas.

**Aplicação no projeto:** A classe `MqttAdapter` implementa `MqttCallback` e atua como ponte entre o protocolo MQTT e o `EstacionamentoService`. Ela recebe mensagens MQTT em formato JSON bruto, faz o parsing dos dados e traduz para chamadas de métodos do serviço (`ocuparVaga()` e `liberarVaga()`).

**Justificativa:** O MQTT trabalha com mensagens textuais em tópicos, enquanto o serviço de estacionamento trabalha com objetos Java. O Adapter desacopla completamente a camada de comunicação da lógica de negócio, permitindo trocar o MQTT por outra tecnologia (RabbitMQ, Kafka, etc.) sem alterar o serviço.

```
┌───────────────┐      ┌──────────────┐      ┌───────────────────────┐
│  Broker MQTT  │─────▶│  MqttAdapter │─────▶│ EstacionamentoService │
│  (Mosquitto)  │ JSON │  (Adapter)   │ Java │  (Lógica de Negócio)  │
└───────────────┘      └──────────────┘      └───────────────────────┘
```

---

## 4. Observer — `VagaObserver`, `PainelObserver`, `LogObserver`

**Categoria:** Comportamental

**Definição:** O padrão Observer define uma dependência um-para-muitos entre objetos, de modo que quando um objeto muda de estado, todos os seus dependentes são notificados e atualizados automaticamente.

**Aplicação no projeto:** O `EstacionamentoService` atua como **Subject** (sujeito observado), mantendo uma lista de `VagaObserver`. Quando uma vaga muda de estado (ocupada → livre ou vice-versa), todos os observers registrados são notificados:

- **PainelObserver:** Exibe uma representação visual do painel do estacionamento.
- **LogObserver:** Registra um log com timestamp de todas as mudanças.

**Justificativa:** O sistema precisa notificar diferentes componentes (painel visual, sistema de log, eventuais alarmes) quando uma vaga muda de estado. O Observer permite adicionar ou remover esses componentes sem modificar o serviço principal, seguindo o Princípio Aberto/Fechado (OCP).

```
                    ┌──────────────────┐
                 ┌─▶│  PainelObserver  │  (exibe painel visual)
┌─────────────┐  │  └──────────────────┘
│  Estacion.  │──┤
│  Service    │  │  ┌──────────────────┐
│  (Subject)  │──┴─▶│   LogObserver    │  (registra logs)
└─────────────┘     └──────────────────┘
```

---

## Diagrama Geral do Sistema

```
     ┌─────────────────┐          ┌─────────────────────┐
     │ SensorSimulator  │─ MQTT ─▶│   Broker Mosquitto  │
     │ (publica eventos)│          │   (Docker)          │
     └─────────────────┘          └─────────┬───────────┘
                                            │ MQTT
                                            ▼
                                  ┌─────────────────────┐
                                  │    MqttAdapter       │ ◀── Adapter
                                  │  (traduz mensagens)  │
                                  └─────────┬───────────┘
                                            │
                                            ▼
     ┌────────────────┐           ┌─────────────────────┐
     │  Vaga.Builder  │──build──▶│ EstacionamentoService│ ◀── Subject (Observer)
     │   (Builder)    │           │  (gerencia vagas)    │
     └────────────────┘           └────┬────────┬───────┘
                                       │        │
                              ┌────────▼┐  ┌────▼──────────┐
                              │ Painel  │  │     Log       │
                              │Observer │  │   Observer     │
                              └─────────┘  └───────────────┘

     MqttConnectionManager (Singleton) ── fornece a conexão para todos
```

