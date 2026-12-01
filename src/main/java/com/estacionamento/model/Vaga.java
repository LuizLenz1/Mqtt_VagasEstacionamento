package com.estacionamento.model;

public class Vaga {

    private final int id;
    private final String setor;
    private boolean ocupada;
    private String placaVeiculo;

    // Construtor privado só o Builder pode criar instâncias
    private Vaga(Builder builder) {
        this.id = builder.id;
        this.setor = builder.setor;
        this.ocupada = builder.ocupada;
        this.placaVeiculo = builder.placaVeiculo;
    }

    public int getId() {
        return id;
    }

    public String getSetor() {
        return setor;
    }

    public boolean isOcupada() {
        return ocupada;
    }

    public String getPlacaVeiculo() {
        return placaVeiculo;
    }

    public void ocupar(String placa) {
        this.ocupada = true;
        this.placaVeiculo = placa;
    }

    public void liberar() {
        this.ocupada = false;
        this.placaVeiculo = null;
    }

    @Override
    public String toString() {
        return String.format("Vaga{id=%d, setor='%s', ocupada=%s, placa='%s'}",
                id, setor, ocupada, placaVeiculo != null ? placaVeiculo : "-");
    }

    public static class Builder {
        private final int id; // obrigatório
        private String setor = "A";
        private boolean ocupada = false;
        private String placaVeiculo = null;

        public Builder(int id) {
            this.id = id;
        }

        public Builder setor(String setor) {
            this.setor = setor;
            return this;
        }

        public Builder ocupada(boolean ocupada) {
            this.ocupada = ocupada;
            return this;
        }

        public Builder placaVeiculo(String placa) {
            this.placaVeiculo = placa;
            return this;
        }

        public Vaga build() {
            return new Vaga(this);
        }
    }
}
