package com.mycompany.scaperuntlp.controller;

import com.mycompany.scaperuntlp.model.Jogador;
import com.mycompany.scaperuntlp.model.Inimigo;
import com.mycompany.scaperuntlp.model.MapaJogo;
import com.mycompany.scaperuntlp.model.ObjetoMapa;
import com.mycompany.scaperuntlp.view.JogoView;
import javafx.animation.AnimationTimer;
import com.mycompany.scaperuntlp.prototipo.Renderizar;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;

/** Mantém o ciclo de jogo no Controller existente (sem alterar o MVC). */
public class JogoController {

    private static final double SENSIBILIDADE_MOUSE_HORIZONTAL = 0.0025;
    private static final double SENSIBILIDADE_MOUSE_VERTICAL = 0.0025;

    private final InputController input = new InputController();
    private final Jogador jogador = new Jogador();
    private final MapaJogo mapa = new MapaJogo();
    private final Inimigo inimigo = new Inimigo();

    private final InimigoController inimigoController =
            new InimigoController(inimigo, jogador, mapa);

    private final JogadorController jogadorController =
            new JogadorController(jogador, mapa, input);

    private final JogoView view;

    private String mensagem = "";
    private double tempoMensagem;

    private long inicioContagemFps;
    private int quadrosNoIntervalo;

    // Estado da lanterna
    private boolean lanternaLigada = false;

    public JogoController(JogoView view) {
        this.view = view;
    }

    public void iniciar(Scene cena) {

        input.conectar(cena);

        view.desenhar(jogador, mapa, null, "");

        new AnimationTimer() {
            private long anterior;

            @Override
            public void handle(long agora) {

                if (anterior == 0) {
                    anterior = agora;
                    return;
                }

                double dt = Math.min(
                        (agora - anterior) / 1_000_000_000.0, 0.05
                );

                anterior = agora;

                double deltaMouseX = input.consumirMovimentoMouseX();
                double deltaMouseY = input.consumirMovimentoMouseY();

                if (!jogador.isEscondido()) {
                    jogador.girar(
                            deltaMouseX * SENSIBILIDADE_MOUSE_HORIZONTAL
                    );

                    jogador.inclinar(
                            -deltaMouseY * SENSIBILIDADE_MOUSE_VERTICAL
                    );
                }

                if (input.consumirInteracao()) {
                    jogadorController.interagir();
                }

                if (input.consumirAcao(KeyCode.F)) {
                    jogadorController.fecharArmario();
                }

                // Q liga e desliga a lanterna
                if (input.consumirAcao(KeyCode.Q)) {
                    lanternaLigada = !lanternaLigada;
                    view.alternarLanterna();
                }

                // F3 troca a qualidade interna
                if (input.consumirAcao(KeyCode.F3)) {
                    view.alternarQualidade();
                }

                jogadorController.atualizar(dt);
                inimigoController.atualizar(dt);

                String novidade = jogadorController.consumirMensagem();

                if (!novidade.isEmpty()) {
                    mensagem = novidade;
                    tempoMensagem = 3.0;
                }

                tempoMensagem = Math.max(0, tempoMensagem - dt);

                if (inicioContagemFps == 0) {
                    inicioContagemFps = agora;
                }

                quadrosNoIntervalo++;

                double segundos =
                        (agora - inicioContagemFps) / 1_000_000_000.0;

                if (segundos >= 0.6) {
                    view.atualizarFps(quadrosNoIntervalo / segundos);
                    quadrosNoIntervalo = 0;
                    inicioContagemFps = agora;
                }

                ObjetoMapa alvo = jogadorController.getAlvoInteracao();

                view.desenhar(
                        jogador,
                        mapa,
                        alvo,
                        tempoMensagem > 0 ? mensagem : "",
                        inimigo
                );
            }
        }.start();
    }
}