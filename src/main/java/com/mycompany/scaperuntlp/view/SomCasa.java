package com.mycompany.scaperuntlp.view;

import javax.sound.sampled.*;
import java.util.Random;

/** Mistura PCM estéreo em blocos curtos, sem bloquear o pulso do JavaFX. */
public final class SomCasa implements AutoCloseable {
    private static final int TAXA=22050;
    private volatile boolean rodando=true, ativo, mudo, captura;
    private volatile double risco, lado;
    private volatile int pisada, metal, madeira;
    private final Random vento=new Random(138);
    private int passoAnterior, metalAnterior, madeiraAnterior;
    private double t, fase, sopro, batida=2, passo=2, sino=2, porta=2, susto=2;
    private boolean pegou;

    public void iniciar() {
        Thread audio=new Thread(this::tocar,"Ambiente da casa");
        audio.setDaemon(true);
        audio.start();
    }

    private void tocar() {
        var formato=new AudioFormat(TAXA,16,2,true,false);
        try(SourceDataLine linha=AudioSystem.getSourceDataLine(formato)){
            linha.open(formato,4096);
            linha.start();
            byte[] buf=new byte[1024];
            while(rodando){
                if(!ativo || mudo){
                    if(linha.isRunning()){ linha.stop(); linha.flush(); }
                    Thread.sleep(35);
                    continue;
                }
                if(!linha.isRunning()) linha.start();
                sintetizar(buf);
                linha.write(buf,0,buf.length);
            }
        } catch(LineUnavailableException | IllegalArgumentException | SecurityException e) {
            // Computadores sem dispositivo de saída continuam com os sinais visuais.
        } catch(InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    public void sintetizar(byte[] buf) {
        if(passoAnterior!=pisada){ passoAnterior=pisada; passo=0; }
        if(metalAnterior!=metal){ metalAnterior=metal; sino=0; }
        if(madeiraAnterior!=madeira){ madeiraAnterior=madeira; porta=0; }
        if(captura && !pegou){ susto=0; pegou=true; }
        double r=risco,pan=lado,dt=1.0/TAXA;
        for(int n=0;n+3<buf.length;n+=4){
            double ruido=vento.nextDouble()*2-1;
            sopro+=.018*(ruido-sopro);
            t+=dt; fase+=dt*(.87+1.52*r);
            batida+=dt; passo+=dt; sino+=dt; porta+=dt; susto+=dt;
            if(fase>=1){fase-=1;batida=0;}
            double ar=.010*(Math.sin(259*t)+Math.sin(265*t))+.07*sopro;
            double pulso=.15*r*Math.sin(batida*334)*(Math.exp(-batida*28)
                    +(batida>.135?.7*Math.exp(-30*(batida-.135)):0));
            double passos=passo<.38 ? r*(.14*Math.sin(passo*437)+.14*sopro+.018*ruido)*Math.exp(-passo*13):0;
            double eco=sino<1.2 ? .065*(Math.sin(5200*sino)+Math.sin(8430*sino))*Math.exp(-6*sino):0;
            double ranger=porta<1.2 ? .056*Math.sin(porta*1100+8*Math.sin(porta*32))*Math.exp(-4*porta):0;
            double golpe=susto<.75 ? (.18*ruido+.18*Math.sin(430*susto+42*Math.sin(susto*19)))*Math.exp(-susto*6):0;
            double base=ar+pulso+eco+ranger+golpe;
            pcm(buf,n,base+passos*(1-pan*.8));
            pcm(buf,n+2,base+passos*(1+pan*.8));
        }
    }

    private static void pcm(byte[] b,int i,double v){
        int s=(int)(Math.max(-.65,Math.min(.65,v))*25500);
        b[i]=(byte)s; b[i+1]=(byte)(s>>8);
    }
    public void atualizar(double distancia,double direcao,int passos){
        risco=Math.max(0,1-distancia/13);
        lado=Math.sin(direcao);
        pisada=passos;
    }
    public void metal(){ metal++; }
    public void ranger(){ madeira++; }
    public void captura(){ captura=true; }
    public void ativar(boolean a){ ativo=a; }
    public boolean alternar(){ mudo=!mudo; return !mudo; }
    @Override public void close(){ rodando=false; }
}
