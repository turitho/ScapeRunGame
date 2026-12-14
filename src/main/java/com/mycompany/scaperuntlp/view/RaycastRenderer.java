package com.mycompany.scaperuntlp.view;

import com.mycompany.scaperuntlp.model.MapaJogo;
import java.util.Arrays;

/** DDA no mapa 2D. Marca só as primeiras paredes vistas pelos raios da câmera. */
final class RaycastRenderer {
    private final boolean[][] visivel = new boolean[MapaJogo.ALTURA][MapaJogo.LARGURA];

    void projetar(MapaJogo mapa, double x, double y, double cos, double sen, double abertura, int largura) {
        for (boolean[] linha : visivel) Arrays.fill(linha, false);
        int amostras = largura * 2;
        for (int i = 0; i <= amostras; i++) {
            double lateral = (2.0 * i / amostras - 1) * abertura;
            double dx = cos - lateral * sen, dy = sen + lateral * cos;
            int cx = (int) x, cy = (int) y;
            int sx = dx < 0 ? -1 : 1, sy = dy < 0 ? -1 : 1;
            double passoX = Math.abs(1 / dx), passoY = Math.abs(1 / dy);
            double tx = dx == 0 ? Double.POSITIVE_INFINITY : (dx < 0 ? x-cx : cx+1-x) * passoX;
            double ty = dy == 0 ? Double.POSITIVE_INFINITY : (dy < 0 ? y-cy : cy+1-y) * passoY;
            while (!mapa.celulaParede(cx, cy)) {
                visivel[cy][cx] = true;
                if (tx < ty) { tx += passoX; cx += sx; }
                else { ty += passoY; cy += sy; }
            }
            visivel[cy][cx] = true;
        }
    }

    boolean alcanca(double x0, double y0, double x1, double y1) {
        for (int y=(int)y0; y<=(int)y1; y++)
            for (int x=(int)x0; x<=(int)x1; x++)
                if (visivel[y][x]) return true;
        return false;
    }

    boolean visivel(int x, int y) { return visivel[y][x]; }
}
