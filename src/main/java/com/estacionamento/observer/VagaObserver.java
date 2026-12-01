package com.estacionamento.observer;

import com.estacionamento.model.Vaga;

public interface VagaObserver {

    /**
     * Chamado quando uma vaga muda de estado (ocupada/livre).
     *
     * @param vaga   a vaga que mudou de estado
     * @param evento descrição do evento ("OCUPADA" ou "LIBERADA")
     */
    void onVagaAtualizada(Vaga vaga, String evento);
}
