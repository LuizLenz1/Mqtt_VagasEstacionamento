package com.estacionamento.service;

import com.estacionamento.model.Vaga;
import com.estacionamento.observer.VagaObserver;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class EstacionamentoService {

    private final Map<Integer, Vaga> vagas = new LinkedHashMap<>();
    private final List<VagaObserver> observers = new ArrayList<>();

    public synchronized void adicionarObserver(VagaObserver observer) {
        observers.add(observer);
        System.out.println("[SERVICE] Observer registrado: " + observer.getClass().getSimpleName());
    }

    public synchronized void removerObserver(VagaObserver observer) {
        observers.remove(observer);
    }

    private void notificarObservers(Vaga vaga, String evento) {
        for (VagaObserver observer : observers) {
            observer.onVagaAtualizada(vaga, evento);
        }
    }

    public synchronized void registrarVaga(Vaga vaga) {
        vagas.put(vaga.getId(), vaga);
        System.out.printf("[SERVICE] Vaga %02d registrada (Setor %s)%n",
                vaga.getId(), vaga.getSetor());
    }

    public synchronized boolean existeVaga(int vagaId) {
        return vagas.containsKey(vagaId);
    }

    public synchronized int getTotalVagas() {
        return vagas.size();
    }

    public synchronized void ocuparVaga(int vagaId, String placa) {
        Vaga vaga = vagas.get(vagaId);
        if (vaga == null) {
            System.err.println("[SERVICE] Vaga " + vagaId + " não encontrada!");
            return;
        }
        if (vaga.isOcupada()) {
            System.out.printf("[SERVICE] Vaga %02d já está OCUPADA (Placa: %s).%n",
                    vagaId, vaga.getPlacaVeiculo() != null ? vaga.getPlacaVeiculo() : "-");
            return;
        }

        vaga.ocupar(placa);
        notificarObservers(vaga, "OCUPADA");
    }

    public synchronized void liberarVaga(int vagaId) {
        Vaga vaga = vagas.get(vagaId);
        if (vaga == null) {
            System.err.println("[SERVICE] Vaga " + vagaId + " não encontrada!");
            return;
        }
        if (!vaga.isOcupada()) {
            System.out.printf("[SERVICE] Vaga %02d já está LIVRE.%n", vagaId);
            return;
        }

        vaga.liberar();
        notificarObservers(vaga, "LIBERADA");
    }

    public synchronized void exibirResumoVagas() {
        System.out.println("\n===== ESTACIONAMENTO =====\n");
        int ocupadas = 0;
        for (Vaga vaga : vagas.values()) {
            if (vaga.isOcupada()) {
                ocupadas++;
                String placaInfo = vaga.getPlacaVeiculo() != null
                        ? " (Placa: " + vaga.getPlacaVeiculo() + ")"
                        : "";
                System.out.printf("Vaga %02d: OCUPADA%s%n", vaga.getId(), placaInfo);
            } else {
                System.out.printf("Vaga %02d: LIVRE%n", vaga.getId());
            }
        }
        int livres = vagas.size() - ocupadas;
        System.out.printf("%nLivres: %d | Ocupadas: %d | Total: %d%n", livres, ocupadas, vagas.size());
    }

    public synchronized void exibirStatus() {
        System.out.println("\n+-----------------------------------------------+");
        System.out.println("|       CONSULTA GERAL DO ESTACIONAMENTO        |");
        System.out.println("+-----------------------------------------------+");

        int totalOcupadas = 0;
        int totalLivres = 0;

        for (Vaga vaga : vagas.values()) {
            String status = vaga.isOcupada() ? "OCUPADA" : "LIVRE  ";
            String placa = vaga.getPlacaVeiculo() != null ? vaga.getPlacaVeiculo() : "---";

            System.out.printf("|  Vaga %02d | Setor %s | %s | Placa: %-8s |%n",
                    vaga.getId(), vaga.getSetor(), status, placa);

            if (vaga.isOcupada())
                totalOcupadas++;
            else
                totalLivres++;
        }

        System.out.println("+-----------------------------------------------+");
        System.out.printf("|  Total: %d vagas | Livres: %d | Ocupadas: %d    |%n",
                vagas.size(), totalLivres, totalOcupadas);
        System.out.println("+-----------------------------------------------+\n");
    }
}
