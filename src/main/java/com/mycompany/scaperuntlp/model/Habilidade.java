package com.mycompany.scaperuntlp.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Um nó da árvore de habilidades.
 */
public class Habilidade {

    /** Tipo de bônus que a habilidade concede ao jogador. */
    public enum Efeito {
        NENHUM("—"),
        VELOCIDADE("velocidade de movimento"),
        SPRINT("velocidade ao correr (SHIFT)"),
        ROTACAO("velocidade de giro"),
        LUZ("alcance da visão no escuro");

        private final String descricao;

        Efeito(String descricao) {
            this.descricao = descricao;
        }

        public String getDescricao() {
            return descricao;
        }
    }

    private final String id;
    private final String nome;
    private final String descricao;
    private final int custo;            // pontos por nível
    private final int nivelMaximo;
    private final Efeito efeito;
    private final double bonusPorNivel; // ex.: 0.10 = +10% por nível
    private final int coluna;           // posição na grade (para desenhar)
    private final int linha;
    private final List<Habilidade> prerequisitos = new ArrayList<>();

    private int nivelAtual = 0;

    public Habilidade(String id, String nome, String descricao, int custo,
                      int nivelMaximo, Efeito efeito, double bonusPorNivel,
                      int coluna, int linha) {
        this.id = id;
        this.nome = nome;
        this.descricao = descricao;
        this.custo = custo;
        this.nivelMaximo = nivelMaximo;
        this.efeito = efeito;
        this.bonusPorNivel = bonusPorNivel;
        this.coluna = coluna;
        this.linha = linha;
    }

    public Habilidade requer(Habilidade... outras) {
        Collections.addAll(prerequisitos, outras);
        return this;
    }

    /** Todos os pré-requisitos têm pelo menos nível 1? */
    public boolean prerequisitosAtendidos() {
        for (Habilidade p : prerequisitos) {
            if (p.nivelAtual < 1) {
                return false;
            }
        }
        return true;
    }

    public boolean estaNoMaximo() {
        return nivelAtual >= nivelMaximo;
    }

    public boolean estaDesbloqueada() {
        return nivelAtual > 0;
    }

    public double getBonusTotal() {
        return nivelAtual * bonusPorNivel;
    }

    // Package-private: só a ArvoreHabilidades altera o nível.
    void setNivelAtual(int nivel) {
        this.nivelAtual = Math.max(0, Math.min(nivel, nivelMaximo));
    }

    public String getId() { return id; }
    public String getNome() { return nome; }
    public String getDescricao() { return descricao; }
    public int getCusto() { return custo; }
    public int getNivelMaximo() { return nivelMaximo; }
    public int getNivelAtual() { return nivelAtual; }
    public Efeito getEfeito() { return efeito; }
    public double getBonusPorNivel() { return bonusPorNivel; }
    public int getColuna() { return coluna; }
    public int getLinha() { return linha; }
    public List<Habilidade> getPrerequisitos() {
        return Collections.unmodifiableList(prerequisitos);
    }
}
