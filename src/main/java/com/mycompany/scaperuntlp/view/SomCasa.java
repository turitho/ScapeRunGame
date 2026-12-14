package com.mycompany.scaperuntlp.view;

import javax.sound.sampled.*;
import com.mycompany.scaperuntlp.model.*;

public final class SomCasa implements AutoCloseable {
    private static final double[] ONDA=new double[8192];
    static { for(int i=0;i<ONDA.length;i++)ONDA[i]=Math.sin(i*Math.PI*2/ONDA.length); }
    private static double seno(double fase){
        return ONDA[(int)(long)(fase*(8192/(2*Math.PI)))&8191];
    }
    private int taxa=44100;
    private volatile int volume=75;
    private volatile boolean indisponivel;
    private volatile double intensidade,volumePorta=1,panPorta;
    private volatile boolean fechando,escondido;
    private double filtroL,filtroR;
    private volatile int pisadaLocal;
    private int ultimaLocal;
    private double local=1, filtro, chuva, ambiente;
    private volatile double motor, partidaMotor, exterior;
    private volatile boolean abafado;
    private volatile MapaJogo.Piso pisoLocal=MapaJogo.Piso.MADEIRA,pisoInimigo=pisoLocal;
    private double passoFiltrado;
    public void ambiente(MapaJogo mapa,Jogador j,Inimigo i,double aceleracao){
        escondido=j.isEscondido();
        pisoLocal=mapa.piso(j.getX(),j.getY());
        pisoInimigo=mapa.piso(i.getX(),i.getY());
        double dx=j.getX()-i.getX(),dy=j.getY()-i.getY();
        abafado=dx*dx+dy*dy<169 && !mapa.linhaSemParede(j.getX(),j.getY(),i.getX(),i.getY());
        partidaMotor=aceleracao;
    }
    public void chuva(double abertura){exterior=abertura;}
    private double impacto(MapaJogo.Piso piso,double t,double ruido){
        return switch(piso){
            case MADEIRA -> .20*seno(t*640)+.13*filtro;
            case AZULEJO -> .30*seno(t*2450)*Math.exp(-40*t)+.17*ruido;
            case TAPETE -> .10*seno(t*380)+.05*filtro;
        };
    }
    private MapaJogo andarMaquinas;
    private long revisaoMaquinas=-1;
    private final java.util.List<ObjetoMapa> geradoresAtivos=new java.util.ArrayList<>();
    public void maquinas(MapaJogo mapa,Jogador j){
        if(mapa!=andarMaquinas || revisaoMaquinas!=mapa.versaoObjetos()){
            andarMaquinas=mapa;
            revisaoMaquinas=mapa.versaoObjetos();
            geradoresAtivos.clear();
            for(var o:mapa.getObjetos())
                if(o.getTipo()==TipoObjeto.GERADOR && o.utilizado())geradoresAtivos.add(o);
        }
        double intensidade=0;
        for(var o:geradoresAtivos){
            double d=Math.hypot(o.getCentroX()-j.getX(),o.getCentroY()-j.getY());
            intensidade=Math.max(intensidade,1-d/6);
        }
        motor=intensidade;
    }
    private final java.util.concurrent.atomic.AtomicReference<Efeito> pedido=new java.util.concurrent.atomic.AtomicReference<>();
    private Efeito efeito;
    private double idade;
    public enum Efeito { LANTERNA, PAPEL, TECLA, ERRO, GERADOR, TRINCO, ESCADA, REPARO }
    public void emitir(Efeito e){pedido.set(e);}
    public void andar(double forca){intensidade=forca; pisadaLocal++;}
    public void volume(double valor){volume=(int)Math.max(0,Math.min(100,valor));}
    public boolean indisponivel(){return indisponivel;}
    public String estado(){
        return indisponivel?"Sem saída de áudio":mudo?"Som desligado":"Som ligado • "+volume+"%";
    }
    private volatile boolean rodando=true, ativo, mudo, captura;
    private volatile double risco, lado;
    private volatile int pisada, metal, madeira;
    private int semente=138;
    private double ruido(){
        int x=semente;
        x^=x<<13; x^=x>>>17; x^=x<<5;
        semente=x;
        return x*0x1.0p-31;
    }
    private int passoAnterior, metalAnterior, madeiraAnterior;
    private double t, fase, sopro, batida=2, passo=2, sino=2, porta=2, susto=2;
    private boolean pegou;

    public void iniciar() {
        Thread audio=new Thread(this::tocar,"Ambiente da casa");
        audio.setDaemon(true);
        audio.start();
    }

    private SourceDataLine abrir() {
        for(int hz:new int[]{44100,48000,22050}){
            var formato=new AudioFormat(hz,16,2,true,false);
            SourceDataLine linha=null;
            try {
                linha=AudioSystem.getSourceDataLine(formato);
                linha.open(formato);
                taxa=hz;
                return linha;
            } catch(LineUnavailableException | IllegalArgumentException | SecurityException e) {
                if(linha!=null)linha.close();
            }
        }
        return null;
    }
    private void tocar() {
        try {
            while(rodando){
                try(SourceDataLine linha=abrir()){
                    indisponivel=linha==null;
                    if(indisponivel){Thread.sleep(3000);continue;}
                    byte[] buf=new byte[2048];
                    while(rodando){
                        if(!ativo || mudo){
                            if(linha.isRunning()){linha.stop();linha.flush();}
                            Thread.sleep(35);
                            continue;
                        }
                        if(!linha.isRunning())linha.start();
                        sintetizar(buf);

                        while(rodando && linha.getBufferSize()-linha.available()>taxa*.18) Thread.sleep(4);
                        linha.write(buf,0,buf.length);
                    }
                } catch(IllegalStateException e){ indisponivel=true;Thread.sleep(2000); }
            }
        } catch(InterruptedException e){Thread.currentThread().interrupt();}
    }

    private double efeito(double n) {
        if(efeito==null || idade>1.4)return 0;
        double a=idade;
        return switch(efeito){
            case LANTERNA -> (.35*n+.25*seno(a*4200))*Math.exp(-a*120);
            case PAPEL -> a<.52 ? .13*(n-filtro)*seno(a*23)*seno(a*6):0;
            case TECLA -> .12*seno(a*4760)*Math.exp(-a*28);
            case ERRO -> a<.58 && a%.29<.17 ? .19*seno(a*2610+2*seno(a*5220)):0;
            case GERADOR -> (.21*seno(a*280+160*a*a)+.16*filtro+.07*seno(1190*a))*Math.exp(-1.7*a);
            case TRINCO -> (.21*n+.25*seno(a*870))*Math.exp(-37*a);
            case ESCADA -> (.24*seno(640*a)+.2*filtro)*Math.exp(-18*(a%.245)-2*a);
            case REPARO -> (.28*seno(3280*a)+.1*n)*Math.exp(-a*19);
        };
    }

    public void sintetizar(byte[] buf) {
        Efeito novo=pedido.getAndSet(null);
        if(novo!=null){efeito=novo;idade=0;}
        if(ultimaLocal!=pisadaLocal){ultimaLocal=pisadaLocal;local=0;}
        double ganho=volume/75.,maquina=motor,arranque=partidaMotor;
        if(passoAnterior!=pisada){ passoAnterior=pisada; passo=0; }
        if(metalAnterior!=metal){ metalAnterior=metal; sino=0; }
        if(madeiraAnterior!=madeira){ madeiraAnterior=madeira; porta=0; }
        if(captura && !pegou){ susto=0; pegou=true; }
        double r=risco,pan=lado,dt=1.0/taxa;
        double lateral=panPorta, nivel=volumePorta, ventoExterno=exterior, forca=intensidade;
        boolean fechar=fechando, oculto=escondido, parede=abafado;
        var meuPiso=pisoLocal; var outroPiso=pisoInimigo;
        for(int n=0;n+3<buf.length;n+=4){
            double ruido=ruido();
            idade+=dt;local+=dt;
            filtro+=.22*(ruido-filtro);
            chuva+=.065*(ruido-chuva);
            ambiente+=dt;
            sopro+=.018*(ruido-sopro);
            t+=dt; fase+=dt*(.87+1.52*r);
            batida+=dt; passo+=dt; sino+=dt; porta+=dt; susto+=dt;
            if(fase>=1){fase-=1;batida=0;}
            double ar=.026*(seno(459*t)+seno(465*t))+.13*sopro+.047*chuva;
            if(maquina>0) ar+=maquina*(.065*seno(t*754)+.03*seno(t*1508)+.1*chuva);
            if(arranque>0)ar+=arranque*(.18*seno(t*(310+arranque*90))+.21*filtro);
            ar+=ventoExterno*(.37*chuva+.06*ruido);
            double trovoada=ambiente%19.7;
            if(trovoada>14)ar+=.26*sopro*seno((trovoada-14)*.55);
            double pe=local<.32 ? forca*impacto(meuPiso,local,ruido)*Math.exp(-local*14):0;
            double pulso=.15*r*seno(batida*334)*(Math.exp(-batida*28)
                    +(batida>.135?.7*Math.exp(-30*(batida-.135)):0));
            double passos=passo<.38 ? r*impacto(outroPiso,passo,ruido)*Math.exp(-passo*13):0;
            passoFiltrado+=.08*(passos-passoFiltrado);
            if(parede)passos=.45*passoFiltrado;
            double eco=sino<1.2 ? .065*(seno(5200*sino)+seno(8430*sino))*Math.exp(-6*sino):0;
            double ranger=porta<1.2 ? nivel*(.145*seno(porta*1480+82*seno(porta*9)+5*seno(porta*65))+.1*filtro)*Math.exp(-3*porta):0;
            double golpe=susto<.75 ? (.18*ruido+.18*seno(430*susto+42*seno(susto*19)))*Math.exp(-susto*6):0;
            double base=ar+pulso+eco+golpe+pe+efeito(ruido);
            if(fechar && porta>.31 && porta<.45)ranger+=nivel*.28*ruido*Math.exp(-45*(porta-.31));
            double l=base+passos*(1-pan*.8)+ranger*(1-lateral*.78);
            double d=base+passos*(1+pan*.8)+ranger*(1+lateral*.78);
            filtroL+=.12*(l-filtroL); filtroR+=.12*(d-filtroR);
            pcm(buf,n,ganho*(oculto?filtroL*.70:l));
            pcm(buf,n+2,ganho*(oculto?filtroR*.70:d));
        }
    }

    private static void pcm(byte[] b,int i,double v){
        int s=(int)(Math.max(-.65,Math.min(.65,v))*25500);
        b[i]=(byte)s; b[i+1]=(byte)(s>>8);
    }
    public void atualizar(double distancia,double direcao,int passos){
        risco=Math.max(0,1-distancia/13);
        lado=seno(direcao);
        pisada=passos;
    }
    public void metal(){ metal++; }
    public void ranger(){ ranger(1); }
    public void ranger(double nivel){ panPorta=0;fechando=false;volumePorta=nivel; madeira++; }
    public void porta(MapaJogo.Portal p,Jogador j,boolean fechar,boolean furtivo){
        double dx=p.x()+.5-j.getX(),dy=p.y()+.5-j.getY();
        double distancia=Math.hypot(dx,dy);
        panPorta=Math.sin(Math.atan2(dy,dx)-j.getAngulo());
        volumePorta=(furtivo?.23:1)/(1+.18*distancia);
        fechando=fechar;
        madeira++;
    }
    public void captura(){ captura=true; }
    public void ativar(boolean a){ ativo=a; }
    public boolean alternar(){ mudo=!mudo; return !mudo; }
    @Override public void close(){ rodando=false; }
}
