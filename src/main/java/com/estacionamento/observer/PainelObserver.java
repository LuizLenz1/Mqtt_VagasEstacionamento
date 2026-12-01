package com.estacionamento.observer;

import com.estacionamento.model.Vaga;

public class PainelObserver implements VagaObserver {

    @Override
    public void onVagaAtualizada(Vaga vaga, String evento) {
        String status = vaga.isOcupada() ? "OCUPADA" : "LIVRE";

        System.out.println("+----------------------------------------+");
        System.out.println("|         PAINEL DO ESTACIONAMENTO       |");
        System.out.println("+----------------------------------------+");
        System.out.printf("|  Vaga %02d [Setor %s] - %-18s |%n",
                vaga.getId(), vaga.getSetor(), status);
        if (vaga.isOcupada() && vaga.getPlacaVeiculo() != null) {
            System.out.printf("|  Placa: %-30s |%n", vaga.getPlacaVeiculo());
        }
        System.out.println("+----------------------------------------+");
    }
}
