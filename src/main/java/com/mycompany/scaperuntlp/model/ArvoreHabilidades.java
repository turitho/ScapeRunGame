package com.mycompany.scaperuntlp.model;

import com.mycompany.scaperuntlp.model.Habilidade.Efeito;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Gerencia as habilidades, os pontos disponíveis e os bônus acumulados.
 */
public class ArvoreHabilidades {

    private final Map<String, Habilidade> habilidades = new LinkedHashMap<>();
    private int pontosDisponiveis;

    public ArvoreHabilidades(int pontosIniciais) {
        this.pontosDisponiveis = pontosIniciais;
    }

    public void adicionar(Habilidade h) {
        habilidades.put(h.getId(), h);
    }

    public Habilidade get(String id) {
        return habilidades.get(id);
    }

    public Collection<Habilidade> getHabilidades() {
        return Collections.unmodifiableCollection(habilidades.values());
    }

    public int getPontosDisponiveis() {
        return pontosDisponiveis;
    }

    public void darPontos(int quantidade) {
        pontosDisponiveis += quantidade;
    }

    public boolean podeEvoluir(Habilidade h) {
        return !h.estaNoMaximo()
                && h.prerequisitosAtendidos()
                && pontosDisponiveis >= h.getCusto();
    }

    /** Tenta subir um nível da habilidade. Retorna true se conseguiu. */
    public boolean evoluir(String id) {
        Habilidade h = habilidades.get(id);
        if (h == null || !podeEvoluir(h)) {
            return false;
        }
        pontosDisponiveis -= h.getCusto();
        h.setNivelAtual(h.getNivelAtual() + 1);
        return true;
    }

    /** Devolve todos os pontos gastos e zera as habilidades. */
    public void resetar() {
        for (Habilidade h : habilidades.values()) {
            pontosDisponiveis += h.getNivelAtual() * h.getCusto();
            h.setNivelAtual(0);
        }
    }

    /** Soma dos bônus de todas as habilidades com o efeito informado. */
    public double getBonus(Efeito efeito) {
        double total = 0;
        for (Habilidade h : habilidades.values()) {
            if (h.getEfeito() == efeito) {
                total += h.getBonusTotal();
            }
        }
        return total;
    }

    /** Árvore padrão do ScapeRun: 3 ramos (movimento, reflexos, percepção). */
    public static ArvoreHabilidades criarPadrao(int pontosIniciais) {
        ArvoreHabilidades a = new ArvoreHabilidades(pontosIniciais);

        Habilidade instinto = new Habilidade("instinto", "Instinto",
                "Desperta seus sentidos de sobrevivência. Libera os 3 ramos.",
                1, 1, Efeito.NENHUM, 0, 2, 0);

        Habilidade pernas = new Habilidade("pernas", "Pernas Rápidas",
                "Você anda mais rápido.",
                1, 3, Efeito.VELOCIDADE, 0.10, 0, 1).requer(instinto);

        Habilidade reflexos = new Habilidade("reflexos", "Reflexos",
                "Você gira a câmera mais rápido.",
                1, 3, Efeito.ROTACAO, 0.15, 2, 1).requer(instinto);

        Habilidade olhos = new Habilidade("olhos", "Olhos Adaptados",
                "Enxerga mais longe na escuridão.",
                1, 3, Efeito.LUZ, 0.15, 4, 1).requer(instinto);

        Habilidade corrida = new Habilidade("corrida", "Corrida",
                "Segurar SHIFT faz você correr.",
                2, 2, Efeito.SPRINT, 0.40, 0, 2).requer(pernas);

        Habilidade lanterna = new Habilidade("lanterna", "Visão Noturna",
                "Mais alcance de visão no escuro.",
                2, 2, Efeito.LUZ, 0.15, 4, 2).requer(olhos);

        Habilidade mestre = new Habilidade("mestre", "Mestre da Fuga",
                "Bônus final de velocidade para quem dominou a corrida e os reflexos.",
                3, 1, Efeito.VELOCIDADE, 0.20, 2, 3).requer(corrida, reflexos);

        for (Habilidade h : new Habilidade[]{instinto, pernas, reflexos, olhos,
                corrida, lanterna, mestre}) {
            a.adicionar(h);
        }
        return a;
    }
}
