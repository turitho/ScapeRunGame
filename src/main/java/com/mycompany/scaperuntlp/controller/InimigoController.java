package com.mycompany.scaperuntlp.controller;

import com.mycompany.scaperuntlp.model.*;
import java.util.Arrays;
import static com.mycompany.scaperuntlp.model.Inimigo.Estado.*;

/** Busca em largura nas células transitáveis, com deslocamento contínuo entre elas. */
public class InimigoController {
    private static final double RAIO = 0.20;
    private static final int L = MapaJogo.LARGURA;
    private static final int[] PASSOS = {-1, 1, -L, L};
    private static final double[][] TERREO = {
        {31.5,19.5}, {32.5,7.5}, {18.5,7.5}, {7.5,7.5},
        {7.5,19.5}, {7.5,31.5}, {19.5,33.5}, {19.5,19.5}
    };
    private static final double[][] SUPERIOR = {
        {31.5,19.5},{32.5,33.5},{19.5,33.5},{7.5,33.5},{7.5,19.5},
        {6.5,6.5},{18.5,7.5},{32.5,6.5},{19.5,19.5}
    };
    private final double[][] rota;
    private final Inimigo inimigo;
    private final Jogador jogador;
    private final MapaJogo mapa;
    private final int[] fila = new int[L * MapaJogo.ALTURA];
    private final int[] anterior = new int[fila.length];
    private final boolean[] livre = new boolean[fila.length];
    private boolean garagem;
    private int ponto;
    private double busca, recalcular, passoX, passoY;

    public InimigoController(Inimigo inimigo, Jogador jogador, MapaJogo mapa) {
        rota = mapa.superior ? SUPERIOR : TERREO;
        this.inimigo = inimigo;
        this.jogador = jogador;
        this.mapa = mapa;
        atualizarGrade();
        patrulhar();
    }

    private void atualizarGrade() {
        garagem = mapa.garagemAberta();
        for (int i = 0; i < livre.length; i++)
            livre[i] = mapa.livreParaCirculo(i % L + .5, i / L + .5, RAIO);
    }

    private void patrulhar() {
        inimigo.setEstado(PATRULHANDO);
        inimigo.setDestino(rota[ponto][0], rota[ponto][1]);
        recalcular = 0;
    }

    public void investigar(double x, double y) {
        inimigo.setEstado(PROCURANDO);
        inimigo.setDestino(x, y);
        busca = 12;
        recalcular = 0;
    }

    public void afastar() {
        for (int i=0; i<rota.length; i++) {
            if (distancia(rota[i][0],rota[i][1],jogador.getX(),jogador.getY()) > 16) {
                ponto = i;
                break;
            }
        }
        inimigo.definirPosicao(rota[ponto][0], rota[ponto][1]);
        patrulhar();
    }

    public void atualizar(double dt) { atualizar(dt,false,false); }

    public void atualizar(double dt,boolean iluminado,boolean furtivo) {
        if (garagem != mapa.garagemAberta()) atualizarGrade();
        double x = inimigo.getX(), y = inimigo.getY();
        double alcance = inimigo.getEstado() == PERSEGUINDO ? inimigo.getRaioFuga() : inimigo.getRaioDeteccao() * (iluminado ? 1.35 : furtivo ? .57 : .84);
        if (!jogador.isEscondido() && distanciaJogador() <= alcance
                && mapa.linhaDeVisao(x, y, jogador.getX(), jogador.getY())) {
            inimigo.setEstado(PERSEGUINDO);
            inimigo.orientar(jogador.getX()-x,jogador.getY()-y);
            inimigo.setDestino(jogador.getX(), jogador.getY());
        } else if (inimigo.getEstado() == PERSEGUINDO) {
            investigar(inimigo.getDestinoX(), inimigo.getDestinoY());
        }
        double d = distancia(x, y, inimigo.getDestinoX(), inimigo.getDestinoY());
        if (inimigo.getEstado() == PROCURANDO) {
            busca -= dt;
            if (d < .5) busca = Math.min(busca, 2);
            if (busca <= 0) patrulhar();
            else if (d < .5) {
                double angulo = inimigo.corpo()+Math.sin(busca*3.14)*1.12;
                inimigo.orientar(Math.cos(angulo),Math.sin(angulo));
                return;
            }
        } else if (inimigo.getEstado() == PATRULHANDO && d < .35) {
            ponto = (ponto + 1) % rota.length;
            patrulhar();
        }
        recalcular -= dt;
        if (recalcular <= 0 || distancia(x, y, passoX, passoY) < .06) {
            proximoPasso();
            recalcular = .20;
        }
        double dist = distancia(x, y, passoX, passoY);
        if (dist < .001) return;
        double velocidade = inimigo.getVelocidade() * (inimigo.getEstado() == PATRULHANDO ? .76 : 1);
        double escala = Math.min(1, velocidade * dt / dist);
        double dx = (passoX - x) * escala, dy = (passoY - y) * escala;
        if (mapa.livreParaCirculo(x + dx, y + dy, RAIO)) inimigo.mover(dx, dy);
        else recalcular = 0;
    }

    public double distanciaJogador() {
        return distancia(inimigo.getX(), inimigo.getY(), jogador.getX(), jogador.getY());
    }

    public boolean alcancou() {
        return !jogador.isEscondido() && distanciaJogador() < .55
                && livreAte(jogador.getX(), jogador.getY());
    }

    private static double distancia(double x, double y, double x2, double y2) {
        return Math.hypot(x - x2, y - y2);
    }

    private boolean livreAte(double x, double y) {
        double px = inimigo.getX(), py = inimigo.getY();
        int n = (int) Math.ceil(distancia(px, py, x, y) / .08);
        for (int i = 1; i <= n; i++)
            if (!mapa.livreParaCirculo(px + (x-px)*i/n, py + (y-py)*i/n, RAIO)) return false;
        return true;
    }

    private void proximoPasso() {
        passoX = inimigo.getDestinoX();
        passoY = inimigo.getDestinoY();
        if (livreAte(passoX, passoY)) return;
        Arrays.fill(anterior, -1);
        int inicio = 0, fim = 0;
        int cx = (int) inimigo.getX(), cy = (int) inimigo.getY();
        for (int y = cy-1; y <= cy+1; y++) {
            for (int x = cx-1; x <= cx+1; x++) {
                int i = y*L+x;
                if (livre[i] && livreAte(x+.5,y+.5)) {
                    fila[fim++] = i;
                    anterior[i] = i;
                }
            }
        }
        int melhor = -1;
        double menor = Double.MAX_VALUE;
        while (inicio < fim) {
            int atual = fila[inicio++];
            double d = distancia(atual%L+.5, atual/L+.5, passoX, passoY);
            if (d < menor) { melhor = atual; menor = d; }
            if (d < .5) break;
            for (int delta : PASSOS) {
                int vizinho = atual + delta;
                if (livre[vizinho] && anterior[vizinho] == -1) {
                    anterior[vizinho] = atual;
                    fila[fim++] = vizinho;
                }
            }
        }
        if (melhor == -1) return;
        while (anterior[melhor] != melhor && !livreAte(melhor%L+.5, melhor/L+.5))
            melhor = anterior[melhor];
        passoX = melhor%L+.5;
        passoY = melhor/L+.5;
    }
}
