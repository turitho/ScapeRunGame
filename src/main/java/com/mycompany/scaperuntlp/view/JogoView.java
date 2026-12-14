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
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;
import com.mycompany.scaperuntlp.model.GameState;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.Stop;



/**
 * View em primeira pessoa com projeção 3D e teste de profundidade.
 * Paredes e móveis são compostos por quadriláteros; os triângulos próximos
 * à câmera são recortados no plano de visão antes da projeção.
 * Isso evita faces gigantes/triângulos esticados ao olhar para baixo perto
 * de um móvel, sem remover o movimento vertical da câmera.
 */
public class JogoView extends StackPane {    
    private static final int LARGURA_TELA = 960;
    private static final int ALTURA_TELA = 640;
    private static final double FOV = Math.toRadians(65);
    private static final double TAN_MEIO_FOV = Math.tan(FOV / 2.0);

    // F3 alterna entre 960x640 (alta), 768x512 (media) e 576x384 (rapida).
    // O HUD e a janela permanecem sempre em 960x640.
    private static final int[] QUALIDADES = {768, 960, 576};
    private static final String[] NOMES_QUALIDADE = {"MEDIA", "ALTA", "RAPIDA"};
    private int indiceQualidade;
    private int larguraRender;
    private int alturaRender;
    private double focal;
    private static final double OLHOS_Z = 0.44;
    private static final double DISTANCIA_MAXIMA = 40.0;
    // Faces atrás deste plano não são projetadas: evita divisão por zero
    // e polígonos que se prolongam até o infinito perto do observador.
    private static final double PLANO_PROXIMO = 0.12;

    // Cores dos móveis em RGB, sem transparência.
    private static final int MADEIRA = 0x765037;
    private static final int MADEIRA_CLARA = 0xA4764F;
    private static final int MADEIRA_ESCURO = 0x4D3325;
    private static final int MADEIRA_INTERIOR = 0x3C302B;
    private static final int VERDE = 0x566B53;
    private static final int COLCHAO = 0x96B5C7;
    private static final int COBERTOR = 0x577D9C;
    private static final int TRAVESSEIRO = 0xD9D6C9;

    private final Canvas canvas = new Canvas(LARGURA_TELA, ALTURA_TELA);
    private final GraphicsContext gc = canvas.getGraphicsContext2D();
    private WritableImage quadro;
    private PixelWriter pixelWriter;
    private int[] pixels;
    private float[] profundidades;
    private double fpsAtual;
    // Controle da lanterna
    private boolean lanternaLigada = true;
    private final RaycastRenderer raios = new RaycastRenderer();
    private final HUDView hud = new HUDView();
    private boolean garagemCache;
    private GameState partida;

    public void desenhar(GameState estado, ObjetoMapa alvo, boolean planta) {
        partida = estado;
        desenhar(estado.jogador, estado.mapa, alvo, estado.aviso(), estado.inimigoPresente() ? estado.inimigo : null);
        hud.desenhar(gc, estado, planta);
    }

    // Objetos imutaveis entre alteracoes do mapa: evitamos recriar suas caixas.
    private MapaJogo mapaCacheObjetos;
    private long versaoCacheObjetos = Long.MIN_VALUE;
    private List<Peca> pecasCache;

    // As faces da parede sao estaticas e so precisam ser montadas uma vez.
    private MapaJogo mapaCacheParedes;
    private List<FaceParede> facesParedesCache;

    // Um unico conjunto de buffers para recorte, reusado em cada triangulo.
    private final Vertice[] entradaRecorte = new Vertice[3];
    private final Vertice[] saidaRecorte = new Vertice[4];

    public JogoView() {
        getChildren().add(canvas);
        setStyle("-fx-background-color: black;");
        ajustarQualidade(0);
    }

    /** Alterna a resolucao interna sem alterar a resolucao da janela. */
    public void alternarQualidade() {
        ajustarQualidade((indiceQualidade + 1) % QUALIDADES.length);
    }
    
    private boolean mostrarFps;
    public String qualidade(){ return "Qualidade "+NOMES_QUALIDADE[indiceQualidade]+"  •  "+larguraRender+" × "+alturaRender; }
    public void diagnostico(){ mostrarFps=!mostrarFps; }
    public boolean iluminado(){ return lanternaLigada; }

    public void captura(double restante){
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
    }

    private void ajustarQualidade(int indice) {
        indiceQualidade = indice;
        larguraRender = QUALIDADES[indice];
        alturaRender = larguraRender * ALTURA_TELA / LARGURA_TELA;
        focal = (larguraRender / 2.0) / TAN_MEIO_FOV;
        quadro = new WritableImage(larguraRender, alturaRender);
        pixelWriter = quadro.getPixelWriter();
        pixels = new int[larguraRender * alturaRender];
        profundidades = new float[larguraRender * alturaRender];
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
        // Uma transformação 3D única é usada por paredes, móveis, chão
        // e movimento vertical do mouse: sem deslocamento artificial do horizonte.
        Camera camera = new Camera(jogador);
        prepararLuz(mapa);
        preencherFundo(camera,mapa);
        renderizarParedes(mapa, camera);
        for (Peca peca : obterPecas(mapa)) {
            renderizarCaixa(peca, camera);
        }
        if (inimigo != null && raios.alcanca(inimigo.getX()-.4,inimigo.getY()-.4,
                inimigo.getX()+.4,inimigo.getY()+.4)) vulto(camera,inimigo);

        pixelWriter.setPixels(0, 0, larguraRender, alturaRender,
        PixelFormat.getIntArgbPreInstance(), pixels, 0, larguraRender);

        gc.drawImage(quadro, 0, 0, LARGURA_TELA, ALTURA_TELA);

        gc.setFill(lanternaLigada ? LUZ : ESCURO);
        gc.fillRect(0, 0, LARGURA_TELA, ALTURA_TELA);
        atmosfera(camera,inimigo);
        if(inimigo!=null && inimigo.getEstado()==Inimigo.Estado.PERSEGUINDO) {
            gc.setGlobalAlpha(.56+.32*Math.sin(System.nanoTime()*1.1e-8));
            gc.setFill(PERIGO);gc.fillRect(0,0,960,640);gc.setGlobalAlpha(1);
        }
        desenharHud(jogador, alvo, mensagem);
    }

    // Cada par de anéis forma uma seção da silhueta no referencial do perseguidor.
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
        // Capuz, máscara de porcelana e cavidades profundas.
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
    private void prepararLuz(MapaJogo mapa) {
        if(mapa==mapaLuz)return;
        mapaLuz=mapa;
        pontos.clear();
        Arrays.fill(sombra,255);
        for(ObjetoMapa o:mapa.getObjetos()){
            double x=o.getCentroX(),y=o.getCentroY();
            if(o.getTipo()==TipoObjeto.ABAJUR) pontos.add(new Luz(x,y,.79,.98,false));
            if(o.getTipo()==TipoObjeto.MESA) pontos.add(new Luz(x+.23,y-.19,.55,.41,false));
            double w=o.getLarguraNoMundo()*.55, d=o.getProfundidadeNoMundo()*.55;
            for(int v=Math.max(0,(int)((y-d-.55)*16));v<Math.min(640,(y+d+.55)*16);v++)
                for(int u=Math.max(0,(int)((x-w-.55)*16));u<Math.min(640,(x+w+.55)*16);u++){
                    double dist=Math.hypot(Math.max(0,Math.abs(u/16.-x)-w), Math.max(0,Math.abs(v/16.-y)-d));
                    sombra[v*640+u]=Math.min(sombra[v*640+u],(int)(108+dist*290));
                }
        }
        for(int p:new int[]{4,8,17,21,29,35}){
            pontos.add(new Luz(1.18,p,.85,1.48,true));
            pontos.add(new Luz(38.82,p,.85,1.48,true));
            pontos.add(new Luz(p,1.18,.85,1.48,true));
            pontos.add(new Luz(p,38.82,.85,1.48,true));
        }
    }

    // O teste de profundidade evita que o brilho atravesse uma parede.
    private void atmosfera(Camera cam,Inimigo inimigo) {
        double tempo=System.nanoTime()*1e-9;
        gc.save();
        gc.setGlobalBlendMode(javafx.scene.effect.BlendMode.ADD);
        for(Luz l:pontos) {
            Vertice v=cam.transformar(l.x,l.y,l.z);
            if(v.z<.22 || v.z>11)continue;
            int x=(int)(larguraRender*.5+focal*v.x/v.z), y=(int)(alturaRender*.5-focal*v.y/v.z);
            if(x<0||x>=larguraRender||y<0||y>=alturaRender) continue;
            if(profundidades[y*larguraRender+x]>1/Math.max(.1,v.z-.27))continue;
            double cx=x*960./larguraRender,cy=y*640./alturaRender;
            double raio=Math.min(290,755*l.raio/v.z);
            double forca=(l.fria?.16:.54+.04*Math.sin(tempo*7+l.y))/(1+.085*v.z);
            Color cor=l.fria?Color.rgb(91,133,164,forca):Color.rgb(255,158,61,forca);
            gc.setFill(new RadialGradient(0,0,cx,cy,raio,false,CycleMethod.NO_CYCLE,
                    new Stop(0,cor),new Stop(.24,cor.deriveColor(0,1,1,.49)),new Stop(1,Color.TRANSPARENT)));
            gc.fillOval(cx-raio,cy-raio,raio*2,raio*2);
        }
        if(lanternaLigada){
            for(int k=1;k<=44;k++){
                double x=480+219*Math.sin(k*37.8+tempo*.08+cam.cosYaw*.6);
                double y=320+196*Math.cos(k*11.6+tempo*.12+cam.senPitch);
                double alfa=Math.max(0,1-Math.hypot(x-480,y-320)/217);
                if(alfa>0){
                    gc.setFill(Color.rgb(238,213,169,.24*alfa));
                    gc.fillOval(x,y,1.8,1.8);
                }
            }
        }
        gc.restore();
    }
    private static final Color ESCURO=Color.rgb(2,5,10,.89);
    private static final RadialGradient LUZ=new RadialGradient(0,0,480,320,395,false,CycleMethod.NO_CYCLE,
            new Stop(0,Color.rgb(255,222,158,.08)), new Stop(.29,Color.rgb(18,10,8,.12)),
            new Stop(.52,Color.rgb(6,8,12,.43)), new Stop(.68,Color.rgb(2,6,10,.79)),
            new Stop(1,Color.rgb(1,3,7,.967)));
    private static final RadialGradient PERIGO=new RadialGradient(0,0,480,320,530,false,CycleMethod.NO_CYCLE,
            new Stop(.34,Color.TRANSPARENT), new Stop(1,Color.rgb(137,16,8,.52)));

    /** Interseção dos raios de visão com o piso e o teto, no mesmo espaço dos móveis. */
    private void preencherFundo(Camera camera, MapaJogo mapa) {
        Arrays.fill(profundidades, 0);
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
                Arrays.fill(pixels, inicioLinha, inicioLinha + larguraRender,
                        rgb(23 + variacao, 28 + variacao, 39 + variacao));
                continue;
            }

            // A projecao do chao varia linearmente por coluna. Em vez de
            // repetir trigonometria e sombreamento para cada pixel,
            // calculamos o incremento e as cores uma vez por linha.
            double mundoX = camera.x + distanciaPlano
                    * (frente * camera.cosYaw - uInicial * camera.senYaw);
            double mundoY = camera.y + distanciaPlano
                    * (frente * camera.senYaw + uInicial * camera.cosYaw);
            double passoX = -passoU * distanciaPlano * camera.senYaw;
            double passoY = passoU * distanciaPlano * camera.cosYaw;
            float profundidadeChao = (float)(1.0/distanciaPlano);
            int luz = Math.max(38,(int)(250/(1+.12*distanciaPlano)));
            for(int coluna=0;coluna<larguraRender;coluna++) {
                int indice=inicioLinha+coluna;
                int pos=(((int)(mundoX*128))&511)+((((int)(mundoY*128))&511)<<9);
                int material=Acabamento.TETO[pos];
                if(olhaParaChao){
                    boolean frio=mapa.superior ? mundoX<12 && mundoY>25 : mundoX>24 && mundoY<12 || mundoY>25 && mundoX>11;
                    material=frio?Acabamento.LADRILHO[pos]:Acabamento.MADEIRA[pos];
                    if(mundoX>2.45 && mundoX<4.55 && mundoY>3 && mundoY<7.8)
                        material=Acabamento.TAPETE[(int)((mundoX-2.45)*121)+((int)((mundoY-3)*53)<<8)];
                    if(mundoX>17.8&&mundoX<22.2&&mundoY>17.2&&mundoY<21.6)
                        material=Acabamento.TAPETE[(int)((mundoX-17.8)*58)+((int)((mundoY-17.2)*58)<<8)];
                }
                int intensidade=luz;
                if(olhaParaChao && mundoX>=0 && mundoX<40 && mundoY>=0 && mundoY<40)
                    intensidade=luz*sombra[(int)(mundoY*16)*640+(int)(mundoX*16)]>>8;
                pixels[indice]=0xff000000 | ((((material&0xff00ff)*intensidade)>>>8)&0xff00ff)
                        | ((((material&0xff00)*intensidade)>>>8)&0xff00);
                profundidades[indice] = profundidadeChao;
                mundoX += passoX;
                mundoY += passoY;
            }
        }
    }

    private static int rgb(int r, int g, int b) {
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    /** Desenha apenas as faces externas das paredes, armazenadas em cache. */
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
        for (FaceParede p : facesParedesCache) {
            if (!raios.visivel(p.x, p.y)) continue;
            double dx = p.centroX - camera.x;
            double dy = p.centroY - camera.y;
            if (dx * dx + dy * dy > distanciaMaximaQuadrada) continue;

            // Visao para o lado oposto da face: ela nao pode ser vista.
            if (p.lado == 0 && camera.x > p.x) continue;
            if (p.lado == 1 && camera.x < p.x + 1) continue;
            if (p.lado == 2 && camera.y > p.y) continue;
            if (p.lado == 3 && camera.y < p.y + 1) continue;

            // Descarte de faces muito fora do campo de visao horizontal.
            // A margem preserva corretamente paredes proxima da camera.
            double frente = dx * camera.cosYaw + dy * camera.senYaw;
            double lateral = -dx * camera.senYaw + dy * camera.cosYaw;
            if (frente < -1.5 || Math.abs(lateral) > Math.max(0, frente)
                    * abertura + 2.0) continue;

            int x = p.x;
            int y = p.y;
            int tinta = mapa.portao(x, y) ? 0xAB503B : mapa.superior ? (x%3==0 ? 0x586778 : 0x65758B) : switch (mapa.sala(x, y)) {
                case 0, 5, 7 -> 0x85837C;
                case 2, 3, 8 -> 0x687B79;
                default -> 0x806E71;
            };
            double x0 = p.lado == 1 ? x+1 : x, x1 = p.lado < 2 ? x0 : x+1;
            double y0 = p.lado == 3 ? y+1 : y, y1 = p.lado < 2 ? y+1 : y0;
            double luz = p.lado < 2 ? .92 : .80;
            faixaParede(camera,x0,y0,x1,y1,0,.055,0x312727,luz);
            faixaParede(camera,x0,y0,x1,y1,.055,.36,tinta,luz*.63);
            faixaParede(camera,x0,y0,x1,y1,.36,.39,0x48352D,luz);
            faixaParede(camera,x0,y0,x1,y1,.39,1.41,tinta,luz);
            faixaParede(camera,x0,y0,x1,y1,1.41,1.48,0x413334,luz);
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
                if (!mapa.celulaParede(x - 1, y)) faces.add(new FaceParede(x, y, 0));
                if (!mapa.celulaParede(x + 1, y)) faces.add(new FaceParede(x, y, 1));
                if (!mapa.celulaParede(x, y - 1)) faces.add(new FaceParede(x, y, 2));
                if (!mapa.celulaParede(x, y + 1)) faces.add(new FaceParede(x, y, 3));
            }
        }
        return faces;
    }

    private static final class FaceParede {
        final int x, y, lado;
        final double centroX, centroY;

        FaceParede(int x, int y, int lado) {
            this.x = x;
            this.y = y;
            this.lado = lado;
            centroX = x + 0.5;
            centroY = y + 0.5;
        }
    }

    /** Renderiza as seis faces de cada caixa com seu volume real. */
    private void renderizarCaixa(Peca p, Camera camera) {
        double x0 = p.minX, x1 = p.maxX;
        double y0 = p.minY, y1 = p.maxY;
        if (!raios.alcanca(x0,y0,x1,y1)) return;
        double z0 = p.zMin, z1 = p.zMax;
        double centroX = (x0 + x1) * 0.5 - camera.x;
        double centroY = (y0 + y1) * 0.5 - camera.y;
        if (centroX * centroX + centroY * centroY >
                (DISTANCIA_MAXIMA + 2) * (DISTANCIA_MAXIMA + 2)) return;

        // Rejeita caixas completamente atrás da câmera e faces voltadas para o lado oposto.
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
        // Uma face deve manter a mesma iluminação em seus dois triângulos;
        // calcular o brilho por triângulo criaria uma diagonal artificial.
        double mediaZ = Math.max(PLANO_PROXIMO,
                (a.z + b.z + c.z + d.z) / 4.0);
        int corSombreada = sombrear(cor, orientacao * brilho(mediaZ));
        desenharTrianguloRecortado(a, b, c, corSombreada);
        desenharTrianguloRecortado(a, c, d, corSombreada);
    }

    /**
     * Recorta o triângulo no plano próximo antes de projetar os vértices.
     * Sem esse recorte, um vértice atrás da câmera pode produzir um triângulo
     * gigante quando olhamos para baixo perto de um objeto.
     */
    private void desenharTrianguloRecortado(Vertice a, Vertice b,
            Vertice c, int cor) {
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

    /** Usa 1/z interpolado para o teste de profundidade por pixel. */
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

        // Os pesos baricentricos sao funcoes lineares: em vez de dividir e
        // multiplicar varias vezes por pixel, incrementamos os pesos em X/Y.
        for (int y = topo; y <= base; y++) {
            int linha = y * larguraRender;
            double wA = pesoARow;
            double wB = pesoBRow;
            for (int x = esquerda; x <= direita; x++) {
                double wC = 1.0 - wA - wB;
                if (wA >= -1e-9 && wB >= -1e-9 && wC >= -1e-9) {
                    float profundidade = (float) (wA * invA + wB * invB + wC * invC);
                    int indice = linha + x;
                    if (profundidade > profundidades[indice] + 1e-6f) {
                        profundidades[indice] = profundidade;
                        if(cameraParede==null) pixels[indice]=cor;
                        else {
                            Camera cam=cameraParede;
                            double v=(alturaRender*.5-y-.5)/focal, u=(x+.5-larguraRender*.5)/focal;
                            double frente=cam.cosPitch-v*cam.senPitch;
                            double lado=paredeX?cam.y+(frente*cam.senYaw+u*cam.cosYaw)/profundidade:
                                    cam.x+(frente*cam.cosYaw-u*cam.senYaw)/profundidade;
                            double alt=cam.olhos+(cam.senPitch+v*cam.cosPitch)/profundidade;
                            int tx=(int)(lado*192)&255, ty=(int)(alt*192)&255;
                            int tom=Acabamento.PAPEL[ty*256+tx];
                            if(baseParede<.39) tom=tx%32<3?-24:tom/2;
                            pixels[indice]=Acabamento.cor(cor,tom);
                        }
                    }
                }
                wA += passoAX;
                wB += passoBX;
            }
            pesoARow += passoAY;
            pesoBRow += passoBY;
        }
    }

    private static final class Camera {
        final double x, y, olhos, cosYaw, senYaw, cosPitch, senPitch;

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

    /** Recalcula a geometria apenas quando um objeto ou seu estado muda. */
    private List<Peca> obterPecas(MapaJogo mapa) {
        long versao = 1469598103934665603L;
        for (ObjetoMapa objeto : mapa.getObjetos()) {
            versao = 31 * versao + (objeto.utilizado() ? 1 : 0);
            versao = 31 * versao + objeto.getTipo().ordinal();
            versao = 31 * versao + objeto.getX();
            versao = 31 * versao + objeto.getY();
            versao = 31 * versao + objeto.getRotacao();
            versao = 31 * versao + Double.doubleToLongBits(objeto.getLargura());
            versao = 31 * versao + Double.doubleToLongBits(objeto.getProfundidade());
            versao = 31 * versao + Double.doubleToLongBits(objeto.getAlturaRelativa());
            versao = 31 * versao + (objeto.isAberto() ? 1 : 0);
            versao = 31 * versao + (objeto.isOcupado() ? 1 : 0);
        }
        if (pecasCache == null || mapaCacheObjetos != mapa || versaoCacheObjetos != versao) {
            pecasCache = construirPecas(mapa);
            mapaCacheObjetos = mapa;
            versaoCacheObjetos = versao;
        }
        return pecasCache;
    }

    /** Constrói caixas sólidas fechadas: topo, base e laterais são visíveis. */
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
                case MESA:
                    if (!o.utilizado()) {
                        adicionarPeca(pecas,o,-.23,-.10,.13,.18,h,h+.045,0xA03F30);
                        adicionarPeca(pecas,o,-.22,-.09,.12,.17,h+.045,h+.055,0xFFE199);
                        adicionarPeca(pecas,o,-.06,-.10,-.04,.18,h+.055,h+.06,0x9F7957);
                        adicionarPeca(pecas,o,.20,-.22,.27,-.15,h,h+.19,0xF5DCA3);
                        adicionarPeca(pecas,o,.22,-.20,.25,-.17,h+.19,h+.25,0xFF9B39);
                    }
                    // Tampo fechado e quatro pés sólidos. O vão abaixo é real.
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
                    // Estrado e colchão com superfície superior fechada.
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

    private void decorar(List<Peca> pecas,MapaJogo mapa) {
        for (var porta:mapa.portais()) {
            double x=porta.x(),y=porta.y();
            boolean horizontal=porta.horizontal();
            for(double lado:new double[]{-.045,.94}) {
                double a=horizontal?x+lado:x-.035, b=horizontal?y-.035:y+lado;
                pecas.add(new Peca(a,b,a+(horizontal?.105:1.07),b+(horizontal?1.07:.105),0,1.16,0x593A2B));
            }
            pecas.add(new Peca(x-.045,y-.045,x+1.045,y+1.045,1.09,1.17,0x684633));
            pecas.add(new Peca(x,y,x+1,y+1,1.17,1.48,0x665D50));
            pecas.add(new Peca(x,y,x+1,y+1,0,.018,0x6B4732));
        }
        // Vitrais estreitos e cortinas nas fachadas.
        for (int lado=0;lado<4;lado++) for(int trecho:new int[]{4,8,17,21,29,35}) {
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

    private void construirArmario(List<Peca> pecas, ObjetoMapa o,
            double w, double d, double h, double borda) {
        double frente = d / 2;
        // Piso, teto e paredes laterais de verdade; vistos também de dentro.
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
            // Portas quase fechadas: o personagem está realmente no centro
            // do armário e observa o cenário pela abertura central.
            double fresta = 0.075;
            adicionarPeca(pecas, o, -w / 2, frente - borda / 3,
                    -fresta / 2, frente + borda / 3,
                    0, h - borda / 2, MADEIRA_CLARA);
            adicionarPeca(pecas, o, fresta / 2, frente - borda / 3,
                    w / 2, frente + borda / 3,
                    0, h - borda / 2, MADEIRA_CLARA);
        } else if (o.isAberto()) {
            // A porta gira para fora, ao lado do vão livre.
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

    /** Transformação local para o mapa; conserva rotações de 0,90,180,270. */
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

    private void desenharHud(Jogador jogador, ObjetoMapa alvo, String mensagem) {
        if (jogador.isEscondido()) {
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
                case COFRE:
                    instrucao = alvo.utilizado() ? "Cofre vazio" : "E examinar cofre";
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
        gc.setFill(Color.rgb(230, 233, 238, 0.8));
        gc.setFont(Font.font("Arial", 13));
        if(mostrarFps) gc.fillText("F3: qualidade " + NOMES_QUALIDADE[indiceQualidade]
                + "   FPS: " + (int) Math.round(fpsAtual),
                LARGURA_TELA - 195, 86);
        gc.setFill(Color.rgb(240, 239, 228));
        gc.fillOval(LARGURA_TELA / 2.0 - 2, ALTURA_TELA / 2.0 - 2, 4, 4);
    }

    private void textoCentral(String texto, double y) {
        gc.setFont(Font.font("Arial", 16));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setFill(Color.rgb(11, 13, 16, 0.84));
        double w=Math.min(740,32+texto.length()*9);
        gc.fillRoundRect(480-w/2, y - 23, w, 33, 4, 4);
        gc.setFill(Color.rgb(245, 232, 198));
        gc.fillText(texto, LARGURA_TELA / 2.0, y, 710);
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
