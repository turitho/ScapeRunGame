package com.mycompany.scaperuntlp.view;

import javafx.animation.AnimationTimer;
import javafx.scene.canvas.*;
import javafx.scene.paint.*;
import java.util.Random;

/** Cenário do menu desenhado no Canvas, sem necessidade de arquivos externos. */
public class CasaView extends Canvas {
    private final GraphicsContext g = getGraphicsContext2D();
    private final AnimationTimer animacao = new AnimationTimer() {
        private long antes;
        @Override public void handle(long agora) {
            if (agora-antes < 60_000_000) return;
            antes = agora;
            desenhar(agora/1e9);
        }
    };

    public CasaView() {
        super(960,640);
        desenhar(0);
        sceneProperty().addListener((obs, velha, nova) -> {
            if (nova == null) animacao.stop();
            else nova.windowProperty().addListener((prop, a, janela) -> {
                if (janela == null) animacao.stop(); else animacao.start();
            });
        });
    }

    private void desenhar(double tempo) {
        Random rand = new Random(25);
        g.setFill(new RadialGradient(0,0,326,259,435,false,CycleMethod.NO_CYCLE,
                new Stop(0,Color.web("#93795e")),new Stop(.45,Color.web("#364046")),
                new Stop(1,Color.web("#0b1018"))));
        g.fillRect(0,0,960,640);
        g.setFill(Color.web("#f7e7c8",.78)); g.fillOval(255,193,135,135);
        for (int i=0;i<56;i++) {
            g.setFill(Color.web("#202934",rand.nextDouble()*.23));
            g.fillOval(rand.nextInt(550)-160+10*Math.sin(tempo*.1+i),rand.nextInt(350),rand.nextInt(270)+80,rand.nextInt(9)+1);
        }
        for (int i=0;i<54;i++) {
            double x = rand.nextDouble()*610;
            double h = 58+rand.nextDouble()*180;
            pinheiro(x,440,h,"#172124");
        }
        g.setFill(Color.web("#151822")); g.fillRect(0,420,635,220);
        g.fillOval(25,393,570,80);
        g.setFill(Color.web("#10121a"));
        g.fillRect(143,314,281,131); g.fillRect(185,282,24,70);
        g.fillPolygon(new double[]{114,180,383,452},new double[]{333,276,276,333},4);
        g.fillRect(211,303,122,146);
        g.fillPolygon(new double[]{190,272,354},new double[]{311,228,311},3);
        g.setStroke(Color.web("#603035")); g.setLineWidth(3);
        g.strokePolyline(new double[]{190,272,354},new double[]{311,228,311},3);
        for (int i=0; i<3; i++) for (int k=0; k<3; k++) {
            double x=171+100*i, y=352+34*k;
            if (k==2 && i==1) continue;
            if (i==1) y-=52;
            g.setFill(Color.web(i==1 && k==0 ? "#ffc389" : "#8e472d", .62+.24*Math.sin(tempo*1.3+i+k)));
            for(int a=0;a<2;a++) for(int b=0;b<2;b++) g.fillRect(x+a*10,y+b*12,8,10);
        }
        g.setFill(Color.web("#060b11")); g.fillRect(261,395,38,55);
        g.setFill(Color.web("#e88655")); g.fillRect(295,396,3,53);
        g.setFill(Color.web("#39252b")); g.fillPolygon(new double[]{262,299,437,81},new double[]{449,449,640,640},4);
        for (int i=0;i<19;i++) {
            double x = i<10 ? -10+rand.nextDouble()*140 : 430+rand.nextDouble()*190;
            pinheiro(x,527+rand.nextInt(140),230+rand.nextDouble()*320,"#0b1017");
        }
        double nevoa = Math.sin(tempo*.33)*26;
        for(int camada=0;camada<10;camada++){
            double cx=275+nevoa*Math.cos(camada*32);
            double cy=415+camada*11;
            g.setFill(new RadialGradient(0,0,.5,.5,.5,true,CycleMethod.NO_CYCLE,
                    new Stop(0,Color.web("#c1c5c0",.062)),new Stop(1,Color.TRANSPARENT)));
            g.fillOval(cx-368,cy-45,736,91);
        }
        g.setFill(Color.web("#090b0d"));
        double px=287+Math.sin(tempo*.27)*2;
        g.fillOval(px-6,446,12,16);
        g.fillPolygon(new double[]{px-9,px+9,px+14,px-14},new double[]{460,460,494,494},4);
        for(int lado:new int[]{-1,1}){
            g.fillRect(px+lado*6-2,488,4,21);
            g.fillRect(px+lado*12-2,461,4,27);
        }
        for (int i=0;i<90;i++) {
            double x = rand.nextDouble()*590, y = (rand.nextDouble()*640 + tempo*19)%640;
            g.setFill(Color.web("#ffca9a",rand.nextDouble()*.45));
            g.fillOval(x,y,2,2);
        }
        g.setFill(new LinearGradient(0,0,0,640,false,CycleMethod.NO_CYCLE,
                new Stop(0,Color.web("#090e16",.65)),new Stop(.43,Color.TRANSPARENT),
                new Stop(.69,Color.TRANSPARENT),new Stop(1,Color.web("#090e16",.97))));
        g.fillRect(0,0,960,640);
        g.setFill(new LinearGradient(435,0,632,0,false,CycleMethod.NO_CYCLE,
                new Stop(0,Color.TRANSPARENT),new Stop(1,Color.web("#0a1018"))));
        g.fillRect(435,0,525,640);
    }

    private void pinheiro(double x, double y, double h, String cor) {
        g.setFill(Color.web(cor));
        g.fillRect(x-3,y-h*.77,6,h*.77);
        for (int i=0;i<8;i++) {
            double w=h*(.035+.015*i), base=y-h*(.79-.10*i);
            g.fillPolygon(new double[]{x-w,x,x+w},new double[]{base,base-h*.24,base},3);
        }
    }
}
