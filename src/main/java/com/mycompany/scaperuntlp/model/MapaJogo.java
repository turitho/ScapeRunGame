package com.mycompany.scaperuntlp.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MapaJogo {
    public static final int LARGURA = 40;
    public static final int ALTURA = 40;

    private final int[][] paredes = new int[ALTURA][LARGURA];
    private final List<ObjetoMapa> objetos = new ArrayList<>();

    private final List<ObjetoMapa> leitura = Collections.unmodifiableList(objetos);
    private final List<List<ObjetoMapa>> setores = new ArrayList<>();
    public final boolean superior;
    public MapaJogo() { this(false); }
    public MapaJogo(boolean superior) {
        this.superior = superior;
        for (int i=0;i<100;i++) setores.add(new ArrayList<>());
        for(int i=0;i<1600;i++) folhasPorCelula.add(new ArrayList<>());
        criarLimites();
        criarDivisorias();
        if (superior) {
            abrirGaragem();
            andarSuperior();
        } else adicionarMoveis();
        adicionar(TipoObjeto.ESCADA, 10, 9, 1.06, 180);
        adicionar(TipoObjeto.ESCADA, 29, 21, 1.06, 180);
        ajustarPlantaDosMoveis();
        for(Portal porta:portais) porta.instalar();
    }

    public static final double RECUO = .42;
    private final boolean[][] horizontais = new boolean[40][40];
    private final Portal[][] portas = new Portal[40][40];
    private final List<List<Portal>> folhasPorCelula=new ArrayList<>(1600);
    private long versaoPortas;
    public long versaoPortas() { return versaoPortas; }

    public final class Portal {
        private final int x,y;
        private final boolean horizontal;
        private double abertura;
        private boolean abrindo, sinal;
        public boolean sinal(){return sinal;}
        public void sinalizar(boolean valor){
            if(sinal!=valor){sinal=valor;versaoPortas++;}
        }
        public boolean visor(){return !superior && x==14 && y==7;}
        public int aspecto(){return etapa()+(sinal?16:0);}
        private Portal(int x,int y,boolean horizontal) {
            this.x=x; this.y=y; this.horizontal=horizontal;
        }
        public int x(){return x;}
        public int y(){return y;}
        public boolean horizontal(){return horizontal;}
        public boolean aberta(){return abrindo;}
        public int etapa(){return (int)Math.round(abertura*12);}
        public boolean bloqueia(){return !abrindo || abertura<1;}
        public void abrir(){abrindo=true;}
        public boolean ocupada(double px,double py,double raio){
            double dx=Math.abs(px-x-.5), dy=Math.abs(py-y-.5);
            return (horizontal?dx:dy)<.5+raio && (horizontal?dy:dx)<.052+raio;
        }
        private int sentido=1;
        private final boolean[] giroLivre=new boolean[2];
        public void abrirDe(double px,double py){
            if(etapa()==0){
                int lado=(horizontal?py-y-.5:px-x-.5)>0?-1:1;
                if(giroLivre[(lado+1)/2]) sentido=lado;
            }
            abrir();
        }
        private double cosseno=1,seno;
        private void instalar(){
            int melhor=Integer.MAX_VALUE,sentidoEscolhido=-1;
            for(int lado:new int[]{-1,1}){
                sentido=lado;
                int conflitos=0;
                for(int etapa=1;etapa<=12;etapa++){
                    orientar(etapa);
                    for(double u=.14;u<=.96;u+=.09){
                        double px=mundoX(u,0),py=mundoY(u,0);
                        if(celulaParede((int)px,(int)py) && toca(px,py,.04,x0((int)px,(int)py),y0((int)px,(int)py),x1((int)px,(int)py),y1((int)px,(int)py))) conflitos++;
                        for(var o:objetos)if(o.colideComCirculo(px,py,.045)) conflitos++;
                    }
                }
                giroLivre[(lado+1)/2]=conflitos==0;
                if(conflitos<melhor){melhor=conflitos; sentidoEscolhido=lado;}
            }
            sentido=sentidoEscolhido;
            orientar(0);
            for(int i=-1;i<=1;i++){
                int cx=x+(horizontal?0:i),cy=y+(horizontal?i:0);
                folhasPorCelula.get(cy*40+cx).add(this);
            }
        }

        private void orientar(int etapa){
            double angulo=sentido*etapa*Math.PI/24;
            cosseno=Math.cos(angulo); seno=Math.sin(angulo);
        }
        public double mundoX(double u,double v){
            return x+(horizontal?.04+(u-.04)*cosseno-v*seno:.5+(u-.04)*seno+v*cosseno);
        }
        public double mundoY(double u,double v){
            return y+(horizontal?.5+(u-.04)*seno+v*cosseno:.04+(u-.04)*cosseno-v*seno);
        }
        public double localU(double px,double py){
            return .04+((horizontal?px-x:py-y)-.04)*cosseno+((horizontal?py-y:px-x)-.5)*seno;
        }
        public double localV(double px,double py){
            return -((horizontal?px-x:py-y)-.04)*seno+((horizontal?py-y:px-x)-.5)*cosseno;
        }
        private boolean tocaFolha(double px,double py,double r){
            return toca(localU(px,py),localV(px,py),r,.04,-.045,.96,.045);
        }
        private boolean noGiro(double px,double py){
            int atual=etapa();
            for(int k=0;k<=atual;k++){
                orientar(k);
                if(tocaFolha(px,py,.23)){orientar(atual);return true;}
            }
            orientar(atual);
            return false;
        }
        public boolean fechar(Jogador j,Inimigo i){
            if(noGiro(j.getX(),j.getY()) || (i!=null && noGiro(i.getX(),i.getY())))return false;
            abrindo=false;
            return true;
        }
        private void mover(double dt,Jogador j,Inimigo i){
            double anterior=abertura;
            int antes=etapa();
            abertura=abrindo?Math.min(1,abertura+dt*3.2):Math.max(0,abertura-dt*3.2);
            if(antes!=etapa()){
                int fim=etapa(),passo=Integer.signum(fim-antes);
                for(int etapa=antes+passo;etapa!=fim+passo;etapa+=passo){
                    orientar(etapa);
                    if((j!=null && tocaFolha(j.getX(),j.getY(),.20)) ||
                            (i!=null && tocaFolha(i.getX(),i.getY(),.20))){
                        abertura=anterior;orientar(antes);return;
                    }
                }
                versaoPortas++;
            }
        }
    }
    public void animarPortas(double dt){
        animarPortas(dt,null,null);
    }
    public void animarPortas(double dt,Jogador j,Inimigo i){
        for(var p:portais)if(p.abrindo?p.abertura<1:p.abertura>0)p.mover(dt,j,i);
    }
    public Portal portaEm(int x,int y){return portas[y][x];}
    public Portal portaNaMira(Jogador j){
        if(j.isEscondido())return null;
        double vx=Math.cos(j.getAngulo()),vy=Math.sin(j.getAngulo());
        Portal melhor=null;
        double alcance=1.65;
        for(var p:portais){
            double dx=p.x+.5-j.getX(),dy=p.y+.5-j.getY();
            if(Math.abs(dx)>2.7 || Math.abs(dy)>2.7)continue;
            if(p.etapa()>0){
                double origem=p.localV(j.getX(),j.getY());
                double dv=p.localV(j.getX()+vx,j.getY()+vy)-origem;
                if(Math.abs(dv)>.12){
                    double d=-origem/dv;
                    if(d>=0 && d<=alcance){
                        double u=p.localU(j.getX()+d*vx,j.getY()+d*vy);
                        double fim=Math.max(0,d-.06/Math.abs(dv));
                        if(u>=.04 && u<=.96 && linhaSemParede(j.getX(),j.getY(),j.getX()+vx*fim,j.getY()+vy*fim)){
                            melhor=p;alcance=d;
                        }
                    }
                }
            }
            double direcao=p.horizontal?vy:vx;
            if(Math.abs(direcao)<.12)continue;
            double d=(p.horizontal?dy:dx)/direcao;
            if(d<0||d>alcance||Math.abs(p.horizontal?dx-d*vx:dy-d*vy)>.53)continue;
            double fim=Math.max(0,d-.065/Math.abs(direcao));
            if(linhaSemParede(j.getX(),j.getY(),j.getX()+vx*fim,j.getY()+vy*fim)){
                melhor=p; alcance=d;
            }
        }
        return melhor;
    }
    public boolean horizontal(int x,int y){return horizontais[y][x];}
    public boolean interna(int x,int y){return x>0 && y>0 && x<39 && y<39;}
    public double recuoX(int x,int y){return interna(x,y)&&!horizontal(x,y)?RECUO:0;}
    public double recuoY(int x,int y){return interna(x,y)&&horizontal(x,y)?RECUO:0;}

    private boolean junta(int x,int y,boolean h){
        return interna(x,y) && paredes[y][x]!=0 && horizontal(x,y)!=h;
    }
    public double x0(int x,int y){return x+recuoX(x,y)-(horizontal(x,y)&&junta(x-1,y,true)?.5:0);}
    public double x1(int x,int y){return x+1-recuoX(x,y)+(horizontal(x,y)&&junta(x+1,y,true)?.5:0);}
    public double y0(int x,int y){return y+recuoY(x,y)-(!horizontal(x,y)&&junta(x,y-1,false)?.5:0);}
    public double y1(int x,int y){return y+1-recuoY(x,y)+(!horizontal(x,y)&&junta(x,y+1,false)?.5:0);}

    private final List<Portal> portais = new ArrayList<>();
    public List<Portal> portais() { return Collections.unmodifiableList(portais); }

    private void parede(boolean horizontal,int eixo,int inicio,int fim,int... portas) {
        for(int i=inicio;i<=fim;i++) {
            int x=horizontal?i:eixo, y=horizontal?eixo:i;
            if(this.portas[y][x]!=null)continue;
            paredes[y][x]=1;
            horizontais[y][x]=horizontal;
        }
        for(int i:portas) {
            int x=horizontal?i:eixo, y=horizontal?eixo:i;
            paredes[y][x]=0;
            portais.add(this.portas[y][x]=new Portal(x,y,horizontal));
        }
    }

    private void mob(TipoObjeto tipo,int x,int y,int graus) {
        adicionar(tipo,x,y,tipo.getAlturaRelativa(),graus);
    }

    private void ajustarPlantaDosMoveis(){
        if(superior){
            juntoDaParede(3,2,0,1); juntoDaParede(23,2,0,1);
            juntoDaParede(30,3,0,1); juntoDaParede(35,3,0,1);
            juntoDaParede(33,2,0,1); juntoDaParede(37,8,1,39); juntoDaParede(34,9,0,11.42);
            juntoDaParede(35,20,1,39); juntoDaParede(37,22,1,39);
            juntoDaParede(2,18,1,1);
            juntoDaParede(3,28,0,25.58); juntoDaParede(2,31,1,1); juntoDaParede(5,28,1,6.42); juntoDaParede(9,37,0,39);
            juntoDaParede(15,3,0,1); juntoDaParede(16,3,0,1);
            juntoDaParede(17,37,0,39); juntoDaParede(22,28,0,25.58);
            juntoDaParede(32,28,0,25.58); juntoDaParede(33,28,0,25.58);
            juntoDaParede(37,29,1,39); juntoDaParede(28,34,1,26.58);
            for(int x:new int[]{2,3,4,5,8,9,10}) juntoDaParede(x,16,0,14.58);
            for(int y:new int[]{18,19,20,21}) juntoDaParede(10,y,1,13.42);
        }else{
            juntoDaParede(4,1,0,1); juntoDaParede(1,5,1,1);
            juntoDaParede(16,20,1,12.58);
            juntoDaParede(2,2,0,1); juntoDaParede(9,2,0,1);
            juntoDaParede(11,2,0,1); juntoDaParede(22,9,0,12.42);
            juntoDaParede(17,2,0,1); juntoDaParede(16,9,1,14.58);
            juntoDaParede(19,5,1,21.42);
            for(int x:new int[]{28,30,32,34}) juntoDaParede(x,2,0,1);
            juntoDaParede(36,10,0,12.42);
            for(int x:new int[]{2,3,4,8,9,10}) juntoDaParede(x,16,0,15.58);
            for(int y:new int[]{18,19,20,21}) juntoDaParede(2,y,1,1);
            juntoDaParede(9,23,0,25.42);
            juntoDaParede(20,23,0,25.42); juntoDaParede(14,18,1,12.58);
            juntoDaParede(27,22,1,25.58); juntoDaParede(35,18,1,39);
            juntoDaParede(37,21,1,39);
            for(int y:new int[]{28,29,30,32,34,35}) juntoDaParede(9,y,1,11.42);
            juntoDaParede(14,27,0,25.58); juntoDaParede(18,28,0,25.58);
            for(int x:new int[]{20,21,23}) juntoDaParede(x,37,0,39);
            juntoDaParede(35,27,0,25.58); juntoDaParede(28,28,1,26.58);
        }
        for(var setor:setores)setor.clear();
        for(var o:objetos)indexar(o);
    }

    private void juntoDaParede(int x,int y,int eixo,double parede){
        ObjetoMapa movel=objetoEm(x,y);
        if(movel==null)throw new IllegalStateException("Móvel ausente em "+x+","+y);
        boolean emX=eixo==1;
        double centro=emX?movel.getCentroX():movel.getCentroY();
        double metade=(emX?movel.getLarguraNoMundo():movel.getProfundidadeNoMundo())/2;
        double deslocamento=parede+Math.copySign(metade+.035,centro-parede)-centro;
        double dx=emX?deslocamento:0,dy=emX?0:deslocamento;
        double a=movel.getMinX()+dx,b=movel.getMinY()+dy,c=movel.getMaxX()+dx,d=movel.getMaxY()+dy;
        for(var outro:objetos)
            if(outro!=movel && a<outro.getMaxX() && c>outro.getMinX() && b<outro.getMaxY() && d>outro.getMinY())return;
        for(var porta:portais)
            if(a<porta.x+1.2 && c>porta.x-.2 && b<porta.y+1.2 && d>porta.y-.2)return;
        for(int cy=Math.max(0,(int)b-1);cy<=Math.min(39,(int)d+1);cy++)
            for(int cx=Math.max(0,(int)a-1);cx<=Math.min(39,(int)c+1);cx++)
                if(celulaParede(cx,cy) && a<x1(cx,cy) && c>x0(cx,cy) && b<y1(cx,cy) && d>y0(cx,cy))return;
        movel.deslocar(dx,dy);
    }

    private void criarLimites() {
        for (int y = 0; y < ALTURA; y++) {
            for (int x = 0; x < LARGURA; x++) {
                paredes[y][x] = x == 0 || y == 0 || x == LARGURA - 1 || y == ALTURA - 1 ? 1 : 0;
            }
        }
    }

    private static final String[] COMODOS = {"Entrada", "Oficina", "Cozinha",
            "Biblioteca", "Sala de estar", "Dormitório", "Despensa", "Lavanderia", "Garagem"};
    private boolean garagemAberta;

    public int sala(double x, double y) {
        if (superior) return (y<11 ? 0 : y<25 ? 3 : 6) + (x<12 ? 0 : x<25 ? 1 : 2);
        if (y<12) return x<14 ? 0 : x<24 ? 1 : 2;
        if (y<25) return x<12 ? 3 : x<25 ? 4 : 5;
        return x<11 ? 6 : x<26 ? 7 : 8;
    }

    private static final String[] ALTO = {"Galeria","Ateliê","Quarto das crianças","Arquivo","Mezanino",
            "Quarto azul","Banheiro","Casa de máquinas","Suíte"};
    public String nomeSala(int sala) { return (superior ? ALTO : COMODOS)[sala]; }
    public String andar() { return superior ? "Superior" : "Térreo"; }

    private void andarSuperior() {
        adicionar(TipoObjeto.MESA,36,16);
        adicionar(TipoObjeto.COFRE,3,22);
        adicionar(TipoObjeto.COFRE,36,36);
        adicionar(TipoObjeto.GERADOR,23,36);
        mob(TipoObjeto.PIANO,3,2,0);
        mob(TipoObjeto.POLTRONA,8,3,270);
        mob(TipoObjeto.ABAJUR,8,2,0);
        mob(TipoObjeto.COMODA,3,7,180);
        mob(TipoObjeto.ESTANTE,15,3,0);
        mob(TipoObjeto.ESTANTE,16,3,0);
        mob(TipoObjeto.JANTAR,20,5,90);
        mob(TipoObjeto.CADEIRA,19,5,270);
        mob(TipoObjeto.ARMARIO,23,2,0);
        mob(TipoObjeto.CAMA,30,3,0);
        mob(TipoObjeto.CAMA,35,3,0);
        mob(TipoObjeto.COMODA,33,2,0);
        mob(TipoObjeto.ABAJUR,31,2,0);
        mob(TipoObjeto.ARMARIO,37,8,90);
        mob(TipoObjeto.SOFA,34,9,180);
        for(int x:new int[]{2,3,4,5,8,9,10}) mob(TipoObjeto.ESTANTE,x,16,0);
        for(int y:new int[]{18,19,20,21}) mob(TipoObjeto.ESTANTE,10,y,90);
        mob(TipoObjeto.ARMARIO,2,18,270);
        mob(TipoObjeto.POLTRONA,5,22,180);
        mob(TipoObjeto.SOFA,16,19,270);
        mob(TipoObjeto.MESA_CENTRO,18,19,90);
        mob(TipoObjeto.POLTRONA,20,19,90);
        mob(TipoObjeto.ABAJUR,16,17,0);
        mob(TipoObjeto.CAMA,35,20,90);
        mob(TipoObjeto.ARMARIO,37,22,90);
        mob(TipoObjeto.COMODA,32,16,0);
        mob(TipoObjeto.BANHEIRA,3,28,0);
        mob(TipoObjeto.PIA,2,31,270);
        mob(TipoObjeto.VASO,5,28,90);
        mob(TipoObjeto.COMODA,9,37,180);
        mob(TipoObjeto.CAIXOTE,18,35,0);
        mob(TipoObjeto.LAVADORA,17,37,180);
        mob(TipoObjeto.ARMARIO,22,28,0);
        mob(TipoObjeto.CAMA,32,28,0);
        mob(TipoObjeto.CAMA,33,28,0);
        mob(TipoObjeto.ABAJUR,34,28,0);
        mob(TipoObjeto.ARMARIO,37,29,90);
        mob(TipoObjeto.SOFA,31,36,180);
        mob(TipoObjeto.COMODA,28,34,270);
    }

    private void criarDivisorias() {
        if (superior) {
            parede(true,11,1,38,5,18,31);
            parede(true,14,1,38,8,20,34);
            parede(false,12,1,10,6);
            parede(false,25,1,10,8);
            parede(false,13,15,25,19);
            parede(false,26,15,25,21);
            parede(true,25,1,38,8,18,32);
            parede(false,12,26,38,31);
            parede(false,26,26,38,33);
            parede(false,6,26,32,30);
            parede(true,32,1,5,4);
            parede(true,32,27,38,36);
            parede(false,22,15,22,18,20);
            parede(true,22,14,21,16);
        } else {

            parede(true,9,1,5);
            parede(false,6,1,9,5,8);
            parede(false,14,1,11,7);
            parede(true,6,7,13,10);
            parede(false,24,1,11,4);
            parede(true,12,1,38,7,20,31);
            parede(true,15,1,10,6);
            parede(true,15,24,38,34);
            parede(false,12,16,24,21);
            parede(false,25,16,24,18);
            parede(true,25,1,38,5,19);
            parede(false,11,26,38,30);
            parede(false,26,26,38);
            parede(true,33,1,10,3);
            parede(false,16,26,38,29);
            parede(false,21,1,12,3,8);
            parede(true,8,25,38,30);
            paredes[25][32] = paredes[25][33] = 2;
            paredes[32][26] = paredes[33][26] = 2;
        }
    }

    public void abrirGaragem() {
        paredes[25][32] = paredes[25][33] = 0;
        paredes[32][26] = paredes[33][26] = 0;
        garagemAberta = true;
    }

    public boolean garagemAberta() { return garagemAberta; }
    public boolean portao(int x, int y) { return paredes[y][x] == 2; }

    private void adicionarMoveis() {
        adicionar(TipoObjeto.MESA, 3, 8);
        adicionar(TipoObjeto.MESA, 36, 3, 0.36, 90);
        adicionar(TipoObjeto.COFRE, 2, 35);
        adicionar(TipoObjeto.GERADOR, 19, 5);
        adicionar(TipoObjeto.GERADOR, 6, 18);
        adicionar(TipoObjeto.ANOTACAO, 4, 22);
        adicionar(TipoObjeto.SAIDA,37,32,.96,90);
        mob(TipoObjeto.PORTA_PRINCIPAL,4,1,0);
        mob(TipoObjeto.BANCO,1,5,270);
        mob(TipoObjeto.COMODA,2,2,0);
        mob(TipoObjeto.ABAJUR,2,8,0);
        mob(TipoObjeto.CADEIRA,4,8,90);
        mob(TipoObjeto.ARMARIO,9,2,0);
        mob(TipoObjeto.CAMA,12,5,0);
        mob(TipoObjeto.COMODA,11,2,0);
        mob(TipoObjeto.BALCAO,17,2,0);
        mob(TipoObjeto.ESTANTE,16,9,0);
        mob(TipoObjeto.CAIXOTE,23,5,0);
        mob(TipoObjeto.ARMARIO,22,9,180);
        mob(TipoObjeto.BALCAO,28,2,0);
        mob(TipoObjeto.FOGAO,30,2,0);
        mob(TipoObjeto.BALCAO,32,2,0);
        mob(TipoObjeto.GELADEIRA,34,2,0);
        mob(TipoObjeto.JANTAR,30,5,0);
        for(int x:new int[]{29,30,31}) {
            mob(TipoObjeto.CADEIRA,x,4,0);
            mob(TipoObjeto.CADEIRA,x,6,180);
        }
        mob(TipoObjeto.ARMARIO,36,10,180);
        for(int x:new int[]{2,3,4,8,9,10}) mob(TipoObjeto.ESTANTE,x,16,0);
        for(int y:new int[]{18,19,20,21}) mob(TipoObjeto.ESTANTE,2,y,270);
        mob(TipoObjeto.POLTRONA,8,20,90);
        mob(TipoObjeto.ABAJUR,9,20,0);
        mob(TipoObjeto.ARMARIO,9,23,180);
        mob(TipoObjeto.ARMARIO,16,20,0);
        mob(TipoObjeto.SOFA,20,16,0);
        mob(TipoObjeto.MESA_CENTRO,20,18,0);
        mob(TipoObjeto.POLTRONA,19,20,180);
        mob(TipoObjeto.POLTRONA,23,19,90);
        mob(TipoObjeto.ABAJUR,22,16,0);
        mob(TipoObjeto.PIANO,14,18,270);
        mob(TipoObjeto.COMODA,20,23,180);
        mob(TipoObjeto.ARMARIO,27,22,270);
        mob(TipoObjeto.CAMA,35,18,90);
        mob(TipoObjeto.COMODA,37,21,90);
        mob(TipoObjeto.ABAJUR,38,17,0);
        mob(TipoObjeto.ESTANTE,5,36,180);
        mob(TipoObjeto.ESTANTE,4,35,0);
        for(int y:new int[]{28,29,30,32,34,35}) mob(TipoObjeto.CAIXOTE,9,y,0);
        mob(TipoObjeto.ARMARIO,14,27,0);
        mob(TipoObjeto.LAVADORA,20,37,180);
        mob(TipoObjeto.LAVADORA,21,37,180);
        mob(TipoObjeto.BALCAO,23,37,180);
        mob(TipoObjeto.ESTANTE,18,28,0);
        mob(TipoObjeto.CAIXOTE,30,35,0);
        mob(TipoObjeto.CAIXOTE,31,35,0);
        mob(TipoObjeto.BALCAO,35,27,0);
        mob(TipoObjeto.ARMARIO,28,28,270);
    }

    public ObjetoMapa adicionar(TipoObjeto tipo, int x, int y) {
        return adicionar(tipo, x, y, tipo.getAlturaRelativa(), 0);
    }

    public ObjetoMapa adicionar(TipoObjeto tipo, int x, int y, double altura) {
        return adicionar(tipo, x, y, altura, 0);
    }

    public ObjetoMapa adicionar(TipoObjeto tipo, int x, int y, double altura, int rotacao) {
        ObjetoMapa novo = new ObjetoMapa(tipo, x, y, altura);
        novo.setRotacao(rotacao);
        if (x < 1 || y < 1 || x >= LARGURA - 1 || y >= ALTURA - 1) {
            throw new IllegalArgumentException("Móvel fora dos limites internos do mapa.");
        }
        for (int cy = (int) Math.floor(novo.getMinY()); cy <= (int) Math.floor(novo.getMaxY()); cy++) {
            for (int cx = (int) Math.floor(novo.getMinX()); cx <= (int) Math.floor(novo.getMaxX()); cx++) {
                if (celulaParede(cx, cy) && novo.getMinX()<x1(cx,cy) && novo.getMaxX()>x0(cx,cy)
                        && novo.getMinY()<y1(cx,cy) && novo.getMaxY()>y0(cx,cy)) {
                    throw new IllegalArgumentException("Móvel invade parede em " + cx + "," + cy);
                }
            }
        }
        for (ObjetoMapa outro : objetos) {
            if (novo.getMinX() < outro.getMaxX() && novo.getMaxX() > outro.getMinX()
                    && novo.getMinY() < outro.getMaxY() && novo.getMaxY() > outro.getMinY()) {
                throw new IllegalArgumentException("Móveis sobrepostos: " + x + "," + y);
            }
        }
        objetos.add(novo);
        versaoObjetos++;
        novo.aoAlterar(()->versaoObjetos++);
        indexar(novo);
        return novo;
    }
    private long versaoObjetos;
    public long versaoObjetos(){return versaoObjetos;}
    private void indexar(ObjetoMapa novo){

        for (int sy=(int)novo.getMinY()/4; sy<=(int)novo.getMaxY()/4; sy++)
            for (int sx=(int)novo.getMinX()/4; sx<=(int)novo.getMaxX()/4; sx++)
                setores.get(sy*10+sx).add(novo);
    }

    public boolean celulaParede(int x, int y) {
        return x < 0 || y < 0 || x >= LARGURA || y >= ALTURA || paredes[y][x] != 0;
    }

    public boolean parede(double x, double y) {
        if(x<1||y<1||x>=39||y>=39)return true;
        int a=(int)x,b=(int)y;
        Portal p=portas[b][a];
        if(p!=null && p.ocupada(x,y,0) && Math.abs(p.horizontal?x-a-.5:y-b-.5)>.455)return true;
        if(folhaEm(x,y)!=null)return true;
        if(paredes[b][a]==0)return false;
        if(horizontal(a,b)){
            return Math.abs(y-b-.5)<=.08 || Math.abs(x-a-.5)<=.08 &&
                (y<b+.5?junta(a,b-1,true):junta(a,b+1,true));
        }
        return Math.abs(x-a-.5)<=.08 || Math.abs(y-b-.5)<=.08 &&
            (x<a+.5?junta(a-1,b,false):junta(a+1,b,false));
    }

    private Portal folhaEm(double x,double y){
        var folhas=folhasPorCelula.get((int)y*40+(int)x);
        for(int k=0;k<folhas.size();k++)if(folhas.get(k).tocaFolha(x,y,0))return folhas.get(k);
        return null;
    }

    public ObjetoMapa objetoEm(int x, int y) {
        for (ObjetoMapa objeto : objetos) {
            if (objeto.getX() == x && objeto.getY() == y) return objeto;
        }
        return null;
    }

    public ObjetoMapa objetoEm(double x, double y) {
        for (ObjetoMapa objeto : objetos) {
            if (objeto.contem(x, y)) return objeto;
        }
        return null;
    }

    public boolean bloqueado(double x, double y) {
        return !livreParaCirculo(x, y, 0);
    }

    public boolean livreParaCirculo(double x, double y, double raio) {
        return livre(x,y,raio,false);
    }
    public boolean livreNaRota(double x,double y,double raio){
        return livre(x,y,raio,true);
    }
    private boolean livre(double x,double y,double raio,boolean ignorarPortas){
        if(x-raio<=1||y-raio<=1||x+raio>=39||y+raio>=39)return false;
        if (raio < 0 || !Double.isFinite(x) || !Double.isFinite(y)) return false;
        int minX = (int) Math.floor(x - raio);
        int maxX = (int) Math.floor(x + raio);
        int minY = (int) Math.floor(y - raio);
        int maxY = (int) Math.floor(y + raio);

        for(int cy=minY;cy<=maxY;cy++) for(int cx=minX;cx<=maxX;cx++){
            Portal p=portas[cy][cx];
            if(p!=null && p.ocupada(x,y,raio)){
                if(!ignorarPortas && p.bloqueia())return false;

                if(Math.abs(p.horizontal?x-cx-.5:y-cy-.5)+raio>.455)return false;
            }
            {
                var folhas=folhasPorCelula.get(cy*40+cx);
                for(int k=0;k<folhas.size();k++)if((!ignorarPortas || folhas.get(k).etapa()==12) && folhas.get(k).tocaFolha(x,y,raio))return false;
            }
            if(paredes[cy][cx]==0)continue;
            if(toca(x,y,raio,x0(cx,cy),y0(cx,cy),x1(cx,cy),y1(cx,cy)))return false;

            if(horizontal(cx,cy)){
                if(junta(cx,cy-1,true)&&toca(x,y,raio,cx+.42,cy,cx+.58,cy+.5))return false;
                if(junta(cx,cy+1,true)&&toca(x,y,raio,cx+.42,cy+.5,cx+.58,cy+1))return false;
            } else {
                if(junta(cx-1,cy,false)&&toca(x,y,raio,cx,cy+.42,cx+.5,cy+.58))return false;
                if(junta(cx+1,cy,false)&&toca(x,y,raio,cx+.5,cy+.42,cx+1,cy+.58))return false;
            }
        }
        for (int sy=Math.max(0,minY/4); sy<=Math.min(9,maxY/4); sy++)
            for (int sx=Math.max(0,minX/4); sx<=Math.min(9,maxX/4); sx++) {
                var regiao = setores.get(sy*10+sx);
                for (int i=0; i<regiao.size(); i++)
                    if (regiao.get(i).colideComCirculo(x,y,raio)) return false;
            }
        return true;
    }

    private static boolean toca(double x,double y,double r,double a,double b,double c,double d){
        double dx=x-Math.max(a,Math.min(c,x)),dy=y-Math.max(b,Math.min(d,y));
        return dx*dx+dy*dy<=r*r;
    }

    public enum Piso { MADEIRA, AZULEJO, TAPETE }
    public Piso piso(double x,double y){
        double corredor=superior?13:13.85;
        if(x>1.6 && x<38.4 && Math.abs(y-corredor)<.54 ||
           x>2.45 && x<4.55 && y>3 && y<7.8 || !superior && x>17.8 && x<22.2 && y>17.2 && y<21.6)return Piso.TAPETE;
        boolean frio=pisoFrio(x,y);
        return frio?Piso.AZULEJO:Piso.MADEIRA;
    }
    public boolean pisoFrio(double x,double y){
        if(superior)return x<6.5 && y>25.5 && y<32.5;
        return x>24.5 && y<8.5 || x>11.5 && x<26.5 && y>25.5;
    }

    public String nomeLocal(double x,double y){
        if(!superior && x<6.5 && y<9.5)return "Hall de entrada";
        if(!superior && x>6.5 && x<14.5 && y<6.5)return "Quarto de hóspedes";
        if(superior ? y>11.5 && y<14.5 : y>12.5 && y<15.5)return "Corredor";
        return nomeSala(sala(x,y));
    }
    public boolean linhaDeVisao(double x, double y, double x2, double y2) {
        int passos = (int)Math.ceil(Math.hypot(x2-x,y2-y)/.08);
        for (int i=0;i<passos;i++) {
            double px=x+(x2-x)*i/passos, py=y+(y2-y)*i/passos;
            if (parede(px,py)){
                int cx=(int)Math.floor(px),cy=(int)Math.floor(py);
                if(!interna(cx,cy))return false;
                Portal p=folhaEm(px,py);
                double local=p==null?0:p.localU(px,py);
                if(p==null || !p.visor() || local<.14 || local>.86)return false;
            }
            var vizinhos = setores.get((int)py/4*10+(int)px/4);
            for (int k=0;k<vizinhos.size();k++) {
                var o=vizinhos.get(k);
                if (o.getAlturaRelativa()>=.68 && o.contem(px,py)) return false;
            }
        }
        return true;
    }

    public boolean linhaSemParede(double x0, double y0, double x1, double y1) {
        double distancia = Math.hypot(x1 - x0, y1 - y0);
        int passos = Math.max(1, (int) Math.ceil(distancia / 0.07));
        for (int i = 0; i <= passos; i++) {
            double t = (double) i / passos;
            if (parede(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t)) return false;
        }
        return true;
    }

    public List<ObjetoMapa> getObjetos() {
        return leitura;
    }
}
