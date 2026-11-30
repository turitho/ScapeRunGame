package com.mycompany.scaperuntlp.view;

import com.mycompany.scaperuntlp.model.ArvoreHabilidades;
import com.mycompany.scaperuntlp.model.Habilidade;
import com.mycompany.scaperuntlp.model.Habilidade.Efeito;
import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.effect.DropShadow;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.ArcType;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

import java.util.Random;

/**
 * Tela decorada da árvore de habilidades (tema terror).
 * Clique esquerdo em um nó = evoluir. Passe o mouse para ver detalhes.
 * A animação (poeira, pulsos) só roda enquanto a tela está visível.
 */
public class ArvoreHabilidadesView extends Canvas {

    // ---- Layout ----
    private static final double NO_L = 140;
    private static final double NO_A = 70;
    private static final double ESPACO_X = 150;
    private static final double ESPACO_Y = 108;
    private static final double MARGEM_Y = 105;

    // ---- Paleta ----
    private static final Color OURO = Color.rgb(222, 184, 80);
    private static final Color SANGUE = Color.rgb(190, 30, 40);
    private static final Color VERDE = Color.rgb(110, 205, 120);
    private static final Color CINZA = Color.rgb(85, 85, 95);

    private final ArvoreHabilidades arvore;
    private Habilidade sobMouse;
    private String aviso = "";
    private double tempo = 0;

    // Partículas de poeira (posição inicial, velocidade, tamanho)
    private static final int N_POEIRA = 45;
    private final double[] poeiraX = new double[N_POEIRA];
    private final double[] poeiraY = new double[N_POEIRA];
    private final double[] poeiraV = new double[N_POEIRA];
    private final double[] poeiraR = new double[N_POEIRA];

    private final AnimationTimer animacao;

    public ArvoreHabilidadesView(ArvoreHabilidades arvore, double largura, double altura) {
        super(largura, altura);
        this.arvore = arvore;

        Random rnd = new Random(7);
        for (int i = 0; i < N_POEIRA; i++) {
            poeiraX[i] = rnd.nextDouble() * largura;
            poeiraY[i] = rnd.nextDouble() * altura;
            poeiraV[i] = 6 + rnd.nextDouble() * 14;
            poeiraR[i] = 0.8 + rnd.nextDouble() * 1.8;
        }

        animacao = new AnimationTimer() {
            private long inicio = 0;

            @Override
            public void handle(long agora) {
                if (inicio == 0) {
                    inicio = agora;
                }
                tempo = (agora - inicio) / 1_000_000_000.0;
                desenhar();
            }
        };

        // Liga/desliga a animação junto com a visibilidade
        visibleProperty().addListener((obs, antes, agora) -> {
            if (agora) {
                animacao.start();
            } else {
                animacao.stop();
            }
        });

        setOnMouseMoved(e -> sobMouse = nodoEm(e.getX(), e.getY()));

        setOnMouseClicked(e -> {
            Habilidade h = nodoEm(e.getX(), e.getY());
            if (h == null) {
                return;
            }
            if (arvore.evoluir(h.getId())) {
                aviso = "";
            } else if (h.estaNoMaximo()) {
                aviso = h.getNome() + " já está no nível máximo.";
            } else if (!h.prerequisitosAtendidos()) {
                aviso = "Desbloqueie os pré-requisitos primeiro.";
            } else {
                aviso = "Pontos insuficientes (custo: " + h.getCusto() + ").";
            }
        });
    }

    public void resetar() {
        arvore.resetar();
        aviso = "Habilidades resetadas.";
    }

    // ------------------------------------------------------------------
    // Geometria
    // ------------------------------------------------------------------

    private double margemX() {
        double larguraArvore = 4 * ESPACO_X + NO_L;
        return (getWidth() - larguraArvore) / 2.0;
    }

    private double x(Habilidade h) { return margemX() + h.getColuna() * ESPACO_X; }
    private double y(Habilidade h) { return MARGEM_Y + h.getLinha() * ESPACO_Y; }

    private Habilidade nodoEm(double mx, double my) {
        for (Habilidade h : arvore.getHabilidades()) {
            if (mx >= x(h) && mx <= x(h) + NO_L && my >= y(h) && my <= y(h) + NO_A) {
                return h;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Desenho
    // ------------------------------------------------------------------

    public void desenhar() {
        GraphicsContext gc = getGraphicsContext2D();
        double w = getWidth();
        double h = getHeight();

        gc.setEffect(null);
        gc.setLineDashes((double[]) null);

        desenharFundo(gc, w, h);
        desenharMoldura(gc, w, h);
        desenharCabecalho(gc, w);

        desenharLigacoes(gc);
        for (Habilidade hab : arvore.getHabilidades()) {
            desenharNo(gc, hab);
        }

        desenharPainel(gc, w, h);
    }

    private void desenharFundo(GraphicsContext gc, double w, double h) {
        // Gradiente base: vermelho muito escuro no centro, preto nas bordas
        gc.setFill(new RadialGradient(0, 0, w / 2, h * 0.45, Math.max(w, h) * 0.75,
                false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(38, 12, 16)),
                new Stop(1, Color.rgb(5, 4, 7))));
        gc.fillRect(0, 0, w, h);

        // Poeira subindo devagar
        for (int i = 0; i < N_POEIRA; i++) {
            double py = ((poeiraY[i] - tempo * poeiraV[i]) % h + h) % h;
            double px = poeiraX[i] + Math.sin(tempo * 0.6 + i) * 8;
            double brilho = 0.15 + 0.15 * Math.sin(tempo * 1.3 + i * 1.7);
            gc.setFill(Color.rgb(230, 200, 170, Math.max(0.05, brilho)));
            gc.fillOval(px, py, poeiraR[i], poeiraR[i]);
        }

        // Vinheta que "respira"
        double pulso = 0.80 + 0.06 * Math.sin(tempo * 1.1);
        gc.setFill(new RadialGradient(0, 0, w / 2, h / 2, Math.max(w, h) * 0.72,
                false, CycleMethod.NO_CYCLE,
                new Stop(0.45, Color.rgb(0, 0, 0, 0)),
                new Stop(1, Color.rgb(0, 0, 0, pulso))));
        gc.fillRect(0, 0, w, h);
    }

    private void desenharMoldura(GraphicsContext gc, double w, double h) {
        gc.setLineWidth(2);
        gc.setStroke(Color.rgb(222, 184, 80, 0.55));
        gc.strokeRect(10, 10, w - 20, h - 20);
        gc.setLineWidth(1);
        gc.setStroke(Color.rgb(222, 184, 80, 0.25));
        gc.strokeRect(16, 16, w - 32, h - 32);

        // Losangos nos cantos
        gc.setFill(OURO);
        losango(gc, 10, 10, 6);
        losango(gc, w - 10, 10, 6);
        losango(gc, 10, h - 10, 6);
        losango(gc, w - 10, h - 10, 6);
    }

    private void losango(GraphicsContext gc, double cx, double cy, double r) {
        gc.fillPolygon(new double[]{cx, cx + r, cx, cx - r},
                new double[]{cy - r, cy, cy + r, cy}, 4);
    }

    private void desenharCabecalho(GraphicsContext gc, double w) {
        // Título com brilho vermelho
        gc.setEffect(new DropShadow(20, SANGUE));
        gc.setFill(Color.rgb(240, 225, 205));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setFont(Font.font("Serif", FontWeight.BOLD, 32));
        gc.fillText("ÁRVORE DE HABILIDADES", w / 2, 56);
        gc.setEffect(null);

        // Subtítulo
        gc.setFill(Color.rgb(150, 135, 125));
        gc.setFont(Font.font("Serif", 14));
        gc.fillText("Escolha como você vai sobreviver", w / 2, 78);

        // Divisória com losango no meio
        gc.setStroke(Color.rgb(222, 184, 80, 0.6));
        gc.setLineWidth(1);
        gc.strokeLine(w / 2 - 170, 88, w / 2 - 10, 88);
        gc.strokeLine(w / 2 + 10, 88, w / 2 + 170, 88);
        gc.setFill(OURO);
        losango(gc, w / 2, 88, 5);

        // Selo de pontos (canto superior direito)
        double bx = w - 175;
        double by = 28;
        gc.setFill(Color.rgb(20, 16, 12, 0.9));
        gc.fillRoundRect(bx, by, 145, 40, 20, 20);
        gc.setStroke(OURO);
        gc.setLineWidth(1.5);
        gc.strokeRoundRect(bx, by, 145, 40, 20, 20);

        gc.setEffect(new DropShadow(10, OURO));
        gc.setFill(OURO);
        gc.fillOval(bx + 10, by + 8, 24, 24);
        gc.setEffect(null);
        gc.setFill(Color.rgb(90, 60, 10));
        gc.setFont(Font.font("Serif", FontWeight.BOLD, 15));
        gc.fillText("★", bx + 22, by + 26);

        gc.setTextAlign(TextAlignment.LEFT);
        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("Serif", FontWeight.BOLD, 17));
        gc.fillText(arvore.getPontosDisponiveis() + " pontos", bx + 42, by + 26);
    }

    private void desenharLigacoes(GraphicsContext gc) {
        gc.setLineWidth(3);
        for (Habilidade hab : arvore.getHabilidades()) {
            for (Habilidade pre : hab.getPrerequisitos()) {
                double x1 = x(pre) + NO_L / 2;
                double y1 = y(pre) + NO_A;
                double x2 = x(hab) + NO_L / 2;
                double y2 = y(hab);

                if (pre.estaDesbloqueada()) {
                    // Caminho aceso: dourado com brilho
                    gc.setEffect(new DropShadow(10, OURO));
                    gc.setStroke(OURO);
                    gc.strokeLine(x1, y1, x2, y2);
                    gc.setEffect(null);
                } else {
                    // Caminho apagado: tracejado
                    gc.setLineDashes(6, 6);
                    gc.setStroke(Color.rgb(75, 75, 85));
                    gc.strokeLine(x1, y1, x2, y2);
                    gc.setLineDashes((double[]) null);
                }
            }
        }
    }

    private void desenharNo(GraphicsContext gc, Habilidade hab) {
        double nx = x(hab);
        double ny = y(hab);
        boolean disponivel = arvore.podeEvoluir(hab);
        boolean hover = hab == sobMouse;

        Color borda;
        Color topo;
        Color base;
        Color brilho = null;

        if (hab.estaNoMaximo()) {
            borda = OURO;
            topo = Color.rgb(95, 76, 20);
            base = Color.rgb(45, 34, 8);
            brilho = OURO;
        } else if (hab.estaDesbloqueada()) {
            borda = VERDE;
            topo = Color.rgb(36, 80, 42);
            base = Color.rgb(14, 36, 18);
            brilho = VERDE;
        } else if (disponivel) {
            borda = Color.rgb(235, 235, 245);
            topo = Color.rgb(62, 56, 74);
            base = Color.rgb(28, 24, 36);
            // pulsa chamando atenção: "dá pra comprar"
            double p = 0.5 + 0.5 * Math.sin(tempo * 3.2);
            brilho = Color.rgb(255, 255, 255, 0.25 + 0.45 * p);
        } else {
            borda = CINZA;
            topo = Color.rgb(32, 30, 38);
            base = Color.rgb(16, 15, 20);
        }

        // Corpo com gradiente (e brilho externo se houver)
        if (brilho != null || hover) {
            gc.setEffect(new DropShadow(hover ? 22 : 14, hover ? Color.CYAN : brilho));
        }
        gc.setFill(new LinearGradient(0, ny, 0, ny + NO_A, false, CycleMethod.NO_CYCLE,
                new Stop(0, topo), new Stop(1, base)));
        gc.fillRoundRect(nx, ny, NO_L, NO_A, 14, 14);
        gc.setEffect(null);

        gc.setStroke(hover ? Color.CYAN : borda);
        gc.setLineWidth(hover ? 3 : 2);
        gc.strokeRoundRect(nx, ny, NO_L, NO_A, 14, 14);

        // Reflexo fino no topo (dá volume)
        gc.setStroke(Color.rgb(255, 255, 255, 0.10));
        gc.setLineWidth(1);
        gc.strokeLine(nx + 12, ny + 3, nx + NO_L - 12, ny + 3);

        // Medalhão com o ícone (canto superior esquerdo, metade para fora)
        double mx = nx + 4;
        double my = ny + 4;
        gc.setFill(Color.rgb(12, 10, 14));
        gc.fillOval(mx - 18, my - 18, 36, 36);
        gc.setStroke(hover ? Color.CYAN : borda);
        gc.setLineWidth(2);
        gc.strokeOval(mx - 18, my - 18, 36, 36);
        desenharIcone(gc, hab.getEfeito(), mx, my,
                hab.prerequisitosAtendidos() ? borda : CINZA);

        // Nome
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setFill(hab.prerequisitosAtendidos() ? Color.rgb(240, 232, 220) : Color.GRAY);
        gc.setFont(Font.font("Serif", FontWeight.BOLD, 13));
        gc.fillText(hab.getNome(), nx + NO_L / 2 + 8, ny + 33);

        // Pontinhos de nível
        int max = hab.getNivelMaximo();
        double espaco = 14;
        double inicio = nx + NO_L / 2 - (max - 1) * espaco / 2.0;
        double py = ny + 53;
        for (int i = 0; i < max; i++) {
            double px = inicio + i * espaco;
            if (i < hab.getNivelAtual()) {
                gc.setEffect(new DropShadow(6, borda));
                gc.setFill(borda);
                gc.fillOval(px - 4.5, py - 4.5, 9, 9);
                gc.setEffect(null);
            } else {
                gc.setStroke(Color.rgb(120, 120, 130));
                gc.setLineWidth(1.5);
                gc.strokeOval(px - 4, py - 4, 8, 8);
            }
        }

        // Nó bloqueado ganha um véu escuro por cima
        if (!hab.prerequisitosAtendidos() && !hab.estaDesbloqueada()) {
            gc.setFill(Color.rgb(0, 0, 0, 0.35));
            gc.fillRoundRect(nx, ny, NO_L, NO_A, 14, 14);
        }
    }

    /** Ícones desenhados com formas simples (não dependem de fontes). */
    private void desenharIcone(GraphicsContext gc, Efeito efeito, double cx, double cy, Color cor) {
        gc.setStroke(cor);
        gc.setFill(cor);
        gc.setLineWidth(2);

        switch (efeito) {
            case VELOCIDADE:
                for (double dx : new double[]{-5, 2}) {
                    gc.strokePolyline(
                            new double[]{cx + dx - 3, cx + dx + 4, cx + dx - 3},
                            new double[]{cy - 7, cy, cy + 7}, 3);
                }
                break;
            case SPRINT:
                gc.fillPolygon(
                        new double[]{cx + 2, cx - 6, cx - 1, cx - 3, cx + 6, cx + 1},
                        new double[]{cy - 10, cy + 1, cy + 1, cy + 10, cy - 2, cy - 2}, 6);
                break;
            case ROTACAO:
                gc.strokeArc(cx - 8, cy - 8, 16, 16, 40, 280, ArcType.OPEN);
                gc.fillPolygon(
                        new double[]{cx + 2, cx + 10, cx + 9},
                        new double[]{cy - 8, cy - 8, cy - 1}, 3);
                break;
            case LUZ:
                gc.strokeOval(cx - 10, cy - 5, 20, 10);
                gc.fillOval(cx - 3, cy - 3, 6, 6);
                break;
            default: // NENHUM (nó raiz)
                gc.strokePolygon(
                        new double[]{cx, cx + 8, cx, cx - 8},
                        new double[]{cy - 9, cy, cy + 9, cy}, 4);
                gc.fillOval(cx - 2.5, cy - 2.5, 5, 5);
                break;
        }
    }

    private void desenharPainel(GraphicsContext gc, double w, double h) {
        double px = 28;
        double py = h - 82;
        double pw = w - 56;
        double ph = 58;

        gc.setFill(Color.rgb(14, 11, 14, 0.92));
        gc.fillRoundRect(px, py, pw, ph, 10, 10);
        gc.setStroke(Color.rgb(222, 184, 80, 0.45));
        gc.setLineWidth(1.5);
        gc.strokeRoundRect(px, py, pw, ph, 10, 10);

        gc.setTextAlign(TextAlignment.LEFT);
        if (sobMouse != null) {
            Habilidade s = sobMouse;

            String estado;
            Color corEstado;
            if (s.estaNoMaximo()) {
                estado = "NÍVEL MÁXIMO";
                corEstado = OURO;
            } else if (!s.prerequisitosAtendidos()) {
                estado = "BLOQUEADA";
                corEstado = Color.GRAY;
            } else if (arvore.podeEvoluir(s)) {
                estado = "DISPONÍVEL";
                corEstado = Color.WHITE;
            } else {
                estado = "SEM PONTOS";
                corEstado = Color.SALMON;
            }

            gc.setFill(Color.rgb(240, 232, 220));
            gc.setFont(Font.font("Serif", FontWeight.BOLD, 16));
            gc.fillText(s.getNome() + "   Nv " + s.getNivelAtual() + "/" + s.getNivelMaximo()
                    + "   •   custo " + s.getCusto(), px + 14, py + 23);

            gc.setFill(Color.rgb(185, 175, 165));
            gc.setFont(Font.font("Serif", 13));
            String bonus = s.getBonusPorNivel() > 0
                    ? "   [+" + Math.round(s.getBonusPorNivel() * 100) + "% "
                      + s.getEfeito().getDescricao() + " por nível]"
                    : "";
            gc.fillText(s.getDescricao() + bonus, px + 14, py + 44);

            gc.setTextAlign(TextAlignment.RIGHT);
            gc.setFill(corEstado);
            gc.setFont(Font.font("Serif", FontWeight.BOLD, 13));
            gc.fillText(estado, px + pw - 14, py + 23);
        } else if (!aviso.isEmpty()) {
            gc.setFill(Color.SALMON);
            gc.setFont(Font.font("Serif", FontWeight.BOLD, 14));
            gc.fillText(aviso, px + 14, py + 34);
        } else {
            gc.setFill(Color.rgb(140, 130, 120));
            gc.setFont(Font.font("Serif", 14));
            gc.fillText("Passe o mouse sobre uma habilidade para ver os detalhes.",
                    px + 14, py + 34);
        }

        // Aviso de erro aparece junto do painel mesmo com o mouse em cima de um nó
        if (sobMouse != null && !aviso.isEmpty()) {
            gc.setTextAlign(TextAlignment.RIGHT);
            gc.setFill(Color.SALMON);
            gc.setFont(Font.font("Serif", 12));
            gc.fillText(aviso, px + pw - 14, py + 44);
        }

        // Dica de controles
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setFill(Color.rgb(120, 112, 105));
        gc.setFont(Font.font("Serif", 12));
        gc.fillText("TAB fechar   •   R resetar   •   clique para evoluir", w / 2, h - 22);
    }
}
