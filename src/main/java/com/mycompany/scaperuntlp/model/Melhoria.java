package com.mycompany.scaperuntlp.model;

public enum Melhoria {
    PASSO("Passo leve", "+8% de velocidade ao andar", 3),
    PRECISAO("Mãos firmes", "Amplia em 5% a faixa de reparo", 4),
    TEMPO("Fôlego", "+30 segundos para explorar a casa", 3);

    public static final int MAXIMO = 3;
    public final String titulo, efeito;
    public final int base;

    Melhoria(String titulo, String efeito, int base) {
        this.titulo = titulo;
        this.efeito = efeito;
        this.base = base;
    }

    public int custo(int nivel) { return base * (nivel + 1); }
}
