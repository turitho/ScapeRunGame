package com.mycompany.scaperuntlp.controller;

import com.mycompany.scaperuntlp.model.*;
import com.mycompany.scaperuntlp.view.JogoView;
import javafx.animation.AnimationTimer;
import javafx.beans.value.ChangeListener;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.layout.VBox;
import static javafx.scene.input.KeyCode.*;

public class JogoController {
    @FXML private JogoView mundo;
    @FXML private VBox pausa;
    private final Navegador nav;
    private final GameState estado;
    private final InputController input = new InputController();
    private JogadorController movimento;
    private InimigoController ia;
    private double proximoRuido, fimCaptura;
    private final com.mycompany.scaperuntlp.view.SomCasa som=new com.mycompany.scaperuntlp.view.SomCasa();
    private static final javafx.scene.input.KeyCode[] NUMEROS =
            {DIGIT1,DIGIT2,DIGIT3,DIGIT4,DIGIT5,DIGIT6,DIGIT7,DIGIT8,DIGIT9};
    private static final javafx.scene.input.KeyCode[] NUMPAD =
            {NUMPAD1,NUMPAD2,NUMPAD3,NUMPAD4,NUMPAD5,NUMPAD6,NUMPAD7,NUMPAD8,NUMPAD9};
    private final ChangeListener<Boolean> foco = (obs, antes, ativo) -> {
        if (!ativo) pausar();
    };
    private final AnimationTimer loop = new AnimationTimer() {
        @Override public void handle(long agora) { quadro(agora); }
    };
    private Scene cena;
    private long anterior, inicio;
    private int quadros;
    private boolean planta, ativo;

    public JogoController(Navegador nav) {
        this.nav = nav;
        estado = nav.partida;
        movimento = new JogadorController(estado.jogador, estado.mapa, input);
        ia = new InimigoController(estado.inimigo, estado.jogador, estado.mapa);
    }

    void iniciar(Scene cena) {
        this.cena = cena;
        som.iniciar();
        input.conectar(cena);
        nav.palco.focusedProperty().addListener(foco);
        mundo.desenhar(estado, null, false);
        retomar();
    }

    private void suspender() {
        som.ativar(false);
        ativo = false;
        loop.stop();
        input.ativar(false);
    }

    void encerrar() {
        som.close();
        suspender();
        nav.palco.focusedProperty().removeListener(foco);
    }

    void pausar() {
        if (!ativo || fimCaptura>0) return;
        suspender();
        pausa.setVisible(true);
    }

    @FXML void retomar() {
        if (nav.palco.getScene() != cena) nav.palco.setScene(cena);
        pausa.setVisible(false);
        mundo.requestFocus();
        input.ativar(true);
        anterior = inicio = quadros = 0;
        som.ativar(true);
        ativo = true;
        loop.start();
    }

    @FXML private void desistir() { nav.concluir(Resultado.Fim.DESISTENCIA); }
    @FXML private void inventario() { suspender(); nav.inventario(); }
    @FXML private void loja() { suspender(); nav.loja(); }

    private void quadro(long agora) {
        if (!ativo) return;
        if (anterior == 0) { anterior = inicio = agora; return; }
        double dt = (agora - anterior) / 1e9;
        anterior = agora;
        if(fimCaptura>0){
            fimCaptura-=dt;
            mundo.captura(Math.max(0,fimCaptura));
            if(fimCaptura<=0) nav.concluir(Resultado.Fim.CAPTURA);
            return;
        }
        if(input.consumirAcao(V)) estado.avisar(som.alternar()?"Som ligado":"Som desligado");
        if(input.consumirAcao(F2)) mundo.diagnostico();
        if (input.consumirAcao(ESCAPE)) { pausar(); return; }
        if (input.consumirAcao(I)) { inventario(); return; }
        if (input.consumirAcao(L)) { loja(); return; }
        if (input.consumirAcao(M)) planta = !planta;
        if (input.consumirAcao(Q)) mundo.alternarLanterna();
        if (input.consumirAcao(F3)) { mundo.alternarQualidade(); estado.avisar(mundo.qualidade()); }
        estado.avancar(dt);
        if (estado.resultado() != null) { nav.concluir(estado.resultado().fim()); return; }
        Jogador j = estado.jogador;
        double dx = input.consumirMovimentoMouseX(), dy = input.consumirMovimentoMouseY();
        boolean usar = input.consumirInteracao(), espaco = input.consumirAcao(SPACE);
        boolean fechar = input.consumirAcao(F);
        boolean moeda=input.consumirAcao(R), furtivo=input.pressionada(CONTROL);
        if(usar || fechar) som.ranger();
        int numero = 0;
        for (int k=0; k<9; k++)
            if (input.consumirAcao(NUMEROS[k]) | input.consumirAcao(NUMPAD[k])) numero = k+1;
        MapaJogo anteriorMapa = estado.mapa;
        if (estado.painel()!=null) {
            if (usar) estado.fecharPainel();
            else if (numero != 0) estado.digitar(numero);
            if (estado.ouvir()) ia.investigar(j.getX(),j.getY());
        } else if (estado.reparando()) {
            if (usar) estado.cancelarReparo();
            else if (espaco && estado.testarReparo()) ia.investigar(j.getX(),j.getY());
        } else {
            if (!j.isEscondido()) {
                j.girar(dx * .0025);
                j.inclinar(-dy * .0025);
            }
            double x = j.getX(), y = j.getY();
            boolean andando=input.pressionada(W)||input.pressionada(A)||input.pressionada(S)||input.pressionada(D)
                    ||input.pressionada(UP)||input.pressionada(DOWN)||input.pressionada(LEFT)||input.pressionada(RIGHT);
            boolean corrida = estado.correr(andando && !furtivo && input.pressionada(SHIFT) && !j.isEscondido(),dt);
            if(moeda && !j.isEscondido()){
                double[] alvo=estado.distrair();
                if(alvo!=null){
                    som.metal();
                    if(estado.inimigoPresente() && estado.inimigo.getEstado()!=Inimigo.Estado.PERSEGUINDO)
                        ia.investigar(alvo[0],alvo[1]);
                }
            }
            movimento.atualizar(Math.min(dt, .1) * (corrida ? 1.48 : furtivo ? .52 : 1));
            proximoRuido -= dt;
            if (corrida && (x!=j.getX() || y!=j.getY()) && proximoRuido<=0 && estado.inimigoPresente()) {
                proximoRuido = 1;
                if (ia.distanciaJogador()<16) ia.investigar(j.getX(),j.getY());
            }
            if (usar) {
                var alvo = movimento.getAlvoInteracao();
                if (j.isEscondido() || (alvo != null && (alvo.getTipo() == TipoObjeto.ARMARIO
                        || alvo.getTipo() == TipoObjeto.CAMA))) movimento.interagir();
                else estado.interagir(alvo);
                planta = false;
            }
            if (fechar) movimento.fecharArmario();
            String msg = movimento.consumirMensagem();
            if (!msg.isEmpty()) estado.avisar(msg);
        }
        if (estado.noFinal()) { nav.desafio(); return; }
        if (anteriorMapa != estado.mapa) {
            movimento = new JogadorController(j,estado.mapa,input);
            ia = new InimigoController(estado.inimigo,j,estado.mapa);
            ia.investigar(j.getX(),j.getY());
        }
        if (estado.inimigoPresente()) ia.atualizar(Math.min(dt,.1),mundo.iluminado(),furtivo);
        var i=estado.inimigo;
        som.atualizar(estado.inimigoPresente()?ia.distanciaJogador():30,
                Math.atan2(i.getY()-j.getY(),i.getX()-j.getX())-j.getAngulo(),(int)(i.passos()/Math.PI));
        if (estado.inimigoPresente() && ia.alcancou()) {
            if (estado.capturar()) ia.afastar();
            else { som.captura(); fimCaptura=.84; return; }
        }
        quadros++;
        if (agora - inicio >= 600_000_000) {
            mundo.atualizarFps(quadros * 1e9 / (agora - inicio));
            inicio = agora;
            quadros = 0;
        }
        mundo.desenhar(estado, movimento.getAlvoInteracao(), planta);
    }
}
