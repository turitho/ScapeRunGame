package com.mycompany.scaperuntlp.view;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

public final class PortaoView extends Canvas {
    private double progresso;
    public PortaoView(){ super(536,360); desenhar(0,0,false); }
    public double abertura(){return progresso;}
    public void desenhar(int travas,double dt,boolean erro){
        progresso=Math.min(travas,progresso+dt*1.8);
        GraphicsContext g=getGraphicsContext2D();
        g.setFill(Color.web("#19272b"));g.fillRect(0,0,536,360);
        g.setFill(Color.web("#667c7d"));g.fillRect(34,42,468,277);
        g.setFill(Color.web("#343f40"));g.fillRect(34,209,468,110);
        g.setFill(Color.web("#253137"));
        for(int i=0;i<21;i++){
            int x=34+i*22;
            g.fillPolygon(new double[]{x-16,x+9,x+31},new double[]{214,85+i*37%65,214},3);
        }
        double subida=progresso<=1?0:progresso<=2?(progresso-1)*28:28+(progresso-2)*245;
        g.save();g.beginPath();g.rect(34,42,468,277);g.clip();g.translate(0,-subida);
        for(int i=0;i<14;i++){
            double y=42+i*20;
            g.setFill(Color.web(i%3==0?"#505957":"#47504e"));g.fillRect(34,y,468,20);
            g.setFill(Color.web("#262e2f"));g.fillRect(34,y+16,468,4);
            g.setFill(Color.web("#849086"));g.fillRect(34,y,468,1);
        }
        g.restore();
        for(int k=0;k<3;k++){
            double y=65+k*94;
            double deslocamento=Math.min(1,Math.max(0,progresso-k))*38;
            g.setFill(Color.web("#151d1c"));g.fillRect(9,y,51,33);
            g.setFill(Color.web("#b59966"));g.fillRoundRect(14-deslocamento,y+9,83,11,4,4);
            g.setFill(Color.web(erro && k==travas?"#ff674f":k<travas?"#95d79c":"#ce9c60"));
            g.fillOval(17,y+22,7,7);
        }
        g.setFill(Color.web("#a29f8d"));g.fillRect(30,318,478,4);
    }
}
