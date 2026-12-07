package com.mycompany.scaperuntlp.view;

import com.mycompany.scaperuntlp.model.*;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.*;

final class HUDView {
    private static final Color OURO = Color.web("#ffce73");
    private static final Color VERDE = Color.web("#81e5b1");
    private static final Color VERMELHO = Color.web("#ff795e");
    private static final Color FUNDO = Color.web("#0a1016", .94);

    void desenhar(GraphicsContext g, GameState e, boolean planta) {
        Jogador j = e.jogador;
        MapaJogo m = e.mapa;
        g.save();
        g.setFont(Font.font("SansSerif",FontWeight.BOLD,14));
        int t=(int)Math.ceil(e.restante());
        g.setFill(Color.web("#e7d8bd"));
        g.fillText(String.format("%02d:%02d",t/60,t%60),24,33);
        g.setFill(Color.web("#baa78c"));
        g.fillText(m.andar()+"   /   "+m.nomeSala(m.sala(j.getX(),j.getY())),91,33);
        g.setTextAlign(TextAlignment.RIGHT);
        g.fillText(e.geradores()+"/3 ligados     •     "+e.fusiveis()+" fusíveis     •     "+e.moedas()+" moedas",934,33);
        if(e.folego()<.99){
            g.setFill(Color.web("#403c38"));g.fillRect(25,606,130,3);
            g.setFill(e.folego()<.35?VERMELHO:OURO);g.fillRect(25,606,130*e.folego(),3);
        }
        if(!e.inimigoPresente() || e.inimigo.getEstado()==Inimigo.Estado.PERSEGUINDO){
            g.setFill(VERMELHO);
            g.fillText(e.inimigoPresente()?"ELE VIU VOCÊ":"PASSOS NA ESCADA",934,59);
        }
        g.setTextAlign(TextAlignment.CENTER);
        if (planta) desenharPlanta(g, e);
        else if (e.painel()!=null) {
            var c = e.painel();
            g.setFill(FUNDO);
            g.fillRoundRect(125,344,710,204,10,10);
            g.setFill(OURO);
            g.fillText("COFRE    /    " + c.destino + "       •       Diário   " + c.pista,480,382);
            g.setFill(Color.WHITE);
            g.fillText(c.regra,480,417);
            g.setFont(Font.font("Monospaced",FontWeight.BOLD,34));
            g.fillText(c.visor(),480,472);
            g.setFont(Font.font("SansSerif",14));
            g.fillText("1 a 9   digitar       •       E   sair       •       Um erro dispara o alarme",480,516);
        } else if (e.reparando()) {
            g.setFill(FUNDO);
            g.fillRoundRect(216, 437, 528, 108, 8, 8);
            g.setFill(Color.WHITE);
            g.fillText("ESPAÇO na faixa verde   •   " + e.acertos() + "/2     |     E cancelar", 480, 470);
            g.setFill(Color.web("#4b515b"));
            g.fillRect(250,494,460,18);
            g.setFill(VERDE);
            g.fillRect(250 + 460 * (e.centro() - e.faixa()/2),494,460*e.faixa(),18);
            g.setFill(Color.WHITE);
            g.fillRect(248 + 460 * e.marcador(),485,4,36);
        } else if (!j.isEscondido()) {
            g.setFill(FUNDO);
            g.setTextAlign(TextAlignment.LEFT);
            g.setFill(OURO);
            g.setFont(Font.font("SansSerif",13));
            g.fillText(e.objetivo(),24,55,390);
        }
        g.restore();
    }

    private void desenharPlanta(GraphicsContext g, GameState e) {
        g.setFill(FUNDO);
        g.fillRoundRect(208,84,544,505,8,8);
        g.setFill(OURO);
        g.fillText("PLANTA    /    " + e.mapa.andar() + "    /    M para fechar",480,114);
        g.save();
        g.translate(280,130);
        for (int y=0; y<40; y++) for (int x=0; x<40; x++) {
            if (e.mapa.celulaParede(x,y)) {
                g.setFill(e.mapa.portao(x,y) ? VERMELHO : Color.web("#49535d"));
                g.fillRect(10*x,10*y,10,10);
            }
        }
        for (ObjetoMapa o : e.mapa.getObjetos()) {
            if (o.getTipo()==TipoObjeto.ESTANTE || o.getTipo()==TipoObjeto.CAIXOTE) continue;
            if (o.getTipo()==TipoObjeto.COFRE || o.getTipo()==TipoObjeto.MESA) {
                double distancia = Math.hypot(o.getCentroX()-e.jogador.getX(),o.getCentroY()-e.jogador.getY());
                if (distancia>4 || o.utilizado()) continue;
            }
            g.setFill(switch (o.getTipo()) {
                case ESCADA -> Color.CYAN;
                case COFRE -> Color.VIOLET;
                case GERADOR -> o.utilizado() ? VERDE : VERMELHO;
                case MESA -> o.utilizado() ? Color.GRAY : OURO;
                case CAMA, ARMARIO -> Color.LIGHTBLUE;
                case SAIDA -> Color.WHITE;
                default -> Color.web("#646976");
            });
            g.fillRect(o.getCentroX()*10-5,o.getCentroY()*10-5,10,10);
        }
        g.setFont(Font.font("SansSerif", 12));
        g.setFill(Color.WHITE);
        for (int i=0;i<9;i++) g.fillText(e.mapa.nomeSala(i), 66+i%3*130, 22+i/3*125);
        g.translate(e.jogador.getX()*10, e.jogador.getY()*10);
        g.rotate(Math.toDegrees(e.jogador.getAngulo()));
        g.setFill(Color.WHITE);
        g.fillPolygon(new double[]{11,-7,-4,-7}, new double[]{0,-7,0,7}, 4);
        g.restore();
        g.setFont(Font.font("SansSerif", FontWeight.BOLD, 13));
        g.setFill(OURO); g.fillText("Diário",255,557);
        g.setFill(VERMELHO); g.fillText("Gerador",325,557);
        g.setFill(Color.LIGHTBLUE); g.fillText("Esconderijo",419,557);
        g.setFill(Color.CYAN); g.fillText("Escada",517,557);
        g.setFill(Color.VIOLET); g.fillText("Cofre",598,557);
        g.setFill(Color.WHITE); g.fillText("Saída",685,557);
    }
}
