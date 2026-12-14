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
    @FXML private com.mycompany.scaperuntlp.view.PortaoView portao;
    @FXML private Button sair;
    private final com.mycompany.scaperuntlp.view.SomCasa som=new com.mycompany.scaperuntlp.view.SomCasa();
    private double sinalErro,tempoAberto;
    private boolean terminou;
    private final AnimationTimer relogio = new AnimationTimer() {
        private long anterior;
        @Override public void handle(long agora) {
            double dt=anterior==0?0:(agora-anterior)/1e9;
            nav.partida.avancar(dt);
            sinalErro=Math.max(0,sinalErro-dt);
            portao.desenhar(puzzle.rodada(),Math.min(.12,dt),sinalErro>0);
            som.chuva(Math.max(0,(portao.abertura()-1)/2));
            if(portao.abertura()>=3)tempoAberto+=dt;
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
            b.setPrefSize(62,43);
            b.setOnAction(e -> digitar(n));
            teclado.add(b, i%3, i/3);
        }
    }

    void iniciar() {
        som.volume(nav.volume);
        if(nav.mudo)som.alternar();
        som.ativar(true);
        som.iniciar();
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
        if(nav.partida.resultado()!=null)return;
        int rodada=puzzle.rodada(),erros=puzzle.erros();
        puzzle.digitar(n);
        if(puzzle.erros()>erros){sinalErro=.45;som.emitir(com.mycompany.scaperuntlp.view.SomCasa.Efeito.ERRO);}
        else if(puzzle.rodada()>rodada) {
            som.emitir(com.mycompany.scaperuntlp.view.SomCasa.Efeito.TRINCO);
            if(puzzle.resolvido())som.ranger();
        } else som.emitir(com.mycompany.scaperuntlp.view.SomCasa.Efeito.TECLA);
        nav.partida.avancar(0);
        atualizar();
    }

    private void atualizar() {
        if(terminou)return;
        if (nav.partida.resultado() != null) {
            if(puzzle.resolvido() && tempoAberto<.9){
                teclado.setDisable(true);sair.setDisable(true);status.setText("As três travas abriram");
                ordem.setText("Saída liberada");entrada.setText("●   ●   ●");return;
            }
            finalizar(nav.partida.resultado().fim());return;
        }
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
        som.close();
        nav.concluir(fim);
    }
}
