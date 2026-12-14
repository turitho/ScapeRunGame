package com.mycompany.scaperuntlp.view;

import com.mycompany.scaperuntlp.model.*;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.*;

final class HUDView {
    private static final Color FUNDO=Color.web("#101719",.96), BORDA=Color.web("#56605c"),
            TEXTO=Color.web("#fff1d8"), SUB=Color.web("#d1c7b4"), OURO=Color.web("#f4c678"),
            PERIGO=Color.web("#ff997d"), VERDE=Color.web("#a4e3be");
    private static final String[] LEGENDA={"Diário", "Gerador", "Esconderijo", "Escada", "Cofre", "Saída", "Nota dos circuitos","Entrada trancada"};
    private static final String[] MARCAS={"D","G","H","↑","C","S","N","×"};
    private static final Color[] TINTAS={OURO,PERIGO,Color.LIGHTBLUE,Color.CYAN,Color.VIOLET,TEXTO,OURO,PERIGO};
    private final Font[][] fontes=new Font[2][];
    private int tamanho, segundoAnterior=-1;
    private String relogio;
    HUDView(){
        for(int i=0;i<2;i++){
            int extra=i*3;
            fontes[i]=new Font[]{Font.font("SansSerif",15+extra),Font.font("SansSerif",FontWeight.BOLD,17+extra),
                    Font.font("Monospaced",FontWeight.BOLD,24+extra),Font.font("Serif",FontWeight.BOLD,24+extra)};
        }
    }
    void ampliar(boolean valor){tamanho=valor?1:0;}
    Font fonte(){return fontes[tamanho][0];}
    private void texto(GraphicsContext g,String s,double x,double y,int tipo,Color cor){
        g.setFont(fontes[tamanho][tipo]);g.setFill(cor);g.fillText(s,x,y);
    }
    private static void painel(GraphicsContext g,double x,double y,double w,double h){
        g.setFill(FUNDO);g.fillRoundRect(x,y,w,h,6,6);
        g.setStroke(BORDA);g.setLineWidth(1);g.strokeRoundRect(x+.5,y+.5,w-1,h-1,6,6);
    }
    private void tecla(GraphicsContext g,String s,int x,int y,int w){
        g.setFill(TEXTO);g.fillRoundRect(x,y,w,27,4,4);
        g.save();g.setTextAlign(TextAlignment.CENTER);
        texto(g,s,x+w/2.,y+20,1,FUNDO);g.restore();
    }
    void desenhar(GraphicsContext g, GameState e, boolean planta){
        g.save();g.setTextAlign(TextAlignment.LEFT);
        boolean tarefa=e.reparando() || e.painel()!=null;
        boolean perseguido=e.inimigoPresente() && e.inimigo.getEstado()==Inimigo.Estado.PERSEGUINDO;
        boolean objetivo=!planta && !tarefa && !perseguido && !e.jogador.isEscondido();
        int t=(int)Math.ceil(e.restante());
        if(t!=segundoAnterior){segundoAnterior=t;relogio=String.format("%02d:%02d",t/60,t%60);}
        painel(g,16,14,objetivo?486:384,objetivo?70:43);
        texto(g,relogio,28,43,2,t<60?PERIGO:TEXTO);
        g.setStroke(BORDA);g.strokeLine(121,24,121,46);
        String local=e.mapa.nomeLocal(e.jogador.getX(),e.jogador.getY());
        texto(g,local+"  ·  "+e.mapa.andar(),133,43,1,TEXTO);
        if(objetivo){
            g.setFill(OURO);g.fillRect(28,56,3,17);
            g.setFill(TEXTO);g.setFont(fonte());
            g.fillText(e.objetivo().replace("  /  ","  ›  "),39,70,380);
            g.setFill(SUB);g.fillText("M  Planta",430,70,63);
        }
        painel(g,655,14,289,43);
        texto(g,e.geradores()+"/3 geradores",667,41,0,TEXTO);
        for(int i=0;i<3;i++){
            g.setFill(i<e.geradores()?VERDE:BORDA);
            g.fillRect(667+33*i,46,29,3);
        }
        g.setStroke(BORDA);g.strokeLine(798,24,798,48);
        texto(g,e.fusiveis()+(e.fusiveis()==1?" fusível":" fusíveis"),812,41,0,OURO);
        if(!planta && (!e.inimigoPresente() || perseguido)){
            painel(g,646,66,298,35);
            g.setFill(PERIGO);g.fillRect(646,70,4,27);
            texto(g,perseguido?"!   Em perseguição":"!   Passos na escada",661,89,1,PERIGO);
        }
        if(e.folego()<.99 && !planta){
            painel(g,16,551,164,70);
            texto(g,"Fôlego  "+(int)Math.ceil(100*e.folego())+"%",26,578,0,TEXTO);
            g.setFill(BORDA);g.fillRect(26,590,144,8);
            g.setFill(e.folego()<.35?PERIGO:VERDE);g.fillRect(26,590,144*e.folego(),8);
        }
        if(planta)desenharPlanta(g,e);
        else if(tarefa)desenharTarefa(g,e);
        g.restore();
    }
    private void desenharTarefa(GraphicsContext g,GameState e){
        painel(g,177,378,606,164);
        if(e.painel()!=null){
            var c=e.painel();
            texto(g,"Cofre  ·  "+c.destino,197,408,1,TEXTO);
            texto(g,"Diário   "+c.pista+"      Entrada   "+c.visor(),197,443,2,OURO);
            texto(g,c.regra,197,477,0,TEXTO);
            texto(g,"1–9  Digitar     E  Sair     Um erro dispara o alarme",197,520,0,SUB);
            return;
        }
        switch(e.tipoReparo()){
            case OFICINA -> {
                texto(g,"Oficina  ·  Ajuste do gerador",197,409,1,TEXTO);
                texto(g,e.acertos()+"/2",711,409,1,OURO);
                tecla(g,"Espaço",197,424,87);
                texto(g,"Acerte dentro dos colchetes",295,445,0,TEXTO);
                double x=204,y=471,w=550;
                g.setFill(BORDA);g.fillRect(x,y,w,15);
                double a=x+w*(e.centro()-e.faixa()/2), b=a+w*e.faixa();
                g.setFill(VERDE);g.fillRect(a,y,b-a,15);
                g.setStroke(TEXTO);g.setLineWidth(2);
                for(double borda:new double[]{a,b}){
                    double direcao=borda==a?6:-6;
                    g.strokeLine(borda,y-4,borda,y+20);
                    g.strokeLine(borda,y-4,borda+direcao,y-4);
                    g.strokeLine(borda,y+20,borda+direcao,y+20);
                }
                double cursor=x+w*e.marcador();
                g.setFill(FUNDO);g.fillRect(cursor-4,y-6,8,28);
                g.setFill(TEXTO);g.fillRect(cursor-1.5,y-6,3,28);
                texto(g,"E  Cancelar",197,522,0,SUB);
            }
            case MOTOR -> {
                texto(g,"Casa de máquinas  ·  Partida do motor",197,409,1,TEXTO);
                texto(g,Math.round(e.rotacao()*100)+"%",692,409,1,OURO);
                tecla(g,"E",197,424,32);texto(g,"Segure para acelerar. Solte para ouvir o corredor.",242,445,0,TEXTO);
                g.setFill(BORDA);g.fillRect(197,469,565,14);
                g.setFill(OURO);g.fillRect(197,469,565*e.rotacao(),14);
                texto(g,"F  Sair",197,522,0,SUB);
            }
            case BIBLIOTECA -> {
                texto(g,"Biblioteca  ·  Quadro de circuitos",197,409,1,TEXTO);
                texto(g,e.acertos()+"/3",711,409,1,OURO);
                String[] simbolos={"Lua","Sol","Olho"};
                for(int i=0;i<3;i++){int x=202+i*177;tecla(g,""+(i+1),x,430,32);texto(g,simbolos[i],x+43,451,1,TEXTO);}
                texto(g,"Siga a ordem da nota na mesa de leitura.",197,489,0,TEXTO);
                texto(g,"I  Consultar inventário     E  Sair",197,522,0,SUB);
            }
        }
    }
    private static int indice(TipoObjeto tipo){
        return switch(tipo){case MESA->0;case GERADOR->1;case CAMA,ARMARIO->2;case ESCADA->3;
            case COFRE->4;case PORTA_PRINCIPAL->7;case SAIDA->5;case ANOTACAO->6;default->-1;};
    }
    private static void marca(GraphicsContext g,int id,double x,double y,boolean ligado){
        g.setFill(ligado?VERDE:TINTAS[id]);g.fillRoundRect(x-8,y-8,16,16,3,3);
        g.setFill(FUNDO);g.setTextAlign(TextAlignment.CENTER);g.fillText(ligado?"✓":MARCAS[id],x,y+5);
    }
    private void desenharPlanta(GraphicsContext g,GameState e){
        painel(g,100,94,760,490);
        texto(g,"Planta  ·  "+e.mapa.andar(),122,130,3,TEXTO);
        texto(g,"M  Fechar",740,129,0,SUB);
        g.save();g.translate(124,151);
        var m=e.mapa;
        for(int y=0;y<40;y++)for(int x=0;x<40;x++)if(m.celulaParede(x,y)){
            g.setFill(m.portao(x,y)?PERIGO:BORDA);
            g.fillRect(10*m.x0(x,y),10*m.y0(x,y),10*(m.x1(x,y)-m.x0(x,y)),10*(m.y1(x,y)-m.y0(x,y)));
        }
        for(var p:m.portais()){
            g.setStroke(p.aberta()?VERDE:PERIGO);g.setLineWidth(2);
            g.strokeLine(10*p.mundoX(.04,0),10*p.mundoY(.04,0),10*p.mundoX(.96,0),10*p.mundoY(.96,0));
        }
        g.setTextAlign(TextAlignment.CENTER);g.setFont(Font.font("SansSerif",13+tamanho));
        g.setFill(TEXTO);
        for(int i=0;i<9;i++)g.fillText(m.nomeSala(i),64+i%3*132,29+i/3*124);
        g.setFont(Font.font("Monospaced",FontWeight.BOLD,13));
        for(var o:m.getObjetos()){
            int id=indice(o.getTipo());if(id<0)continue;
            if((id==0||id==4) && (o.utilizado()||Math.hypot(o.getCentroX()-e.jogador.getX(),o.getCentroY()-e.jogador.getY())>4))continue;
            marca(g,id,10*o.getCentroX(),10*o.getCentroY(),id==1&&o.utilizado());
        }
        g.translate(10*e.jogador.getX(),10*e.jogador.getY());g.rotate(Math.toDegrees(e.jogador.getAngulo()));
        g.setFill(TEXTO);g.fillPolygon(new double[]{10,-7,-4,-7},new double[]{0,-7,0,7},4);g.restore();
        texto(g,"Legenda",552,177,1,TEXTO);
        for(int i=0;i<LEGENDA.length;i++){
            int y=207+i*30;
            g.save();g.setFont(Font.font("Monospaced",FontWeight.BOLD,13));marca(g,i,561,y,false);g.restore();
            texto(g,LEGENDA[i],581,y+6,0,SUB);
        }
        texto(g,"✓  Gerador ligado",552,453,0,VERDE);
        texto(g,"Recursos da partida",552,475,1,TEXTO);
        texto(g,e.moedas()+" moedas   ·   "+e.placar()+" pts",552,503,0,OURO);
        g.setFill(TEXTO);g.setFont(fonte());
        g.fillText(e.objetivo().replace("  /  ","  ›  "),552,533,284);
        texto(g,"O tempo continua correndo.",552,563,0,SUB);
    }
}
