package com.mycompany.scaperuntlp.view;

import com.mycompany.scaperuntlp.model.MapaJogo;
import java.util.Arrays;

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
            double entrada=0;
            while (mapa.interna(cx,cy)) {
                visivel[cy][cx] = true;
                var porta=mapa.portaEm(cx,cy);
                if (mapa.celulaParede(cx,cy) || porta!=null && !porta.visor() && porta.etapa()==0) {

                    boolean h=mapa.horizontal(cx,cy);
                    double t=h?(cy+.5-y)/dy:(cx+.5-x)/dx;
                    if(t>=entrada && t<=Math.min(tx,ty)) break;
                }
                entrada=Math.min(tx,ty);
                if (tx < ty) { tx += passoX; cx += sx; }
                else { ty += passoY; cy += sy; }
            }
            visivel[cy][cx] = true;
        }
    }

    boolean alcanca(double x0, double y0, double x1, double y1) {
        for (int y=Math.max(0,(int)y0); y<=Math.min(visivel.length-1,(int)y1); y++)
            for (int x=Math.max(0,(int)x0); x<=Math.min(visivel[y].length-1,(int)x1); x++)
                if (visivel[y][x]) return true;
        return false;
    }

    boolean visivel(int x, int y) { return visivel[y][x]; }
}
