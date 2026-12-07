package com.mycompany.scaperuntlp.model;

import java.util.UUID;

public record Resultado(UUID id, Fim fim, int placar, int pontos, int moedas,
                        int geradores, int segundos, int dificuldade) {
    public enum Fim {
        FUGA("Você escapou"), CAPTURA("Você foi encontrado"), TEMPO("Tempo esgotado"),
        DESISTENCIA("Partida encerrada"), BLOQUEIO("A porta se trancou");

        public final String titulo;
        Fim(String titulo) { this.titulo = titulo; }
    }
}
