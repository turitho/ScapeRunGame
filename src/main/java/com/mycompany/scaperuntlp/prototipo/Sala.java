package com.mycompany.scaperuntlp.prototipo;

import com.mycompany.scaperuntlp.model.ArvoreHabilidades;
import com.mycompany.scaperuntlp.model.Habilidade.Efeito;
import com.mycompany.scaperuntlp.view.ArvoreHabilidadesView;
import com.mycompany.scaperuntlp.view.MenuView;
import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.util.HashSet;
import java.util.Set;

public class Sala extends Application {

    private final Set<KeyCode> teclas = new HashSet<>();

    private Eixos jogador;
    private Renderizar renderizador;

    private ArvoreHabilidades arvore;
    private ArvoreHabilidadesView arvoreView;
    private GraphicsContext hud;
    private double tempoVivo = 0;
    private double proximoPonto = 20; // ganha 1 ponto a cada 20s

    private MenuView menu;
    private Scene cena;
    private StackPane jogoRoot;
    private Canvas canvas;
    private boolean jogando = false;   // false = menu na tela, jogo pausado

    @Override
    public void start(Stage stage) {

        canvas = new Canvas(800, 600);

        jogador = new Eixos();
        renderizador = new Renderizar(canvas);

        arvore = ArvoreHabilidades.criarPadrao(5);
        arvoreView = new ArvoreHabilidadesView(arvore, 800, 600);
        arvoreView.setVisible(false);

        Canvas hudCanvas = new Canvas(800, 600);
        hudCanvas.setMouseTransparent(true);
        hud = hudCanvas.getGraphicsContext2D();

        jogoRoot = new StackPane(canvas, hudCanvas, arvoreView);

        menu = new MenuView(800, 600, this::iniciarJogo, Platform::exit);
        cena = new Scene(menu, 800, 600);

        cena.setOnKeyPressed(event -> {
            if (!jogando) {
                return; // com o menu aberto, quem trata as teclas é o MenuView
            }
            if (event.getCode() == KeyCode.ESCAPE) {
                if (arvoreView.isVisible()) {
                    alternarArvore();
                } else {
                    voltarAoMenu();
                }
                return;
            }
            if (event.getCode() == KeyCode.TAB) {
                alternarArvore();
                event.consume();
                return;
            }
            if (event.getCode() == KeyCode.R && arvoreView.isVisible()) {
                arvoreView.resetar();
                return;
            }
            teclas.add(event.getCode());
        });

        cena.setOnKeyReleased(event ->
                teclas.remove(event.getCode())
        );

        stage.setTitle("Jogo de Terror - Protótipo");
        stage.setScene(cena);
        stage.setResizable(false);
        stage.show();

        canvas.setFocusTraversable(true);
        menu.requestFocus();

        new AnimationTimer() {

            private long tempoAnterior = 0;

            @Override
            public void handle(long agora) {

                if (tempoAnterior == 0 || !jogando) {
                    // Menu aberto (ou primeiro frame): não simula nem desenha o jogo
                    tempoAnterior = agora;
                    return;
                }

                double dt = (agora - tempoAnterior) / 1_000_000_000.0;
                tempoAnterior = agora;

                dt = Math.min(dt, 0.05);

                if (!arvoreView.isVisible()) {
                    tempoVivo += dt;
                    if (tempoVivo >= proximoPonto) {
                        proximoPonto += 20;
                        arvore.darPontos(1);
                    }
                    atualizar(dt);
                }
                renderizador.desenhar(jogador);
                desenharHud();
            }

        }.start();
    }

    private void iniciarJogo() {
        jogando = true;
        teclas.clear();
        menu.setJogoEmAndamento(true);
        cena.setRoot(jogoRoot);
        canvas.requestFocus();
    }

    private void voltarAoMenu() {
        jogando = false;
        teclas.clear();
        cena.setRoot(menu);
        menu.mostrarMenuPrincipal();
    }

    private void alternarArvore() {
        boolean abrir = !arvoreView.isVisible();
        arvoreView.setVisible(abrir);
        teclas.clear();
        if (abrir) {
            arvoreView.desenhar();
        }
    }

    private void desenharHud() {
        hud.clearRect(0, 0, 800, 600);
        hud.setFill(Color.WHITE);
        hud.fillText("TAB: habilidades   |   Pontos: "
                + arvore.getPontosDisponiveis(), 12, 20);
    }

    /** Aplica os bônus da árvore de habilidades aos atributos do jogador. */
    private void aplicarHabilidades() {
        boolean correndo = teclas.contains(KeyCode.SHIFT);
        double sprint = correndo ? 1.0 + arvore.getBonus(Efeito.SPRINT) : 1.0;

        jogador.velocidade = Eixos.VELOCIDADE_BASE
                * (1.0 + arvore.getBonus(Efeito.VELOCIDADE))
                * sprint;
        jogador.velocidadeRotacao = Eixos.ROTACAO_BASE
                * (1.0 + arvore.getBonus(Efeito.ROTACAO));
        jogador.luz = arvore.getBonus(Efeito.LUZ);
    }

    private void atualizar(double dt) {

        aplicarHabilidades();

        double direcao = 0;

        if (teclas.contains(KeyCode.W)) direcao += 1;
        if (teclas.contains(KeyCode.S)) direcao -= 1;

        if (teclas.contains(KeyCode.LEFT)) {
            jogador.angulo -= jogador.velocidadeRotacao * dt;
        }

        if (teclas.contains(KeyCode.RIGHT)) {
            jogador.angulo += jogador.velocidadeRotacao * dt;
        }

        double dx = Math.cos(jogador.angulo)
                * direcao * jogador.velocidade * dt;

        double dy = Math.sin(jogador.angulo)
                * direcao * jogador.velocidade * dt;

        double margem = 0.20;

        if (!renderizador.parede(
                jogador.x + dx + Math.signum(dx) * margem,
                jogador.y)) {
            jogador.x += dx;
        }

        if (!renderizador.parede(
                jogador.x,
                jogador.y + dy + Math.signum(dy) * margem)) {
            jogador.y += dy;
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}