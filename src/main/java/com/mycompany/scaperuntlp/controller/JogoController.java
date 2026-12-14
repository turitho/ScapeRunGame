package com.mycompany.scaperuntlp.controller;

import com.mycompany.scaperuntlp.model.*;
import com.mycompany.scaperuntlp.view.JogoView;
import javafx.animation.AnimationTimer;
import static com.mycompany.scaperuntlp.view.SomCasa.Efeito.*;
import javafx.beans.value.ChangeListener;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.layout.VBox;
import static javafx.scene.input.KeyCode.*;

public class JogoController {
    @FXML private JogoView mundo;
    @FXML private VBox pausa;
    @FXML private javafx.scene.control.Slider volume;
    @FXML private javafx.scene.control.Label audio;
    private double distanciaPasso;
    private boolean avisouAudio;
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
        mundo.modoAutomatico();
        mundo.ampliarHud(nav.hudAmpliado);
        volume.setValue(nav.volume);
        som.volume(nav.volume);
        if(nav.mudo)som.alternar();
        volume.valueProperty().addListener((o,a,b)->{
            nav.volume=b.doubleValue();
            som.volume(nav.volume);
            audio.setText(som.estado());
        });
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
        audio.setText(som.estado());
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
        if(input.consumirAcao(V)){nav.mudo=!som.alternar();estado.avisar(som.estado());}
        if(som.indisponivel()!=avisouAudio){
            avisouAudio=som.indisponivel();
            estado.avisar(avisouAudio?"Sem saída de áudio. Reconecte o dispositivo.":som.estado());
        }
        estado.mapa.animarPortas(Math.min(.1,dt),estado.jogador,estado.inimigoPresente()?estado.inimigo:null);
        if(input.consumirAcao(F1)){
            nav.hudAmpliado=!nav.hudAmpliado;
            mundo.ampliarHud(nav.hudAmpliado);
        }
        if(input.consumirAcao(F2)) mundo.diagnostico();
        if (input.consumirAcao(ESCAPE)) { pausar(); return; }
        if (input.consumirAcao(I)) { inventario(); return; }
        if (input.consumirAcao(L)) { loja(); return; }
        if (input.consumirAcao(M)) planta = !planta;
        if (input.consumirAcao(Q)) { mundo.alternarLanterna(); som.emitir(LANTERNA); }
        if (input.consumirAcao(F3)) { mundo.alternarQualidade(); estado.avisar(mundo.qualidade()); }
        if (input.consumirAcao(F4)) { mundo.modoAutomatico(); estado.avisar(mundo.qualidade()); }
        estado.avancar(dt);
        if (estado.resultado() != null) { nav.concluir(estado.resultado().fim()); return; }
        Jogador j = estado.jogador;
        double dx = input.consumirMovimentoMouseX(), dy = input.consumirMovimentoMouseY();
        boolean usar = input.consumirInteracao(), espaco = input.consumirAcao(SPACE);
        boolean fechar = input.consumirAcao(F);
        boolean moeda=input.consumirAcao(R), furtivo=input.pressionada(CONTROL);
        int geradoresAntes=estado.geradores();
        int numero = 0;
        for (int k=0; k<9; k++)
            if (input.consumirAcao(NUMEROS[k]) | input.consumirAcao(NUMPAD[k])) numero = k+1;
        MapaJogo anteriorMapa = estado.mapa;
        if (estado.painel()!=null) {
            if (usar) estado.fecharPainel();
            else if (numero != 0) {
                estado.digitar(numero);
                som.emitir(estado.painel()==null?TRINCO:TECLA);
            }
            if (estado.ouvir()) {som.emitir(ERRO); ia.investigar(j.getX(),j.getY());}
        } else if (estado.reparando()) {
            if(estado.tipoReparo()==GameState.Reparo.MOTOR){
                boolean ligado=input.pressionada(E);
                if(fechar)estado.cancelarReparo();
                else estado.acelerar(ligado,Math.min(.1,dt));
                proximoRuido-=dt;
                if(ligado && estado.rotacao()>.25 && proximoRuido<=0 && estado.inimigoPresente()
                        && ia.distanciaJogador()<4+12*estado.rotacao()){
                    proximoRuido=1;
                    ia.investigar(j.getX(),j.getY());
                }
            }else if (usar) estado.cancelarReparo();
            else if(estado.tipoReparo()==GameState.Reparo.BIBLIOTECA && numero>=1 && numero<=3){
                if(estado.chave(numero)){som.emitir(ERRO);if(estado.inimigoPresente())ia.investigar(j.getX(),j.getY());}
                else som.emitir(TECLA);
            }
            else if (espaco && estado.tipoReparo()==GameState.Reparo.OFICINA) {
                if(estado.testarReparo()){ som.emitir(ERRO);ia.investigar(j.getX(),j.getY()); }
                else som.emitir(REPARO);
            }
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
            distanciaPasso+=Math.hypot(x-j.getX(),y-j.getY());
            if(distanciaPasso>1.12){
                distanciaPasso-=1.12;
                som.andar(corrida?1:furtivo?.18:.58);
            }
            proximoRuido -= dt;
            if (corrida && (x!=j.getX() || y!=j.getY()) && proximoRuido<=0 && estado.inimigoPresente()) {
                proximoRuido = 1;
                if (ia.distanciaJogador()<(estado.mapa.piso(x,y)==MapaJogo.Piso.TAPETE?9:16)) ia.investigar(j.getX(),j.getY());
            }
            if (usar) {
                var porta=estado.mapa.portaNaMira(j);
                var alvo = movimento.getAlvoInteracao();
                if(porta!=null){
                    boolean fecharPorta=porta.aberta();
                    if(fecharPorta && !porta.fechar(j,estado.inimigoPresente()?estado.inimigo:null))
                        estado.avisar("Passagem ocupada. Afaste-se para fechar.");
                    else {
                        if(!fecharPorta) porta.abrirDe(j.getX(),j.getY());
                        som.porta(porta,j,fecharPorta,furtivo);
                        if(!furtivo && estado.inimigoPresente() && ia.distanciaJogador()<7
                                && estado.inimigo.getEstado()!=Inimigo.Estado.PERSEGUINDO)
                            ia.investigar(porta.x()+.5,porta.y()+.5);
                    }
                } else if (j.isEscondido() || (alvo != null && (alvo.getTipo() == TipoObjeto.ARMARIO
                        || alvo.getTipo() == TipoObjeto.CAMA))) {
                    boolean viu=alvo!=null && alvo.getTipo()==TipoObjeto.ARMARIO && !j.isEscondido()
                            && estado.inimigoPresente() && ia.podeVer(mundo.iluminado(),furtivo);
                    double entradaX=j.getX(), entradaY=j.getY();
                    movimento.interagir();
                    if(viu && j.isEscondido())ia.viuEntrar(alvo,entradaX,entradaY);
                    som.ranger();
                } else if(alvo!=null) {
                    estado.interagir(alvo);
                    switch(alvo.getTipo()){
                        case MESA, ANOTACAO -> som.emitir(PAPEL);
                        case ESCADA -> som.emitir(ESCADA);
                        case ESTANTE -> som.metal();
                        case PORTA_PRINCIPAL, COFRE, GERADOR -> som.emitir(TRINCO);
                        default -> { }
                    }
                }
                planta = false;
            }
            if (fechar) movimento.fecharArmario();
            String msg = movimento.consumirMensagem();
            if (!msg.isEmpty()) estado.avisar(msg);
        }
        if(estado.geradores()>geradoresAntes)som.emitir(GERADOR);
        if (estado.noFinal()) { nav.desafio(); return; }
        if (anteriorMapa != estado.mapa) {
            movimento = new JogadorController(j,estado.mapa,input);
            ia = new InimigoController(estado.inimigo,j,estado.mapa);
            ia.investigar(j.getX(),j.getY());
        }
        if (estado.inimigoPresente()) ia.atualizar(Math.min(dt,.1),mundo.iluminado(),furtivo);
        var ouvida=ia.consumirPorta();
        if(ouvida!=null && Math.hypot(ouvida.x()+.5-j.getX(),ouvida.y()+.5-j.getY())<10) som.porta(ouvida,j,false,false);
        var i=estado.inimigo;
        som.maquinas(estado.mapa,j);
        som.ambiente(estado.mapa,j,i,estado.tipoReparo()==GameState.Reparo.MOTOR && input.pressionada(E)
                ?.24+.76*estado.rotacao():0);
        som.atualizar(estado.inimigoPresente()?ia.distanciaJogador():30,
                Math.atan2(i.getY()-j.getY(),i.getX()-j.getX())-j.getAngulo(),(int)(i.passos()/Math.PI));
        if(estado.inimigoPresente() && ia.inspecionouArmario()){
            j.sairDoArmario();
            estado.avisar("Ele viu você entrar no armário.");
            if(estado.capturar())ia.afastar();
            else {som.captura();fimCaptura=.84;return;}
        } else if (estado.inimigoPresente() && ia.alcancou()) {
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
