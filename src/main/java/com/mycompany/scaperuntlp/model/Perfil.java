package com.mycompany.scaperuntlp.model;

import java.util.Map;

public record Perfil(int id, String nome, int pontos, int vitorias, Map<Melhoria,Integer> niveis) {
    public Perfil {
        niveis = Map.copyOf(niveis);
    }

    public int nivel(Melhoria melhoria) { return niveis.getOrDefault(melhoria, 0); }
    public int dificuldade() { return 1 + Math.min(4, vitorias); }
}
