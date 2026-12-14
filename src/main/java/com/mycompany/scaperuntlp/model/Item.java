package com.mycompany.scaperuntlp.model;

public enum Item {
    RELOGIO("Relógio", "Adiciona 45 segundos ao tempo da casa.", 6),
    AMULETO("Amuleto", "Evita uma captura e afasta o perseguidor.", 10),
    KIT("Kit de reparo", "Conclui o próximo gerador com um fusível, sem teste.", 8);

    public final String nome, efeito;
    public final int preco;

    Item(String nome, String efeito, int preco) {
        this.nome = nome;
        this.efeito = efeito;
        this.preco = preco;
    }
}
