package com.mycompany.scaperuntlp.model;

import java.util.*;

/** As três pistas mudam a cada partida. O painel pede uma ordem diferente em cada rodada. */
public class Puzzle {
    public static final List<String> SIMBOLOS = List.of("Lua", "Sol", "Olho");
    private final List<Integer> digitos = new ArrayList<>();
    private final List<String> ordem = new ArrayList<>(SIMBOLOS);
    private int rodada, indice, erros;
    private double tempo;

    public Puzzle(int dificuldade) {
        for (int i = 1; i <= 9; i++) digitos.add(i);
        Collections.shuffle(digitos);
        Collections.shuffle(ordem);
        tempo = 36 - (dificuldade - 1) * 3;
    }

    public String pista(int i) { return SIMBOLOS.get(i) + " = " + digitos.get(i); }
    public String ordem() { return String.join("   →   ", ordem); }
    public int rodada() { return rodada; }
    public int indice() { return indice; }
    public int erros() { return erros; }
    public double tempo() { return tempo; }
    public boolean resolvido() { return rodada == 3; }
    public boolean falhou() { return tempo <= 0 || erros >= 3; }

    public void avancar(double dt) {
        if (!resolvido() && !falhou()) tempo = Math.max(0, tempo - dt);
    }

    public void digitar(int tecla) {
        if (falhou() || resolvido()) return;
        if (tecla != digitos.get(SIMBOLOS.indexOf(ordem.get(indice)))) {
            erros++;
            indice = 0;
        } else if (++indice == 3) {
            rodada++;
            indice = 0;
            Collections.rotate(ordem, 1);
        }
    }
}
