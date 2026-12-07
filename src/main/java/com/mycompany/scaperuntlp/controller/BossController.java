package com.mycompany.scaperuntlp.controller;

import com.mycompany.scaperuntlp.model.*;
import javafx.animation.AnimationTimer;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.GridPane;

public class BossController {
    @FXML private GridPane teclado;
    @FXML private Label ordem, status, pistas, entrada;
    @FXML private ProgressBar barra;
    private final Navegador nav;
    private final Puzzle puzzle;
    private final double limite;
    private boolean terminou;
    private final AnimationTimer relogio = new AnimationTimer() {
        private long anterior;
        @Override public void handle(long agora) {
            if (anterior != 0) nav.partida.avancar((agora - anterior) / 1e9);
            anterior = agora;
            atualizar();
        }
    };

    public BossController(Navegador nav) {
        this.nav = nav;
        puzzle = nav.partida.puzzle;
        limite = puzzle.tempo();
    }

    @FXML private void initialize() {
        pistas.setText(puzzle.pista(0) + "       •       " + puzzle.pista(1) + "       •       " + puzzle.pista(2));
        for (int i=0; i<9; i++) {
            int n = i+1;
            Button b = new Button("" + n);
            b.setPrefSize(92,48);
            b.setOnAction(e -> digitar(n));
            teclado.add(b, i%3, i/3);
        }
    }

    void iniciar() {
        nav.palco.getScene().addEventFilter(KeyEvent.KEY_PRESSED, ev -> {
            if (ev.getCode().isDigitKey() && ev.getText().matches("[1-9]")) {
                digitar(Integer.parseInt(ev.getText()));
                ev.consume();
            }
        });
        atualizar();
        relogio.start();
    }

    private void digitar(int n) {
        if (terminou) return;
        puzzle.digitar(n);
        nav.partida.avancar(0);
        atualizar();
    }

    private void atualizar() {
        if (nav.partida.resultado() != null) { finalizar(nav.partida.resultado().fim()); return; }
        ordem.setText(puzzle.ordem());
        entrada.setText("●  ".repeat(puzzle.indice()) + "○  ".repeat(3-puzzle.indice()));
        status.setText("Trava " + (puzzle.rodada()+1) + " / 3       •       " + (int)Math.ceil(puzzle.tempo())
                + " s       •       Erros " + puzzle.erros() + " / 3");
        barra.setProgress(puzzle.tempo()/limite);
    }

    @FXML void desistir() { finalizar(Resultado.Fim.DESISTENCIA); }

    private void finalizar(Resultado.Fim fim) {
        if (terminou) return;
        terminou = true;
        relogio.stop();
        nav.concluir(fim);
    }
}
