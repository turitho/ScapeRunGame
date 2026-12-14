package com.mycompany.scaperuntlp.view;

import com.mycompany.scaperuntlp.model.Jogador;
import com.mycompany.scaperuntlp.model.Inimigo;
import com.mycompany.scaperuntlp.model.MapaJogo;
import com.mycompany.scaperuntlp.model.ObjetoMapa;
import com.mycompany.scaperuntlp.model.TipoObjeto;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.text.TextAlignment;
import com.mycompany.scaperuntlp.model.GameState;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.Stop;

public class JogoView extends StackPane {
    private static final int LARGURA_TELA = 960;
    private static final int ALTURA_TELA = 640;
    private static final double FOV = Math.toRadians(65);
    private static final double TAN_MEIO_FOV = Math.tan(FOV / 2.0);

    private static final int[] QUALIDADES = {768, 960, 576, 432};
    private static final String[] NOMES_QUALIDADE = {"MEDIA", "ALTA", "RÁPIDA", "LEVE"};
    private int indiceQualidade;
    private int larguraRender;
    private int alturaRender;
    private double focal;
    private static final double OLHOS_Z = 0.64;
    private static final double DISTANCIA_MAXIMA = 40.0;

    private static final double PLANO_PROXIMO = 0.12;

    private static final int MADEIRA = 0x765037;
    private static final int MADEIRA_CLARA = 0xA4764F;
    private static final int MADEIRA_ESCURO = 0x4D3325;
    private static final int MADEIRA_INTERIOR = 0x3C302B;
    private static final int VERDE = 0x566B53;
    private static final int COLCHAO = 0x96B5C7;
    private static final int COBERTOR = 0x577D9C;
    private static final int TRAVESSEIRO = 0xD9D6C9;

    private final javafx.scene.layout.Pane efeitos=new javafx.scene.layout.Pane();
    private final List<javafx.scene.image.ImageView> halos=new ArrayList<>();
    private final javafx.scene.image.ImageView vinheta=new javafx.scene.image.ImageView();
    private final Canvas poeira=new Canvas(448,400);
    private double proximaPoeira;
    private EstadoHud ultimoHud;
    private record EstadoHud(GameState partida,String local,String objetivo,String aviso,int segundo,int folego,
            int fusivel,int gerador,boolean presente,boolean perseguindo,boolean escondido,boolean cama,
            ObjetoMapa alvo,boolean usado,boolean aberto,MapaJogo.Portal porta,boolean portaAberta,
            int largura,int fps,boolean auto) {}
    private final Canvas canvas = new Canvas(LARGURA_TELA, ALTURA_TELA);
    private final GraphicsContext gc = canvas.getGraphicsContext2D();
    private final javafx.scene.image.ImageView cenario=new javafx.scene.image.ImageView();
    private WritableImage quadro;
    private int[] iluminacao,composto;
    private boolean luzAnterior;
    private int mascaraEscura;
    private PixelWriter pixelWriter;
    private javafx.scene.image.PixelBuffer<java.nio.IntBuffer> bufferFX;
    private int[] pixels;
    private float[] profundidades;
    private double fpsAtual;
    private Camera anterior;
    private int[] camadaMovel;
    private float[] distanciaMovel;
    private record Regiao(int x,int y,int fimX,int fimY){
        boolean contem(int px,int py){return px>=x && px<fimX && py>=y && py<fimY;}
        Regiao unir(Regiao outra){
            if(this==VAZIA)return outra;
            if(outra==VAZIA)return this;
            return new Regiao(Math.min(x,outra.x),Math.min(y,outra.y),
                    Math.max(fimX,outra.fimX),Math.max(fimY,outra.fimY));
        }
    }
    private static final Regiao VAZIA=new Regiao(0,0,0,0);
    private Regiao tela, areaInimigo=VAZIA;
    private record Pose(double x,double y,double corpo,double olhar,double passos,Inimigo.Estado estado){}
    private Pose poseAnterior;
    private boolean automatico;
    private int lentos, estaveis, espera, atualizacoes;
    private int aguardarSubida;

    private boolean lanternaLigada = true;
    private final RaycastRenderer raios = new RaycastRenderer();
    private final HUDView hud = new HUDView();
    private boolean garagemCache;
    private long portasCache=-1;
    private final int[] etapasPortas=new int[MapaJogo.LARGURA*MapaJogo.ALTURA];
    private boolean portaVisivelMudou(MapaJogo mapa){
        if(portasCache==mapa.versaoPortas())return false;
        portasCache=mapa.versaoPortas();
        for(var p:mapa.portais())if(portaVisivel(p) &&
                etapasPortas[p.y()*MapaJogo.LARGURA+p.x()]!=p.aspecto())return true;
        return false;
    }
    private GameState partida;
    private boolean plantaVisivel;
    public void ampliarHud(boolean grande){hud.ampliar(grande);ultimoHud=null;}

    public void desenhar(GameState estado, ObjetoMapa alvo, boolean planta) {
        partida = estado;
        plantaVisivel=planta;
        desenhar(estado.jogador, estado.mapa, alvo, estado.aviso(), estado.inimigoPresente() ? estado.inimigo : null);

    }

    private MapaJogo mapaCacheObjetos;
    private long versaoCacheObjetos = Long.MIN_VALUE;
    private List<Peca> pecasCache;

    private MapaJogo mapaCacheParedes;
    private List<FaceParede> facesParedesCache;

    private final Vertice[] entradaRecorte = new Vertice[3];
    private final Vertice[] saidaRecorte = new Vertice[4];

    public JogoView() {
        cenario.setFitWidth(LARGURA_TELA);
        cenario.setFitHeight(ALTURA_TELA);
        efeitos.setMinSize(960,640); efeitos.setMaxSize(960,640);
        efeitos.setMouseTransparent(true);
        poeira.relocate(256,120);
        vinheta.setImage(Mascaras.perigo);
        efeitos.getChildren().addAll(poeira,vinheta);
        getChildren().addAll(cenario,efeitos,canvas);
        setStyle("-fx-background-color: black;");
        ajustarQualidade(0);
    }

    public void alternarQualidade() {
        int proxima = automatico ? 3 : indiceQualidade == 3 ? 2 : (indiceQualidade + 1) % 3;
        automatico = false;
        ajustarQualidade(proxima);
    }

    public void modoAutomatico() {
        automatico = true;
        aguardarSubida = 0;
        ajustarQualidade(2);
    }

    private void adaptar(double fps) {
        int novos = atualizacoes;
        atualizacoes = 0;
        if (!automatico) return;
        if (aguardarSubida > 0) aguardarSubida--;
        if (espera > 0) { espera--; return; }
        lentos = fps < 48 ? lentos + 1 : 0;
        estaveis = fps >= 57 && novos >= 15 ? estaveis + 1 : 0;
        if (lentos >= 2 && indiceQualidade != 3) {

            aguardarSubida = 50;
            ajustarQualidade(indiceQualidade == 0 ? 2 : 3);
        } else if (estaveis >= 6 && larguraRender < 768 && aguardarSubida == 0) {
            ajustarQualidade(indiceQualidade == 3 ? 2 : 0);
        }
    }

    private boolean mostrarFps;
    public String qualidade(){ return (automatico?"Auto ":"Qualidade ")+NOMES_QUALIDADE[indiceQualidade]+"  •  "+larguraRender+" × "+alturaRender; }
    public void diagnostico(){ mostrarFps=!mostrarFps; }
    public boolean iluminado(){ return lanternaLigada; }

    public void captura(double restante){
        ultimoHud=null;
        gc.setFill(Color.rgb(5,4,7));
        gc.fillRect(0,0,960,640);
        gc.save();
        gc.translate(480,320);
        double escala=1.0+Math.min(.5,(.84-restante)*2.1);
        gc.scale(escala,escala);
        gc.rotate(-7+restante*10);
        gc.setFill(Color.web("#b9aa8d"));
        gc.fillPolygon(new double[]{-148,-95,91,149,116,43,-43,-116},
                new double[]{-117,-191,-193,-117,52,194,194,52},8);
        for(int lado:new int[]{-1,1}){
            gc.setFill(Color.web("#110d10"));
            gc.fillOval(lado*62-45,-83,90,66);
            gc.fillPolygon(new double[]{lado*80,lado*65,lado*72},new double[]{-35,-32,63},3);
            gc.setFill(Color.web("#ffde9d"));
            gc.fillOval(lado*62-5,-57,10,15);
        }
        gc.setFill(Color.web("#140c10"));
        gc.fillPolygon(new double[]{-36,36,13,-13},new double[]{42,42,151,151},4);
        gc.restore();
        gc.setFill(Color.rgb(9,4,7,Math.max(.10,1-restante*2.3)));
        gc.fillRect(0,0,960,640);
    }

    public void alternarLanterna() {
        lanternaLigada = !lanternaLigada;
    }

    public void atualizarFps(double fps) {
        this.fpsAtual = fps;
        adaptar(fps);
    }

    private void ajustarQualidade(int indice) {
        anterior = null;
        lentos = estaveis = atualizacoes = 0;
        espera = 3;
        indiceQualidade = indice;
        larguraRender = QUALIDADES[indice];
        alturaRender = larguraRender * ALTURA_TELA / LARGURA_TELA;
        focal = (larguraRender / 2.0) / TAN_MEIO_FOV;
    }

    private void prepararBuffers(){
        if(pixels!=null && pixels.length==larguraRender*alturaRender)return;
        camadaMovel=null;
        distanciaMovel=null;
        tela=new Regiao(0,0,larguraRender,alturaRender);
        areaInimigo=VAZIA;poseAnterior=null;
        profundidadeColuna=new float[larguraRender];
        faceColuna=new FaceParede[larguraRender];
        texturaColuna=new int[larguraRender];
        iluminacao=new int[larguraRender*alturaRender];
        composto=new int[iluminacao.length];
        for(int y=0;y<alturaRender;y++){
            int origem=(y*640/alturaRender)*960;
            for(int x=0;x<larguraRender;x++)iluminacao[y*larguraRender+x]=Mascaras.lanterna[origem+x*960/larguraRender];
        }
        mascaraEscura=prepararMistura(0xe302050a);
        if(javafx.application.Platform.isFxApplicationThread()){
            bufferFX=new javafx.scene.image.PixelBuffer<>(larguraRender,alturaRender,
                    java.nio.IntBuffer.wrap(composto),PixelFormat.getIntArgbPreInstance());
            quadro=new WritableImage(bufferFX);
        }else{
            quadro=new WritableImage(larguraRender,alturaRender);
            pixelWriter=quadro.getPixelWriter();
        }
        cenario.setImage(quadro);
        pixels = new int[larguraRender * alturaRender];
        profundidades = new float[larguraRender * alturaRender];
    }

    private static int prepararMistura(int cor){
        int alpha=cor>>>24;
        return (256-alpha-1)<<24 | ((((cor&0xff00ff)*(alpha+1))>>>8)&0xff00ff)
                | ((((cor&0xff00)*(alpha+1))>>>8)&0xff00);
    }
    private void comporLuz(int[] origem,Regiao regiao){
        for(int y=regiao.y;y<regiao.fimY;y++){
            int inicio=y*larguraRender+regiao.x, fim=y*larguraRender+regiao.fimX;
            if(lanternaLigada){
                for(int i=inicio;i<fim;i++)composto[i]=iluminar(origem[i],iluminacao[i]);
            }else{
                for(int i=inicio;i<fim;i++)composto[i]=iluminar(origem[i],mascaraEscura);
            }
        }
    }

    private Regiao projetarInimigo(Camera camera,Inimigo inimigo){
        double minX=larguraRender,minY=alturaRender,maxX=0,maxY=0;

        for(int canto=0;canto<8;canto++){
            var v=camera.transformar(inimigo.getX()+((canto&1)==0?-.5:.5),
                    inimigo.getY()+((canto&2)==0?-.5:.5),(canto&4)==0?-.05:1.22);
            if(v.z<PLANO_PROXIMO)return tela;
            double x=larguraRender*.5+focal*v.x/v.z,y=alturaRender*.5-focal*v.y/v.z;
            minX=Math.min(minX,x);minY=Math.min(minY,y);maxX=Math.max(maxX,x);maxY=Math.max(maxY,y);
        }
        int x=Math.max(0,(int)Math.floor(minX)-1),y=Math.max(0,(int)Math.floor(minY)-1);
        int fimX=Math.min(larguraRender,(int)Math.ceil(maxX)+1),fimY=Math.min(alturaRender,(int)Math.ceil(maxY)+1);
        return fimX>x && fimY>y?new Regiao(x,y,fimX,fimY):VAZIA;
    }

    private static int iluminar(int rgb,int mascara){
        int ganho=(mascara>>>24)+1;
        return 0xff000000 | (mascara&0xffffff)+((((rgb&0xff00ff)*ganho)>>>8)&0xff00ff)
                +((((rgb&0xff00)*ganho)>>>8)&0xff00);
    }

    public void desenhar(Jogador jogador, MapaJogo mapa) {
        desenhar(jogador, mapa, null, "");
    }

    public void desenhar(Jogador jogador, MapaJogo mapa,
            ObjetoMapa alvo, String mensagem) {
        desenhar(jogador, mapa, alvo, mensagem, null);
    }

    public void desenhar(Jogador jogador, MapaJogo mapa,
            ObjetoMapa alvo, String mensagem, Inimigo inimigo) {

        prepararBuffers();
        Camera camera = new Camera(jogador);
        List<Peca> antigas = pecasCache;
        List<Peca> pecas = obterPecas(mapa);
        boolean mudou = antigas != pecas || !camera.igual(anterior)
                || mapaCacheParedes != mapa || garagemCache != mapa.garagemAberta() || portaVisivelMudou(mapa);
        if (mudou) {
            atualizacoes++;
            prepararLuz(mapa);
            Arrays.fill(profundidades, 0);
            renderizarParedes(mapa, camera);
            for (Peca peca : pecas) renderizarCaixa(peca, camera);
            portasCache=mapa.versaoPortas();
            for(var porta:mapa.portais()) {
                etapasPortas[porta.y()*MapaJogo.LARGURA+porta.x()]=porta.aspecto();
                if(portaVisivel(porta))desenharPorta(porta,camera);
            }
            preencherFundo(camera, mapa);
            anterior = camera;
        }
        atualizarInimigo(camera,inimigo,mudou);
        atmosfera(camera,inimigo);
        boolean perseguindo=inimigo!=null && inimigo.getEstado()==Inimigo.Estado.PERSEGUINDO;
        vinheta.setVisible(perseguindo);
        if(perseguindo)vinheta.setOpacity(.56+.32*Math.sin(System.nanoTime()*1.1e-8));
        atualizarHud(jogador,mapa,alvo,mensagem,perseguindo);
    }

    private void atualizarInimigo(Camera camera,Inimigo inimigo,boolean mudou){
        boolean visivel=inimigo!=null && raios.alcanca(inimigo.getX()-.5,inimigo.getY()-.5,
                inimigo.getX()+.5,inimigo.getY()+.5);
        Pose pose=visivel?new Pose(inimigo.getX(),inimigo.getY(),inimigo.corpo(),inimigo.olhar(),
                inimigo.passos(),inimigo.getEstado()):null;
        boolean luzMudou=luzAnterior!=lanternaLigada;
        if(!mudou && !luzMudou && java.util.Objects.equals(pose,poseAnterior))return;
        poseAnterior=pose;
        luzAnterior=lanternaLigada;
        Regiao antiga=areaInimigo;
        areaInimigo=visivel?projetarInimigo(camera,inimigo):VAZIA;
        if(areaInimigo!=VAZIA){
            if(camadaMovel==null){
                camadaMovel=new int[pixels.length];distanciaMovel=new float[pixels.length];
            }
            for(int y=areaInimigo.y;y<areaInimigo.fimY;y++){
                int de=y*larguraRender+areaInimigo.x,n=areaInimigo.fimX-areaInimigo.x;
                System.arraycopy(pixels,de,camadaMovel,de,n);
                System.arraycopy(profundidades,de,distanciaMovel,de,n);
            }
            int[] casa=pixels;float[] distancias=profundidades;
            pixels=camadaMovel;profundidades=distanciaMovel;
            vulto(camera,inimigo);
            pixels=casa;profundidades=distancias;
        }
        Regiao area=mudou || luzMudou?tela:antiga.unir(areaInimigo);
        if(area==VAZIA)return;
        if(bufferFX!=null){
            bufferFX.updateBuffer(buffer->{
                comporLuz(pixels,area);comporLuz(camadaMovel,areaInimigo);
                return area==tela?null:new javafx.geometry.Rectangle2D(area.x,area.y,area.fimX-area.x,area.fimY-area.y);
            });
        }else{
            comporLuz(pixels,area);comporLuz(camadaMovel,areaInimigo);
            pixelWriter.setPixels(area.x,area.y,area.fimX-area.x,area.fimY-area.y,
                    PixelFormat.getIntArgbPreInstance(),composto,area.y*larguraRender+area.x,larguraRender);
        }
    }

    private final double[] anelA = new double[36], anelB = new double[36];
    private void anel(double[] pontos,Inimigo i,double ang,double frente,double lado,double z,
                      double largura,double fundo) {
        double cos=Math.cos(ang),sen=Math.sin(ang);
        for(int k=0;k<12;k++){
            double f=frente+fundo*COS[k],l=lado+largura*SEN[k];
            pontos[k*3]=i.getX()+cos*f-sen*l;
            pontos[k*3+1]=i.getY()+sen*f+cos*l;
            pontos[k*3+2]=z;
        }
    }
    private static final double[] COS=new double[12],SEN=new double[12];
    static { for(int k=0;k<12;k++){COS[k]=Math.cos(k*Math.PI/6); SEN[k]=Math.sin(k*Math.PI/6);} }

    private void secao(Camera c, Inimigo i, double ang, int cor,
                       double f,double l,double z,double w,double d,
                       double f2,double l2,double z2,double w2,double d2) {
        double[] a=anelA,b=anelB;
        anel(a,i,ang,f,l,z,w,d);
        anel(b,i,ang,f2,l2,z2,w2,d2);
        for(int k=0;k<12;k++){
            int n=3*k,m=(n+3)%36;
            face(c,a[n],a[n+1],z,a[m],a[m+1],z,b[m],b[m+1],z2,b[n],b[n+1],z2,
                    cor,.73+.26*COS[k]-.17*SEN[k]);
        }
    }
    private void vulto(Camera c, Inimigo i) {
        double a=i.corpo(), b=i.olhar(), ciclo=i.passos();
        double passo=Math.sin(ciclo), sobe=.016*Math.cos(2*ciclo);
        boolean corre=i.getEstado()==Inimigo.Estado.PERSEGUINDO;
        if (corre) a=b+.28*Math.atan2(Math.sin(a-b),Math.cos(a-b));
        double curva=corre?.056:.035;
        int pano=0x2D2829, pele=0xA59882, sombra=0x100D13;
        for(int s:new int[]{-1,1}){
            double avanco=s*passo*(corre?.19:.11);
            double pe=.02+Math.max(0,s*Math.cos(ciclo))*.064;
            secao(c,i,a,sombra,avanco+.036,.072*s,pe,.052,.095,avanco,.072*s,pe+.085,.043,.05);
            secao(c,i,a,0x242026,avanco,.072*s,pe+.06,.04,.049,avanco*.42+.04,.071*s,.31,.055,.057);
            secao(c,i,a,pano,avanco*.42+.04,.071*s,.31,.055,.057,0,.065*s,.55,.08,.074);
            double cotovelo=curva-.045-avanco*.64;
            secao(c,i,a,pano,curva,.14*s,.79+sobe,.06,.068,cotovelo,.207*s,.55+sobe,.042,.043);
            double mao=curva+.075-avanco;
            secao(c,i,a,0x4F4441,cotovelo,.207*s,.55+sobe,.042,.043,mao,.19*s,.34+sobe,.024,.025);
            secao(c,i,a,pele,mao,.19*s,.34+sobe,.028,.03,mao+.027,.185*s,.272+sobe,.037,.019);
            for(int dedo=-1;dedo<=1;dedo++)
                secao(c,i,a,pele,mao+.026,.185*s+.018*dedo,.275+sobe,.009,.012,
                        mao+.055,.18*s+.024*dedo,.19+sobe+Math.abs(dedo)*.02,.003,.004);
        }
        secao(c,i,a,0x332930,-.045,0,.26+sobe,.182,.139,0,0,.58+sobe,.114,.091);
        secao(c,i,a,0x403437,0,0,.58+sobe,.114,.091,curva,0,.77+sobe,.177,.104);
        secao(c,i,a,0x25232A,curva,0,.77+sobe,.177,.104,curva+.02,0,.84+sobe,.093,.077);
        secao(c,i,a,0x17151A,curva+.02,0,.84+sobe,.093,.077,curva+.035,0,.91+sobe,.062,.061);
        double f=curva+.052,z=.935+sobe;

        secao(c,i,b,0x19171C,f-.03,0,z-.13,.124,.11,f,0,z+.045,.112,.113);
        secao(c,i,b,0x201D20,f,0,z+.045,.112,.113,f-.014,0,z+.131,.052,.06);
        secao(c,i,b,0x201D20,f-.014,0,z+.131,.052,.06,f-.014,0,z+.144,0,0);
        secao(c,i,b,0xB8A88C,f+.093,0,z-.104,.027,.016,f+.091,0,z-.008,.08,.049);
        secao(c,i,b,0xE9D9B7,f+.091,0,z-.008,.08,.049,f+.086,0,z+.072,.067,.04);
        secao(c,i,b,0xC8B99B,f+.086,0,z+.072,.067,.04,f+.079,0,z+.099,0,0);
        for(int s:new int[]{-1,1}){
            secao(c,i,b,0x110C11,f+.127,.036*s,z-.012,.019,.012,f+.124,.039*s,z+.028,.03,.015);
            secao(c,i,b,0xFFF4BA,f+.141,.036*s,z+.002,.005,.003,f+.141,.036*s,z+.014,.005,.003);
            secao(c,i,b,0x49322E,f+.128,.037*s,z-.012,.004,.006,f+.116,.034*s,z-.057,.001,.003);
        }
        secao(c,i,b,0x140D11,f+.115,0,z-.092,.007,.005,f+.131,0,z-.042,.021,.009);
    }

    private record Luz(double x,double y,double z,double raio,boolean fria) {}
    private final List<Luz> pontos=new ArrayList<>();
    private final int[] sombra=new int[640*640];
    private MapaJogo mapaLuz;
    private int energia=-1;
    private void prepararLuz(MapaJogo mapa) {
        int ativos=partida==null?0:partida.geradores();
        if(mapa==mapaLuz && energia==ativos)return;
        energia=ativos;
        mapaLuz=mapa;
        pontos.clear();
        Arrays.fill(sombra,255);
        for(ObjetoMapa o:mapa.getObjetos()){
            double x=o.getCentroX(),y=o.getCentroY();
            if(o.getTipo()==TipoObjeto.GERADOR && o.utilizado())
                pontos.add(new Luz(x,y,.88,1.42,false));
            if(o.getTipo()==TipoObjeto.ABAJUR) pontos.add(new Luz(x,y,.79,.98,false));
            if(o.getTipo()==TipoObjeto.MESA) pontos.add(new Luz(x+.23,y-.19,.55,.41,false));
            double w=o.getLarguraNoMundo()*.55, d=o.getProfundidadeNoMundo()*.55;
            for(int v=Math.max(0,(int)((y-d-.55)*16));v<Math.min(640,(y+d+.55)*16);v++)
                for(int u=Math.max(0,(int)((x-w-.55)*16));u<Math.min(640,(x+w+.55)*16);u++){
                    double dist=Math.hypot(Math.max(0,Math.abs(u/16.-x)-w), Math.max(0,Math.abs(v/16.-y)-d));
                    sombra[v*640+u]=Math.min(sombra[v*640+u],(int)(108+dist*290));
                }
        }
        for(int y=0;y<640;y++)for(int x=0;x<640;x++){
            double mx=(x+.5)/16,my=(y+.5)/16;
            double corredor=mapa.superior?13:13.85;
            boolean pertoTapete=(mx>1.55 && mx<38.45 && Math.abs(my-corredor)<.58)
                    || (mx>2.40 && mx<4.60 && my>2.95 && my<7.85)
                    || (!mapa.superior && mx>17.75 && mx<22.25 && my>17.15 && my<21.65);
            int tipo=mapa.pisoFrio(mx,my)?256:0;
            sombra[y*640+x]|=tipo|(pertoTapete?512:0);
        }
        for(int x:new int[]{3,11,23,28,36})
            pontos.add(new Luz(x+.5,mapa.superior?11.76:12.76,.95,.96,false));
        for(int p:new int[]{4,8,17,21,29,35}){
            pontos.add(new Luz(1.18,p,.85,1.48,true));
            pontos.add(new Luz(38.82,p,.85,1.48,true));
            pontos.add(new Luz(p,1.18,.85,1.48,true));
            pontos.add(new Luz(p,38.82,.85,1.48,true));
        }
    }

    private void atmosfera(Camera cam,Inimigo inimigo) {
        double tempo=System.nanoTime()*1e-9;
        int usadas=0;
        for(Luz l:pontos) {
            Vertice v=cam.transformar(l.x,l.y,l.z);
            if(v.z<.22 || v.z>11)continue;
            int x=(int)(larguraRender*.5+focal*v.x/v.z), y=(int)(alturaRender*.5-focal*v.y/v.z);
            if(x<0||x>=larguraRender||y<0||y>=alturaRender) continue;
            float[] distancia=areaInimigo.contem(x,y)?distanciaMovel:profundidades;
            if(distancia[y*larguraRender+x]>1/Math.max(.1,v.z-.27))continue;
            double cx=x*960./larguraRender,cy=y*640./alturaRender;
            double raio=Math.min(290,755*l.raio/v.z);
            double forca=(l.fria?.16:.54+.04*Math.sin(tempo*7+l.y))/(1+.085*v.z);
            if(usadas==halos.size()){
                var imagem=new javafx.scene.image.ImageView();
                imagem.setManaged(false);
                efeitos.getChildren().add(usadas,imagem);
                halos.add(imagem);
            }
            var halo=halos.get(usadas++);
            halo.setImage(l.fria?Mascaras.fria:Mascaras.quente);
            halo.setX(cx-raio);halo.setY(cy-raio);
            halo.setFitWidth(2*raio);halo.setFitHeight(2*raio);
            halo.setOpacity(forca);halo.setVisible(true);
        }
        for(int i=usadas;i<halos.size();i++)halos.get(i).setVisible(false);
        poeira.setVisible(lanternaLigada);
        if(lanternaLigada && tempo>=proximaPoeira){
            proximaPoeira=tempo+1./24;
            var pincel=poeira.getGraphicsContext2D();
            pincel.clearRect(0,0,448,400);
            int quantidade = larguraRender <= 576 ? 12 : 44;
            for(int k=1;k<=quantidade;k++){
                double x=480+219*Math.sin(k*37.8+tempo*.08+cam.cosYaw*.6);
                double y=320+196*Math.cos(k*11.6+tempo*.12+cam.senPitch);
                double alfa=Math.max(0,1-Math.hypot(x-480,y-320)/217);
                if(alfa>0){
                    pincel.setFill(Color.rgb(238,213,169,.24*alfa));
                    pincel.fillOval(x-256,y-120,1.8,1.8);
                }
            }
        }
    }
    private static final RadialGradient LUZ=new RadialGradient(0,0,480,320,395,false,CycleMethod.NO_CYCLE,
            new Stop(0,Color.rgb(255,222,158,.08)), new Stop(.29,Color.rgb(18,10,8,.12)),
            new Stop(.52,Color.rgb(6,8,12,.43)), new Stop(.68,Color.rgb(2,6,10,.79)),
            new Stop(1,Color.rgb(1,3,7,.967)));
    private static final RadialGradient PERIGO=new RadialGradient(0,0,480,320,530,false,CycleMethod.NO_CYCLE,
            new Stop(.34,Color.TRANSPARENT), new Stop(1,Color.rgb(137,16,8,.52)));

    private static WritableImage mascara(RadialGradient tinta,int w,int h) {
        int[] cores=new int[1024];
        var stops=tinta.getStops();
        int proximo=1;
        for(int k=0;k<cores.length;k++){
            double f=k/1023.;
            while(proximo<stops.size()-1 && stops.get(proximo).getOffset()<f)proximo++;
            Stop a=stops.get(proximo-1),b=stops.get(proximo);
            double peso=Math.max(0,Math.min(1,(f-a.getOffset())/(b.getOffset()-a.getOffset())));
            Color c=a.getColor().interpolate(b.getColor(),peso);
            int alpha=(int)Math.round(c.getOpacity()*255);
            cores[k]=alpha<<24 | (int)Math.round(c.getRed()*alpha)<<16 |
                    (int)Math.round(c.getGreen()*alpha)<<8 | (int)Math.round(c.getBlue()*alpha);
        }
        int[] dados=new int[w*h];
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){
            double r=Math.hypot(x+.5-tinta.getCenterX(),y+.5-tinta.getCenterY())/tinta.getRadius();
            dados[y*w+x]=cores[(int)Math.min(1023,r*1023)];
        }
        WritableImage img=new WritableImage(w,h);
        img.getPixelWriter().setPixels(0,0,w,h,PixelFormat.getIntArgbPreInstance(),dados,0,w);
        return img;
    }
    private static WritableImage halo(Color cor) {
        return mascara(new RadialGradient(0,0,64,64,64,false,CycleMethod.NO_CYCLE,
                new Stop(0,cor),new Stop(.24,cor.deriveColor(0,1,1,.49)),
                new Stop(1,cor.deriveColor(0,1,1,0))),128,128);
    }
    private static final class Mascaras {
        static final int[] lanterna=prepararLanterna();
        private static int[] prepararLanterna(){
            int[] valores=new int[960*640];
            mascara(LUZ,960,640).getPixelReader().getPixels(0,0,960,640,PixelFormat.getIntArgbInstance(),valores,0,960);
            for(int i=0;i<valores.length;i++)valores[i]=prepararMistura(valores[i]);
            return valores;
        }
        static final WritableImage perigo=mascara(PERIGO,960,640),
                fria=halo(Color.rgb(91,133,164)), quente=halo(Color.rgb(255,158,61));
    }

    private void preencherFundo(Camera camera, MapaJogo mapa) {
        final double inversoFocal = 1.0 / focal;
        final double uInicial = (0.5 - larguraRender / 2.0) * inversoFocal;
        final double passoU = inversoFocal;

        for (int linha = 0; linha < alturaRender; linha++) {
            double v = (alturaRender / 2.0 - linha - 0.5) * inversoFocal;
            double direcaoZ = camera.senPitch + v * camera.cosPitch;
            double frente = camera.cosPitch - v * camera.senPitch;
            int inicioLinha = linha * larguraRender;
            boolean olhaParaChao = direcaoZ < -0.000001;
            double distanciaPlano = olhaParaChao ? -camera.olhos / direcaoZ
                    : (1.48 - camera.olhos) / direcaoZ;

            if (Math.abs(direcaoZ) < .000001 || distanciaPlano > DISTANCIA_MAXIMA * 5) {
                int variacao = 11 * linha / alturaRender;
                int cor = rgb(23 + variacao, 28 + variacao, 39 + variacao);
                for (int i=inicioLinha; i<inicioLinha+larguraRender; i++)
                    if (profundidades[i] == 0) pixels[i] = cor;
                continue;
            }

            double mundoX = camera.x + distanciaPlano
                    * (frente * camera.cosYaw - uInicial * camera.senYaw);
            double mundoY = camera.y + distanciaPlano
                    * (frente * camera.senYaw + uInicial * camera.cosYaw);
            double passoX = -passoU * distanciaPlano * camera.senYaw;
            double passoY = passoU * distanciaPlano * camera.cosYaw;
            float profundidadeChao = (float)(1.0/distanciaPlano);
            int luz = Math.max(38,(int)(250/(1+.12*distanciaPlano)));
            for(int coluna=0;coluna<larguraRender;coluna++, mundoX+=passoX, mundoY+=passoY) {
                int indice=inicioLinha+coluna;
                if (profundidades[indice] > profundidadeChao + 1e-6f) continue;
                int pos=(((int)(mundoX*128))&511)+((((int)(mundoY*128))&511)<<9);
                int material=Acabamento.TETO[pos];
                int intensidade=luz;
                if(olhaParaChao){
                    boolean dentro=mundoX>=0 && mundoX<40 && mundoY>=0 && mundoY<40;
                    int amostra=dentro?sombra[(int)(mundoY*16)*640+(int)(mundoX*16)]:255;
                    if(dentro)intensidade=luz*(amostra&255)>>8;
                    boolean frio=(amostra&256)!=0 || !dentro && mapa.pisoFrio(mundoX,mundoY);
                    material=frio?Acabamento.LADRILHO[pos]:Acabamento.MADEIRA[pos];
                    if((amostra&512)!=0){
                        double corredor=mapa.superior?13:13.85;
                        if(mundoX>1.6 && mundoX<38.4 && Math.abs(mundoY-corredor)<.54)
                            material=Acabamento.TAPETE[((int)((mundoY-corredor+.54)*236))+
                                (((int)(mundoX*104)&255)<<8)];
                        if(mundoX>2.45 && mundoX<4.55 && mundoY>3 && mundoY<7.8)
                            material=Acabamento.TAPETE[(int)((mundoX-2.45)*121)+((int)((mundoY-3)*53)<<8)];
                        if(!mapa.superior && mundoX>17.8&&mundoX<22.2&&mundoY>17.2&&mundoY<21.6)
                            material=Acabamento.TAPETE[(int)((mundoX-17.8)*58)+((int)((mundoY-17.2)*58)<<8)];
                    }
                }
                pixels[indice]=0xff000000 | ((((material&0xff00ff)*intensidade)>>>8)&0xff00ff)
                        | ((((material&0xff00)*intensidade)>>>8)&0xff00);
                profundidades[indice] = profundidadeChao;

            }
        }
    }

    private static int rgb(int r, int g, int b) {
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private void renderizarParedes(MapaJogo mapa, Camera camera) {
        double abertura = TAN_MEIO_FOV / Math.max(.26, camera.cosPitch
                - Math.abs(camera.senPitch) * alturaRender / (2 * focal));
        raios.projetar(mapa, camera.x, camera.y, camera.cosYaw, camera.senYaw, abertura, larguraRender);
        if (facesParedesCache == null || mapaCacheParedes != mapa || garagemCache != mapa.garagemAberta()) {
            garagemCache = mapa.garagemAberta();
            mapaCacheParedes = mapa;
            facesParedesCache = construirFacesParedes(mapa);
        }
        double distanciaMaximaQuadrada = (DISTANCIA_MAXIMA + 1.5)
                * (DISTANCIA_MAXIMA + 1.5);
        boolean nivelada=camera.senPitch==0;
        if(nivelada) Arrays.fill(profundidadeColuna,0);
        for (FaceParede p : facesParedesCache) {
            if (!raios.alcanca(p.a,p.b,p.c,p.d)) continue;
            double dx = p.centroX - camera.x;
            double dy = p.centroY - camera.y;
            if (dx * dx + dy * dy > distanciaMaximaQuadrada) continue;

            if (p.lado == 0 && camera.x > p.a) continue;
            if (p.lado == 1 && camera.x < p.c) continue;
            if (p.lado == 2 && camera.y > p.b) continue;
            if (p.lado == 3 && camera.y < p.d) continue;

            double frente = dx * camera.cosYaw + dy * camera.senYaw;
            double lateral = -dx * camera.senYaw + dy * camera.cosYaw;
            if (frente < -1.5 || Math.abs(lateral) > Math.max(0, frente)
                    * abertura + 2.0) continue;

            int tinta = p.tinta;
            double x0 = p.lado == 1 ? p.c : p.a, x1 = p.lado < 2 ? x0 : p.c;
            double y0 = p.lado == 3 ? p.d : p.b, y1 = p.lado < 2 ? p.d : y0;
            double luz = p.lado < 2 ? .92 : .80;
            if(nivelada){
                projetarParedeNivelada(camera,p,x0,y0,x1,y1,luz);
                continue;
            }
            faixaParede(camera,x0,y0,x1,y1,0,.055,0x312727,luz);
            faixaParede(camera,x0,y0,x1,y1,.055,.36,tinta,luz*.63);
            faixaParede(camera,x0,y0,x1,y1,.36,.39,0x48352D,luz);
            faixaParede(camera,x0,y0,x1,y1,.39,1.41,tinta,luz);
            faixaParede(camera,x0,y0,x1,y1,1.41,1.48,0x413334,luz);
        }
        if(nivelada) preencherColunas(camera.olhos);
    }

    private float[] profundidadeColuna;
    private FaceParede[] faceColuna;
    private int[] texturaColuna;
    private static final double[] ALTURAS={0,.055,.36,.39,1.41,1.48};
    private final java.util.Map<Integer,int[]> paletas=new java.util.HashMap<>();
    private int[] tons(int cor){
        return paletas.computeIfAbsent(cor,c->{
            int[] tabela=new int[128];
            for(int i=0;i<128;i++) tabela[i]=Acabamento.cor(c,i-64);
            return tabela;
        });
    }

    private void projetarParedeNivelada(Camera cam,FaceParede p,double x0,double y0,double x1,double y1,double luz){
        Vertice a=cam.transformar(x0,y0,cam.olhos), b=cam.transformar(x1,y1,cam.olhos);
        if(a.z<PLANO_PROXIMO && b.z<PLANO_PROXIMO)return;
        double brilhoFace=brilho(Math.max(PLANO_PROXIMO,(a.z+b.z)*.5))*luz;
        double za=Math.max(PLANO_PROXIMO,a.z),zb=Math.max(PLANO_PROXIMO,b.z);
        double xa=a.x,xb=b.x;
        if(a.z<za)xa+=(b.x-a.x)*(za-a.z)/(b.z-a.z);
        if(b.z<zb)xb+=(a.x-b.x)*(zb-b.z)/(a.z-b.z);
        double ca=larguraRender*.5+focal*xa/za,cb=larguraRender*.5+focal*xb/zb;
        int inicio=Math.max(0,(int)Math.ceil(Math.min(ca,cb)-.50000001));
        int fim=Math.min(larguraRender-1,(int)Math.floor(Math.max(ca,cb)-.49999999));
        if(inicio>fim || ca==cb)return;
        boolean eixoX=p.lado<2;
        double invDist=1/(eixoX?x0-cam.x:y0-cam.y);
        double u=(inicio+.5-larguraRender*.5)/focal;
        double dx=cam.cosYaw-u*cam.senYaw,dy=cam.senYaw+u*cam.cosYaw;
        double passoX=-cam.senYaw/focal,passoY=cam.cosYaw/focal;
        for(int x=inicio;x<=fim;x++,dx+=passoX,dy+=passoY){
            float inv=(float)((eixoX?dx:dy)*invDist);
            if(inv<=profundidadeColuna[x])continue;
            profundidadeColuna[x]=inv;
            faceColuna[x]=p;
            texturaColuna[x]=((int)(192*(eixoX?cam.y+dy/inv:cam.x+dx/inv)))&255;
        }
        p.tons[0]=tons(sombrear(0x312727,brilhoFace));
        p.tons[1]=tons(sombrear(p.tinta,brilhoFace*.63));
        p.tons[2]=tons(sombrear(0x48352D,brilhoFace));
        p.tons[3]=tons(sombrear(p.tinta,brilhoFace));
        p.tons[4]=tons(sombrear(0x413334,brilhoFace));
    }

    private void preencherColunas(double olhos){
        for(int x=0;x<larguraRender;x++){
            float inv=profundidadeColuna[x];
            if(inv==0)continue;
            double escala=focal*inv, passo=192/escala;
            int tx=texturaColuna[x];
            for(int faixa=0;faixa<5;faixa++){
                int topo=Math.max(0,(int)Math.ceil(alturaRender*.5-(ALTURAS[faixa+1]-olhos)*escala-.5));
                int fim=Math.min(alturaRender,(int)Math.ceil(alturaRender*.5-(ALTURAS[faixa]-olhos)*escala-.5));
                double v=olhos*192+(alturaRender*.5-topo-.5)*passo;
                int[] cores=faceColuna[x].tons[faixa];
                for(int y=topo,i=topo*larguraRender+x;y<fim;y++,i+=larguraRender,v-=passo){
                    int tom=Acabamento.PAPEL_COLUNA[(tx<<8)+((int)v&255)];
                    if(faixa<3)tom=(tx&31)<3?-24:tom/2;
                    pixels[i]=cores[tom+64];
                    profundidades[i]=inv;
                }
            }
        }
    }

    private Camera cameraParede;
    private boolean paredeX;
    private double baseParede;
    private void faixaParede(Camera camera, double x0, double y0, double x1, double y1,
                             double base, double topo, int cor, double luz) {
        cameraParede=camera;
        paredeX=x0==x1;
        baseParede=base;
        face(camera, x0,y0,base, x1,y1,base, x1,y1,topo, x0,y0,topo, cor,luz);
        cameraParede=null;
    }

    private List<FaceParede> construirFacesParedes(MapaJogo mapa) {
        List<FaceParede> faces = new ArrayList<>();
        for (int y = 0; y < MapaJogo.ALTURA; y++) {
            for (int x = 0; x < MapaJogo.LARGURA; x++) {
                if (!mapa.celulaParede(x, y)) continue;
                for(int lado=0;lado<4;lado++){
                    int nx=x+(lado==0?-1:lado==1?1:0), ny=y+(lado==2?-1:lado==3?1:0);
                    boolean lateral=mapa.interna(x,y) && (lado<2)!=mapa.horizontal(x,y);

                    boolean faceInternaDoPerimetro=(x==0 && lado==1) || (x==39 && lado==0)
                            || (y==0 && lado==3) || (y==39 && lado==2);
                    if(lateral || faceInternaDoPerimetro || !mapa.celulaParede(nx,ny))
                        faces.add(new FaceParede(mapa,x,y,lado));
                }
            }
        }
        return faces;
    }

    private static final int[] CORES_TERREO={
        0x99928A,0x78695D,0x748777,0x786F60,0x937B69,0x827885,0x706459,0x8A9692,0x6F7574
    };
    private static final int[] CORES_SUPERIOR={
        0x928778,0x899598,0x887B71,0x786F62,0x8E8074,0x657D97,0x909889,0x788681,0x867580
    };

    private static final class FaceParede {
        final int[][] tons=new int[5][];
        final int x, y, lado, tinta;
        final double centroX, centroY;

        final double a,b,c,d;
        FaceParede(MapaJogo mapa,int x, int y, int lado) {
            a=mapa.x0(x,y); b=mapa.y0(x,y); c=mapa.x1(x,y); d=mapa.y1(x,y);
            this.x = x;
            this.y = y;
            this.lado = lado;
            centroX = x + 0.5;
            centroY = y + 0.5;
            double ladoX=lado==0?a-.12:lado==1?c+.12:centroX;
            double ladoY=lado==2?b-.12:lado==3?d+.12:centroY;
            int sala=mapa.sala(ladoX,ladoY);
            int[] cores=mapa.superior?CORES_SUPERIOR:CORES_TERREO;
            tinta=mapa.portao(x,y)?0xAB503B:cores[sala];
        }
    }

    private void renderizarCaixa(Peca p, Camera camera) {
        double x0 = p.minX, x1 = p.maxX;
        double y0 = p.minY, y1 = p.maxY;
        if (!raios.alcanca(x0,y0,x1,y1)) return;
        double z0 = p.zMin, z1 = p.zMax;
        double centroX = (x0 + x1) * 0.5 - camera.x;
        double centroY = (y0 + y1) * 0.5 - camera.y;
        if (centroX * centroX + centroY * centroY >
                (DISTANCIA_MAXIMA + 2) * (DISTANCIA_MAXIMA + 2)) return;

        double frente = centroX*camera.cosYaw + centroY*camera.senYaw;
        double margem = (Math.abs(camera.cosYaw)*(x1-x0) + Math.abs(camera.senYaw)*(y1-y0))*.5;
        if (frente + margem <= 0) return;
        if (camera.y <= y0) face(camera, x0, y0, z0, x1, y0, z0,
                x1, y0, z1, x0, y0, z1, p.cor, 0.80);
        if (camera.y >= y1) face(camera, x1, y1, z0, x0, y1, z0,
                x0, y1, z1, x1, y1, z1, p.cor, 0.80);
        if (camera.x <= x0) face(camera, x0, y1, z0, x0, y0, z0,
                x0, y0, z1, x0, y1, z1, p.cor, 0.90);
        if (camera.x >= x1) face(camera, x1, y0, z0, x1, y1, z0,
                x1, y1, z1, x1, y0, z1, p.cor, 0.90);
        if (camera.olhos >= z1) face(camera, x0, y0, z1, x1, y0, z1,
                x1, y1, z1, x0, y1, z1, p.cor, 1.10);
        if (camera.olhos <= z0) face(camera, x0, y1, z0, x1, y1, z0,
                x1, y0, z0, x0, y0, z0, p.cor, 0.58);
    }

    private void face(Camera camera,
            double ax, double ay, double az,
            double bx, double by, double bz,
            double cx, double cy, double cz,
            double dx, double dy, double dz,
            int cor, double orientacao) {
        Vertice a = camera.transformar(ax, ay, az);
        Vertice b = camera.transformar(bx, by, bz);
        Vertice c = camera.transformar(cx, cy, cz);
        Vertice d = camera.transformar(dx, dy, dz);

        double mediaZ = Math.max(PLANO_PROXIMO,
                (a.z + b.z + c.z + d.z) / 4.0);
        int corSombreada = sombrear(cor, orientacao * brilho(mediaZ));
        desenharTrianguloRecortado(a, b, c, corSombreada);
        desenharTrianguloRecortado(a, c, d, corSombreada);
    }

    private void desenharTrianguloRecortado(Vertice a, Vertice b,
            Vertice c, int cor) {
        if(a.z>=PLANO_PROXIMO && b.z>=PLANO_PROXIMO && c.z>=PLANO_PROXIMO){
            rasterizarTriangulo(a,b,c,cor);
            return;
        }
        entradaRecorte[0] = a;
        entradaRecorte[1] = b;
        entradaRecorte[2] = c;
        Vertice[] entrada = entradaRecorte;
        Vertice[] recortados = saidaRecorte;
        int contagem = 0;
        Vertice anterior = entrada[2];
        boolean anteriorVisivel = anterior.z >= PLANO_PROXIMO;
        for (Vertice atual : entrada) {
            boolean atualVisivel = atual.z >= PLANO_PROXIMO;
            if (atualVisivel != anteriorVisivel) {
                double t = (PLANO_PROXIMO - anterior.z) / (atual.z - anterior.z);
                recortados[contagem++] = new Vertice(
                        anterior.x + (atual.x - anterior.x) * t,
                        anterior.y + (atual.y - anterior.y) * t,
                        PLANO_PROXIMO);
            }
            if (atualVisivel) recortados[contagem++] = atual;
            anterior = atual;
            anteriorVisivel = atualVisivel;
        }
        if (contagem < 3) return;

        for (int i = 1; i < contagem - 1; i++) {
            rasterizarTriangulo(recortados[0], recortados[i],
                    recortados[i + 1], cor);
        }
    }

    private void rasterizarTriangulo(Vertice a, Vertice b, Vertice c, int cor) {
        double ax = larguraRender / 2.0 + focal * a.x / a.z;
        double ay = alturaRender / 2.0 - focal * a.y / a.z;
        double bx = larguraRender / 2.0 + focal * b.x / b.z;
        double by = alturaRender / 2.0 - focal * b.y / b.z;
        double cx = larguraRender / 2.0 + focal * c.x / c.z;
        double cy = alturaRender / 2.0 - focal * c.y / c.z;
        double area = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax);
        if (Math.abs(area) < 1e-9) return;

        int esquerda = Math.max(0, (int) Math.floor(Math.min(ax, Math.min(bx, cx))));
        int direita = Math.min(larguraRender - 1, (int) Math.ceil(Math.max(ax, Math.max(bx, cx))));
        int topo = Math.max(0, (int) Math.floor(Math.min(ay, Math.min(by, cy))));
        int base = Math.min(alturaRender - 1, (int) Math.ceil(Math.max(ay, Math.max(by, cy))));
        if (direita < esquerda || base < topo) return;

        double invA = 1.0 / a.z, invB = 1.0 / b.z, invC = 1.0 / c.z;
        double invArea = 1.0 / area;
        double passoAX = (by - cy) * invArea;
        double passoAY = (cx - bx) * invArea;
        double passoBX = (cy - ay) * invArea;
        double passoBY = (ax - cx) * invArea;
        double pxInicial = esquerda + 0.5;
        double pyInicial = topo + 0.5;
        double pesoARow = ((bx - pxInicial) * (cy - pyInicial)
                - (by - pyInicial) * (cx - pxInicial)) * invArea;
        double pesoBRow = ((cx - pxInicial) * (ay - pyInicial)
                - (cy - pyInicial) * (ax - pxInicial)) * invArea;

        double passoCX = -passoAX - passoBX;
        double ia = passoAX == 0 ? 0 : -1 / passoAX;
        double ib = passoBX == 0 ? 0 : -1 / passoBX;
        double ic = passoCX == 0 ? 0 : -1 / passoCX;
        double dz = passoAX * (invA-invC) + passoBX * (invB-invC);
        Camera cam = cameraParede;
        if (cam != null && cor != ultimaCor) {
            paleta=tons(cor);
            ultimaCor = cor;
        }
        for (int y=topo; y<=base; y++, pesoARow+=passoAY, pesoBRow+=passoBY) {
            double wa=pesoARow+1e-9, wb=pesoBRow+1e-9, wc=1-pesoARow-pesoBRow+1e-9;
            double min=0, max=direita-esquerda;
            if (passoAX>0) min=Math.max(min,wa*ia);
            else if (passoAX<0) max=Math.min(max,wa*ia);
            else if (wa<0) continue;
            if (passoBX>0) min=Math.max(min,wb*ib);
            else if (passoBX<0) max=Math.min(max,wb*ib);
            else if (wb<0) continue;
            if (passoCX>0) min=Math.max(min,wc*ic);
            else if (passoCX<0) max=Math.min(max,wc*ic);
            else if (wc<0) continue;
            if (min>max) continue;
            int offset=(int)Math.ceil(min);
            int inicio=y*larguraRender+esquerda+offset, fim=y*larguraRender+esquerda+(int)max;
            double z=invC+pesoARow*(invA-invC)+pesoBRow*(invB-invC)+offset*dz;
            if (cam == null) {
                for (int i=inicio;i<=fim;i++,z+=dz) {
                    if ((float)z <= profundidades[i]+1e-6f) continue;
                    profundidades[i]=(float)z;
                    pixels[i]=cor;
                }
                continue;
            }
            double v=(alturaRender*.5-y-.5)/focal;
            double frente=cam.cosPitch-v*cam.senPitch;
            double vertical=cam.senPitch+v*cam.cosPitch;
            double origem=paredeX?cam.y:cam.x;
            double passo=(paredeX?cam.cosYaw:-cam.senYaw)/focal;
            double lateral=frente*(paredeX?cam.senYaw:cam.cosYaw)
                    +(esquerda+offset+.5-larguraRender*.5)*passo;
            for (int i=inicio;i<=fim;i++,z+=dz,lateral+=passo) {
                float profundidade=(float)z;
                if (profundidade <= profundidades[i]+1e-6f) continue;
                profundidades[i]=profundidade;
                double dist=1.0/profundidade;
                int tx=(int)((origem+lateral*dist)*192)&255;
                int ty=(int)((cam.olhos+vertical*dist)*192)&255;
                int tom=Acabamento.PAPEL[ty*256+tx];
                if (baseParede<.39) tom=(tx&31)<3?-24:tom/2;
                pixels[i]=paleta[64+tom];
            }
        }
    }

    private int[] paleta;
    private int ultimaCor;

    private static final class Camera {
        final double x, y, olhos, cosYaw, senYaw, cosPitch, senPitch;

        boolean igual(Camera c) {
            return c != null && x == c.x && y == c.y && olhos == c.olhos
                    && cosYaw == c.cosYaw && senYaw == c.senYaw
                    && cosPitch == c.cosPitch && senPitch == c.senPitch;
        }

        Camera(Jogador jogador) {
            olhos = jogador.sobCama() ? 0.044 : OLHOS_Z;
            x = jogador.getX();
            y = jogador.getY();
            cosYaw = Math.cos(jogador.getAngulo());
            senYaw = Math.sin(jogador.getAngulo());
            cosPitch = Math.cos(jogador.getInclinacaoCamera());
            senPitch = Math.sin(jogador.getInclinacaoCamera());
        }

        Vertice transformar(double x, double y, double z) {
            double dx = x - this.x;
            double dy = y - this.y;
            double dz = z - olhos;
            double frente = dx * cosYaw + dy * senYaw;
            return new Vertice(-dx * senYaw + dy * cosYaw,
                    -frente * senPitch + dz * cosPitch,
                    frente * cosPitch + dz * senPitch);
        }
    }

    private static final class Vertice {
        final double x, y, z;
        Vertice(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    private static double brilho(double distancia) {
        return Math.max(0.30, Math.min(1, 1.0 / (1.0 + distancia * 0.085)));
    }

    private static int sombrear(int cor, double fator) {
        int r = Math.min(255, Math.max(0, (int) (((cor >>> 16) & 255) * fator)));
        int g = Math.min(255, Math.max(0, (int) (((cor >>> 8) & 255) * fator)));
        int b = Math.min(255, Math.max(0, (int) ((cor & 255) * fator)));
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private List<Peca> obterPecas(MapaJogo mapa) {
        long versao=4*mapa.versaoObjetos()+(partida==null?0:partida.geradores());
        if (pecasCache == null || mapaCacheObjetos != mapa || versaoCacheObjetos != versao) {
            pecasCache = construirPecas(mapa);
            mapaCacheObjetos = mapa;
            versaoCacheObjetos = versao;
        }
        return pecasCache;
    }

    private List<Peca> construirPecas(MapaJogo mapa) {
        List<Peca> pecas = new ArrayList<>();
        decorar(pecas,mapa);
        for (ObjetoMapa o : mapa.getObjetos()) {
            double w = o.getLargura();
            double d = o.getProfundidade();
            double h = o.getAlturaRelativa();
            double borda = Math.min(0.055, Math.min(w, d) * 0.14);

            switch (o.getTipo()) {
                case ESCADA:
                    for (int degrau=0; degrau<10; degrau++) {
                        double y = d/2 - (degrau+1)*d/10;
                        double z = h*(degrau+1)/10;
                        adicionarPeca(pecas,o,-w/2,y,w/2,y+d/10,0,z,0x684331);
                        adicionarPeca(pecas,o,-w/2,y,w/2,y+d/10,z,z+.016,0xD7A76E);
                        for (int lado : new int[]{-1,1}) {
                            double x = lado*(w/2-.04);
                            adicionarPeca(pecas,o,x-.04,y,x+.04,y+.07,z,Math.min(1.15,z+.34),0x447D79);
                        }
                    }
                    break;
                case CAIXOTE:
                    adicionarPeca(pecas,o,-.47,-.47,.47,.47,0,h,0x815337);
                    for (double y : new double[]{-.34,.34})
                        adicionarPeca(pecas,o,-.48,y-.036,.48,y+.036,0,h+.01,0x392D28);
                    break;
                case COFRE:
                    adicionarPeca(pecas,o,-.39,-.32,.39,.32,0,h,0x283343);
                    adicionarPeca(pecas,o,-.4,-.33,.4,.33,.42,.49,o.utilizado()?0x68C8A0:0xBA88FF);
                    for (int i=-1;i<=1;i++)
                        adicionarPeca(pecas,o,i*.14-.04,-.34,i*.14+.04,.34,.23,.3,0xDFD9BA);
                    break;
                case SAIDA:
                    adicionarPeca(pecas, o, -w/2, -d/2, w/2, d/2, 0, h, 0x234841);
                    for (int i=-1; i<=1; i++)
                        adicionarPeca(pecas, o, i*.26-.06, -d/2-.02, i*.26+.06, d/2+.02, .62, .74, 0x8FFFCC);
                    adicionarPeca(pecas, o, -.30, -d/2-.02, .30, d/2+.02, .35, .41, 0xC0AE86);
                    break;
                case GERADOR:
                    adicionarPeca(pecas, o, -w/2, -d/2, w/2, d/2, 0, .5, 0x38434B);
                    adicionarPeca(pecas, o, -w/2-.01, -d/2-.01, w/2+.01, d/2+.01, .42, .49,
                            o.utilizado() ? 0x69F6A1 : 0xF65235);
                    for (int i=-1; i<=1; i++)
                        adicionarPeca(pecas, o, i*.29-.084, -.23, i*.29+.084, .23, .5, h, 0xCEAE75);
                    break;
                case ANOTACAO:
                    adicionarPeca(pecas,o,-.46,-.25,.46,.25,.33,.39,0x966849);
                    for(double a:new double[]{-.43,.37})for(double b:new double[]{-.22,.16})
                        adicionarPeca(pecas,o,a,b,a+.07,b+.07,0,.33,0x594033);
                    adicionarPeca(pecas,o,-.27,-.17,.24,.13,.39,.399,0xEED7A4);
                    break;
                case MESA:
                    if (!o.utilizado()) {
                        adicionarPeca(pecas,o,-.23,-.10,.13,.18,h,h+.045,0xA03F30);
                        adicionarPeca(pecas,o,-.22,-.09,.12,.17,h+.045,h+.055,0xFFE199);
                        adicionarPeca(pecas,o,-.06,-.10,-.04,.18,h+.055,h+.06,0x9F7957);
                        adicionarPeca(pecas,o,.20,-.22,.27,-.15,h,h+.19,0xF5DCA3);
                        adicionarPeca(pecas,o,.22,-.20,.25,-.17,h+.19,h+.25,0xFF9B39);
                    }

                    adicionarPeca(pecas, o, -w / 2, -d / 2, w / 2, d / 2,
                            h * 0.82, h, MADEIRA_CLARA);
                    for (int sx = -1; sx <= 1; sx += 2) {
                        for (int sy = -1; sy <= 1; sy += 2) {
                            double x = sx < 0 ? -w / 2 : w / 2 - borda;
                            double y = sy < 0 ? -d / 2 : d / 2 - borda;
                            adicionarPeca(pecas, o, x, y, x + borda, y + borda,
                                    0, h * 0.82, MADEIRA);
                        }
                    }
                    break;
                case ESTANTE:
                    adicionarPeca(pecas, o, -w / 2, -d / 2, -w / 2 + borda, d / 2,
                            0, h, MADEIRA_ESCURO);
                    adicionarPeca(pecas, o, w / 2 - borda, -d / 2, w / 2, d / 2,
                            0, h, MADEIRA_ESCURO);
                    adicionarPeca(pecas, o, -w / 2, -d / 2, w / 2, -d / 2 + borda,
                            0, h, VERDE);
                    adicionarPeca(pecas, o, -w / 2, -d / 2, w / 2, d / 2,
                            h - borda, h, MADEIRA);
                    for (int i = 0; i < 3; i++) {
                        double z = h * (0.18 + i * 0.25);
                        adicionarPeca(pecas, o, -w / 2, -d / 2, w / 2, d / 2,
                                z, z + borda * 0.65, MADEIRA_CLARA);
                        int[] lombadas = {0xA05039,0x927A43,0x37525B,0x613D46,0xB29A75};
                        for (int l=0;l<5;l++) {
                            int indice = (o.getX()+o.getY()+i+l)%5;
                            double inicio = -.34 + l*.112;
                            adicionarPeca(pecas,o,inicio,-.12,inicio+.093,.15,
                                    z+borda*.65,z+h*(.16+.016*indice),lombadas[indice]);
                        }
                    }
                    break;
                case ARMARIO:
                    construirArmario(pecas, o, w, d, h, borda);
                    break;
                case CAMA:

                    adicionarPeca(pecas, o, -w / 2, -d / 2, w / 2, d / 2,
                            h * 0.34, h * 0.38, MADEIRA);
                    adicionarPeca(pecas, o, -w / 2 + 0.015, -d / 2 + 0.015,
                            w / 2 - 0.015, d / 2 - 0.015,
                            h * 0.38, h * 0.82, COLCHAO);
                    adicionarPeca(pecas, o, -w / 2 + 0.022, d * 0.06,
                            w / 2 - 0.022, d / 2 - 0.025,
                            h * 0.82, h * 0.86, COBERTOR);
                    adicionarPeca(pecas, o, -w / 2 + 0.09, -d / 2 + 0.08,
                            w / 2 - 0.09, -d / 2 + d * 0.25,
                            h * 0.82, h, TRAVESSEIRO);
                    adicionarPeca(pecas, o, -w / 2, -d / 2, w / 2, -d / 2 + borda,
                            0, h * 1.38, MADEIRA_ESCURO);
                    break;
                default:
                    Mobiliario.montar(o,(a,b,c,e,z,t,cor)->adicionarPeca(pecas,o,a,b,c,e,z,t,cor));
                    break;
            }
        }
        return pecas;
    }

    private static Peca noVao(MapaJogo.Portal p,double a,double b,double c,double d,double z,double t,int cor){
        double x=p.x(),y=p.y();
        return p.horizontal()?new Peca(x+a,y+.5+b,x+c,y+.5+d,z,t,cor)
                             :new Peca(x+.5+b,y+a,x+.5+d,y+c,z,t,cor);
    }

    private boolean portaVisivel(MapaJogo.Portal p){
        return raios.alcanca(p.x()-(p.horizontal()?0:1),p.y()-(p.horizontal()?1:0),
                p.x()+(p.horizontal()?0:1),p.y()+(p.horizontal()?1:0));
    }

    private void desenharPorta(MapaJogo.Portal p,Camera cam){
        double u=p.localU(cam.x,cam.y),v=p.localV(cam.x,cam.y);
        Mobiliario.Caixa folha=(a,b,c,d,z,t,cor)->{
            double ax=p.mundoX(a,b),ay=p.mundoY(a,b),bx=p.mundoX(c,b),by=p.mundoY(c,b);
            double cx=p.mundoX(c,d),cy=p.mundoY(c,d),dx=p.mundoX(a,d),dy=p.mundoY(a,d);
            if(v<b)face(cam,ax,ay,z,bx,by,z,bx,by,t,ax,ay,t,cor,.86);
            if(v>d)face(cam,cx,cy,z,dx,dy,z,dx,dy,t,cx,cy,t,cor,.86);
            if(u<a)face(cam,dx,dy,z,ax,ay,z,ax,ay,t,dx,dy,t,cor,.76);
            if(u>c)face(cam,bx,by,z,cx,cy,z,cx,cy,t,bx,by,t,cor,.76);
            if(cam.olhos>=t)face(cam,ax,ay,t,bx,by,t,cx,cy,t,dx,dy,t,cor,1.1);
            if(cam.olhos<=z)face(cam,dx,dy,z,cx,cy,z,bx,by,z,ax,ay,z,cor,.58);
        };
        int madeira=p.horizontal()?0x70412C:0x664332;
        if(p.visor()){
            folha.por(.04,-.031,.96,.031,.008,.59,madeira);
            folha.por(.04,-.031,.96,.031,1.055,1.165,madeira);
            folha.por(.04,-.031,.14,.031,.59,1.055,madeira);
            folha.por(.86,-.031,.96,.031,.59,1.055,madeira);
            for(int k=0;k<6;k++)folha.por(.14+k*.14,0,.148+k*.14,.006,.59,1.055,0x82918D);
            for(int k=0;k<4;k++)folha.por(.14,0,.86,.006,.62+k*.13,.63+k*.13,0x82918D);
        }else folha.por(.04,-.031,.96,.031,.008,1.165,madeira);
        for(int i=0;i<2;i++)for(int k=0;k<2;k++){
            if(p.visor() && k==1)continue;
            double x=.102+i*.425,z=k==0?.09:.59,t=k==0?.50:1.08;
            folha.por(x,-.036,x+.37,.036,z,t,0xAE7950);
            folha.por(x+.017,-.039,x+.353,.039,z+.018,t-.018,0x42291F);
            folha.por(x+.043,-.042,x+.327,.042,z+.046,t-.046,0x865439);
        }
        folha.por(.853,-.046,.927,.046,.45,.635,0x322320);
        folha.por(.866,-.055,.914,.055,.472,.512,0xDAAF5F);
        folha.por(.863,-.088,.914,.088,.546,.59,0xB88741);
        double altura=p.sinal()?.48:.548;
        folha.por(.766,-.094,.913,-.077,altura,altura+.032,0xF4C477);
        folha.por(.766,.077,.913,.094,altura,altura+.032,0xF4C477);
    }

    private void decorar(List<Peca> pecas,MapaJogo mapa) {
        for (var porta:mapa.portais()) {
            for(double lado:new double[]{-.045,.955}) {
                pecas.add(noVao(porta,lado,-.108,lado+.09,.108,0,1.23,0x59392A));
                pecas.add(noVao(porta,lado+.022,-.12,lado+.063,.12,0,1.23,0x966645));
            }
            pecas.add(noVao(porta,-.06,-.115,1.06,.115,1.16,1.24,0x754A32));
            pecas.add(noVao(porta,-.08,-.13,1.08,.13,1.23,1.26,0xA2764D));
            pecas.add(noVao(porta,-.012,-.08,1.012,.08,1.24,1.48,0x554943));
            pecas.add(noVao(porta,0,-.105,1,.105,0,.009,0x966942));
        }

        double parede=mapa.superior?11.58:12.58;
        for(int i:new int[]{3,11,23,28,36}){
            double x=i+.5;
            pecas.add(new Peca(x-.045,parede,x+.045,parede+.06,.74,.98,0x50392A));
            pecas.add(new Peca(x-.025,parede,x+.025,parede+.16,.79,.82,0xB08A52));
            pecas.add(new Peca(x-.067,parede+.09,x+.067,parede+.21,.82,1.04,0xFFDC8F));
            for(double z:new double[]{.81,1.04})
                pecas.add(new Peca(x-.08,parede+.075,x+.08,parede+.23,z,z+.023,0x754B28));
        }
        for(int i:new int[]{9,15,26,34}) retrato(pecas,i+.5,parede,1);
        if(!mapa.superior)retrato(pecas,3.5,9.42,-1);

        if(!mapa.superior){

        pecas.add(new Peca(3.81,1.28,5.19,1.93,0,.012,0x896B47));
        for(int k=0;k<6;k++)pecas.add(new Peca(3.85,1.32+k*.10,5.15,1.34+k*.10,.012,.016,0x644C34));
        pecas.add(new Peca(1.01,5.02,1.07,5.95,.91,1.01,0x80553B));
        for(double gancho:new double[]{5.17,5.49,5.81})
            pecas.add(new Peca(1.07,gancho,1.15,gancho+.035,.94,.985,0xBC9764));
        pecas.add(new Peca(1.08,5.45,1.14,5.57,.45,.95,0x70544F));
        double x=1.58,y=9.28;
        pecas.add(new Peca(x-.19,y-.12,x+.19,y+.12,0,1.28,0x66432F));
        pecas.add(new Peca(x-.16,y-.14,x+.16,y-.12,.85,1.20,0xE4CA93));
        for(int k=0;k<12;k++){
            double ang=k*Math.PI/6, u=x+.133*Math.sin(ang), z=1.025+.145*Math.cos(ang);
            pecas.add(new Peca(u-.009,y-.151,u+.009,y-.14,z-.009,z+.009,0x342426));
        }
        for(double ang:new double[]{(3+17/60.)*Math.PI/6,17*Math.PI/30}){
            int n=ang<1.75?7:12;
            for(int k=0;k<n;k++){
                double u=x+k*.01*Math.sin(ang),z=1.025+k*.01*Math.cos(ang);
                pecas.add(new Peca(u-.008,y-.155,u+.008,y-.151,z-.008,z+.008,0x302423));
            }
        }
        pecas.add(new Peca(x-.012,y-.14,x+.012,y-.12,.39,.84,0xD3A25C));
        pecas.add(new Peca(x-.065,y-.15,x+.065,y-.13,.30,.40,0xC19A4B));
        }

        double divisoria=mapa.superior?26.58:25.58;
        pecas.add(new Peca(divisoria,22.25,divisoria+.055,23.0,.46,1.10,0x475F4B));
        for(int k=0;k<6;k++)
            pecas.add(new Peca(30.13+k*.08,21.26,30.18+k*.08,21.76,.04,.29,0xA17B4B));
        pecas.add(new Peca(30.07,21.19,30.27,21.71,.05,.20,0xB9AF96));
        if(!mapa.superior){

            pecas.add(new Peca(19.4,24.27,32.51,24.32,1.33,1.38,0x9E8161));
            pecas.add(new Peca(32.46,24.27,32.51,25.38,1.33,1.38,0x9E8161));
            pecas.add(new Peca(31.53,25.35,32.02,25.43,.8,1.06,0x333C3B));
            for(int k=0;k<3;k++){
                double u=31.58+.14*k;
                pecas.add(new Peca(u,25.32,u+.095,25.35,.90,1.0,
                        partida!=null && partida.geradores()>k?0xB3FA8D:0x863D30));
            }
        }

        for (int lado=0;lado<4;lado++) for(int trecho:new int[]{4,8,17,21,29,35}) {
            if(!mapa.superior && lado==2 && trecho==4)continue;
            boolean vert=lado<2;
            double eixo=lado%2==0?1.025:38.975,dir=lado%2==0?1:-1;
            Mobiliario.Caixa janela=(a,b,c,d,z,t,cor)->{
                double l=eixo+dir*b,r=eixo+dir*d,lo=Math.min(l,r),hi=Math.max(l,r);
                pecas.add(vert?new Peca(lo,trecho+a,hi,trecho+c,z,t,cor)
                              :new Peca(trecho+a,lo,trecho+c,hi,z,t,cor));
            };
            janela.por(-.72,0,.72,.024,.38,1.31,0x33261F);
            for(int i=0;i<4;i++)for(int j=0;j<3;j++){
                double x=-.66+i*.335,z=.43+j*.276;
                janela.por(x,.025,x+.304,.04,z,z+.252,0x7096A0+j*0x0A0907);
            }
            janela.por(-.79,0,.79,.17,.34,.4,0x81563D);
            for(double l:new double[]{-.94,.62}) for(int k=0;k<4;k++)
                janela.por(l+k*.08,.04,l+k*.08+.08,.105+.03*(k%2),.11,1.38,k%2==0?0x632E2A:0x401F21);
        }
        for(int[] p:new int[][]{{3,5},{10,4},{18,7},{30,5},{7,19},{20,19},{33,19},{6,29},{20,32},{32,32}}){
            double x=p[0]+.5,y=p[1]+.5;
            pecas.add(new Peca(x-.01,y-.01,x+.01,y+.01,1.20,1.48,0x312725));
            pecas.add(new Peca(x-.19,y-.19,x+.19,y+.19,1.14,1.21,0x614632));
            pecas.add(new Peca(x-.064,y-.064,x+.064,y+.064,1.075,1.14,0xF4C57A));
        }
    }

    private void retrato(List<Peca> pecas,double x,double y,int sinal){
        Mobiliario.Caixa quadro=(a,b,c,d,z,t,cor)->{
            double ini=y+sinal*b,fim=y+sinal*d;
            pecas.add(new Peca(x+a,Math.min(ini,fim),x+c,Math.max(ini,fim),z,t,cor));
        };
        quadro.por(-.35,0,.35,.029,.47,1.31,0x41261C);
        quadro.por(-.334,.029,.334,.034,.486,1.294,0xC69756);
        quadro.por(-.321,.034,.321,.036,.499,1.281,0x593628);
        quadro.por(-.28,.036,.28,.04,.54,1.24,0x3C3835);
        quadro.por(-.23,.04,.23,.042,.54,.75,0x18181B);
        quadro.por(-.155,.042,.155,.044,.74,.81,0x201D1D);
        quadro.por(-.07,.044,.07,.046,.76,.87,0x91715A);
        quadro.por(-.129,.046,.129,.048,.87,1.1,0x241C19);
        quadro.por(-.089,.048,.089,.050,.84,1.043,0xAF8A6A);
        quadro.por(-.056,.05,.056,.052,.82,.88,0x9B7657);
        quadro.por(-.09,.05,.09,.054,.952,.987,0x261C18);
        for(double olho:new double[]{-.053,.043})
            quadro.por(olho,.054,olho+.012,.057,.961,.975,0xF6DFB7);
        quadro.por(-.037,.052,.037,.054,.872,.883,0x492921);
    }

    private void construirArmario(List<Peca> pecas, ObjetoMapa o,
            double w, double d, double h, double borda) {
        double frente = d / 2;

        adicionarPeca(pecas, o, -w / 2, -d / 2, -w / 2 + borda, d / 2,
                0, h, MADEIRA);
        adicionarPeca(pecas, o, w / 2 - borda, -d / 2, w / 2, d / 2,
                0, h, MADEIRA);
        adicionarPeca(pecas, o, -w / 2, -d / 2, w / 2, -d / 2 + borda,
                0, h, MADEIRA_INTERIOR);
        adicionarPeca(pecas, o, -w / 2, -d / 2, w / 2, d / 2,
                0, borda, MADEIRA_ESCURO);
        adicionarPeca(pecas, o, -w / 2, -d / 2, w / 2, d / 2,
                h - borda, h, MADEIRA_ESCURO);

        if (o.isOcupado()) {

            double fresta = 0.075;
            adicionarPeca(pecas, o, -w / 2, frente - borda / 3,
                    -fresta / 2, frente + borda / 3,
                    0, h - borda / 2, MADEIRA_CLARA);
            adicionarPeca(pecas, o, fresta / 2, frente - borda / 3,
                    w / 2, frente + borda / 3,
                    0, h - borda / 2, MADEIRA_CLARA);
        } else if (o.isAberto()) {

            adicionarPeca(pecas, o, -w / 2, frente - borda / 2,
                    -w / 2 + borda / 2, frente + w * 0.48,
                    0, h - borda / 2, MADEIRA_CLARA);
            adicionarPeca(pecas, o, w / 2 - borda / 2, frente - borda / 2,
                    w / 2, frente + w * 0.48,
                    0, h - borda / 2, MADEIRA_CLARA);
        } else {
            adicionarPeca(pecas, o, -w / 2, frente - borda / 3,
                    -0.005, frente + borda / 3,
                    0, h - borda / 2, MADEIRA_CLARA);
            adicionarPeca(pecas, o, 0.005, frente - borda / 3,
                    w / 2, frente + borda / 3,
                    0, h - borda / 2, MADEIRA_CLARA);
        }
    }

    private void adicionarPeca(List<Peca> pecas, ObjetoMapa obj,
            double x0, double y0, double x1, double y1,
            double z0, double z1, int cor) {
        int rot = obj.getRotacao() / 90;
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        for (double x : new double[]{x0, x1}) {
            for (double y : new double[]{y0, y1}) {
                double xx;
                double yy;
                switch (rot) {
                    case 1: xx = -y; yy = x; break;
                    case 2: xx = -x; yy = -y; break;
                    case 3: xx = y; yy = -x; break;
                    default: xx = x; yy = y; break;
                }
                xx += obj.getCentroX();
                yy += obj.getCentroY();
                minX = Math.min(minX, xx);
                minY = Math.min(minY, yy);
                maxX = Math.max(maxX, xx);
                maxY = Math.max(maxY, yy);
            }
        }
        pecas.add(new Peca(minX, minY, maxX, maxY, z0, z1, cor));
    }

    private void atualizarHud(Jogador j,MapaJogo mapa,ObjetoMapa alvo,String aviso,boolean perseguindo){
        var porta=mapa.portaNaMira(j);
        boolean detalhado=plantaVisivel || partida!=null && (partida.painel()!=null || partida.reparando());
        if(detalhado)ultimoHud=null;
        else{
            var estado=new EstadoHud(partida,mapa.nomeLocal(j.getX(),j.getY())+mapa.andar(),
                    partida==null?"":partida.objetivo(),aviso,partida==null?0:(int)Math.ceil(partida.restante()),
                    partida==null?100:(int)Math.ceil(partida.folego()*100),partida==null?0:partida.fusiveis(),
                    partida==null?0:partida.geradores(),partida!=null && partida.inimigoPresente(),perseguindo,
                    j.isEscondido(),j.sobCama(),alvo,alvo!=null && alvo.utilizado(),alvo!=null && alvo.isAberto(),
                    porta,porta!=null && porta.aberta(),larguraRender,mostrarFps?(int)Math.round(fpsAtual):-1,automatico);
            if(estado.equals(ultimoHud))return;
            ultimoHud=estado;
        }
        gc.clearRect(0,0,960,640);
        if(!plantaVisivel)desenharHud(j,alvo,aviso,porta);
        if(partida!=null)hud.desenhar(gc,partida,plantaVisivel);
    }

    private void desenharHud(Jogador jogador, ObjetoMapa alvo, String mensagem,MapaJogo.Portal porta) {
        if(porta!=null && (partida==null || !partida.reparando() && partida.painel()==null)){
            textoCentral(porta.aberta()?"E fechar porta":"E abrir porta",ALTURA_TELA-78);
        } else if (jogador.isEscondido()) {
            textoCentral((jogador.sobCama() ? "SOB A CAMA" : "DENTRO DO ARMÁRIO") + "   /   E para sair", ALTURA_TELA - 38);
        } else if (alvo != null && (partida == null || (!partida.reparando() && partida.painel()==null))) {
            String instrucao;
            switch (alvo.getTipo()) {
                case ARMARIO:
                    instrucao = alvo.isAberto()
                            ? "E entrar no armário    F fechar" : "E abrir armário";
                    break;
                case ESTANTE:
                    instrucao = "E examinar estante";
                    break;
                case CAMA:
                    instrucao = "E esconder-se sob a cama";
                    break;
                case ESCADA:
                    instrucao = partida != null && partida.mapa.superior ? "E descer ao térreo" : "E subir ao andar superior";
                    break;
                case ANOTACAO:
                    instrucao="E ler a ordem dos circuitos";
                    break;
                case COFRE:
                    instrucao = alvo.utilizado() ? "Cofre vazio" : "E examinar cofre";
                    break;
                case PORTA_PRINCIPAL:
                    instrucao="E examinar a fechadura";
                    break;
                case CAIXOTE:
                    instrucao = "Caixote";
                    break;
                case GERADOR:
                    instrucao = alvo.utilizado() ? "Gerador ligado" : "E reparar gerador";
                    break;
                case SAIDA:
                    instrucao = "E acessar o painel de saída";
                    break;
                default:
                    if (alvo.getTipo()!=TipoObjeto.MESA) { instrucao = ""; break; }
                    instrucao = alvo.utilizado() ? "Mesa vazia" : "E ler diário";
                    break;
            }
            if (!instrucao.isEmpty()) textoCentral(instrucao, ALTURA_TELA - 78);
        }

        if (mensagem != null && !mensagem.isEmpty() && !jogador.isEscondido()) {
            textoCentral(mensagem, ALTURA_TELA - 37);
        }
        if(mostrarFps){
            gc.setFill(Color.LIGHTGRAY);
            gc.setFont(hud.fonte());
            gc.fillText((automatico ? "AUTO " : "F3 ") + larguraRender + "×" + alturaRender
                + "   FPS: " + (int) Math.round(fpsAtual),
                LARGURA_TELA - 195, 118);
        }
        gc.setFill(Color.rgb(16,20,23,.85));
        gc.fillOval(LARGURA_TELA/2.-3,ALTURA_TELA/2.-3,6,6);
        gc.setFill(Color.rgb(240, 239, 228));
        gc.fillOval(LARGURA_TELA / 2.0 - 2, ALTURA_TELA / 2.0 - 2, 4, 4);
    }

    private static final Color FUNDO_TECLA=Color.web("#F0D6A6"), TINTA_TECLA=Color.web("#171A1A");
    private void textoCentral(String texto, double y) {
        gc.setFont(hud.fonte());
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setFill(Color.rgb(11, 13, 16, 0.84));
        double w=Math.min(908,32+texto.length()*hud.fonte().getSize()*.64);
        gc.fillRoundRect(480-w/2, y - 23, w, 33, 4, 4);
        gc.setFill(Color.rgb(245, 232, 198));
        if(texto.startsWith("E ")){
            double esquerda=480-w/2+7;
            gc.setFill(FUNDO_TECLA);gc.fillRoundRect(esquerda,y-19,23,26,5,5);
            gc.setFill(TINTA_TECLA);gc.fillText("E",esquerda+11.5,y);
            gc.setFill(Color.WHITE);gc.setTextAlign(TextAlignment.LEFT);
            gc.fillText(texto.substring(2),esquerda+30,y,w-44);
        }else gc.fillText(texto, LARGURA_TELA / 2.0, y, w-18);
        gc.setTextAlign(TextAlignment.LEFT);
    }

    private static final class Peca {
        final double minX, minY, maxX, maxY, zMin, zMax;
        final int cor;

        Peca(double minX, double minY, double maxX, double maxY,
                double zMin, double zMax, int cor) {
            this.minX = minX;
            this.minY = minY;
            this.maxX = maxX;
            this.maxY = maxY;
            this.zMin = zMin;
            this.zMax = zMax;
            this.cor = cor;
        }
    }

}
