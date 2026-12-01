package com.estacionamento.observer;

import com.estacionamento.model.Vaga;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class LogObserver implements VagaObserver {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    @Override
    public void onVagaAtualizada(Vaga vaga, String evento) {
        String timestamp = LocalDateTime.now().format(FORMATTER);
        String placa = vaga.getPlacaVeiculo() != null ? vaga.getPlacaVeiculo() : "-";

        System.out.printf("[LOG %s] Vaga %d | Setor %s | Evento: %s | Placa: %s%n",
                timestamp, vaga.getId(), vaga.getSetor(), evento, placa);
    }
}
