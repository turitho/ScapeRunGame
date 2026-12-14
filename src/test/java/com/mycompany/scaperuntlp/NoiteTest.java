package com.mycompany.scaperuntlp;

import com.mycompany.scaperuntlp.model.*;
import com.mycompany.scaperuntlp.controller.InimigoController;
import com.mycompany.scaperuntlp.view.SomCasa;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NoiteTest {
    private final GameState e=new GameState(new Perfil(1,"Noite",0,0,Map.of()));
    private final InimigoController ia=new InimigoController(e.inimigo,e.jogador,e.mapa);

    @Test void olhaParaOJogadorDurantePerseguicao() {
        e.inimigo.definirPosicao(3.5,6.5);
        for(int i=0;i<24;i++){
            e.jogador.posicionar(2.8+i*.06,3.5,0);
            ia.atualizar(.02,true,false);
            assertEquals(Inimigo.Estado.PERSEGUINDO,e.inimigo.getEstado());
            double a=Math.atan2(e.jogador.getY()-e.inimigo.getY(),e.jogador.getX()-e.inimigo.getX());
            assertEquals(a,e.inimigo.olhar(),1e-8);
        }
    }

    @Test void lanternaAfetaDeteccao() {
        e.inimigo.definirPosicao(4.5,7.8);
        ia.atualizar(.01,false,true);
        assertEquals(Inimigo.Estado.PATRULHANDO,e.inimigo.getEstado());
        ia.atualizar(.01,true,true);
        assertEquals(Inimigo.Estado.PERSEGUINDO,e.inimigo.getEstado());
    }

    @Test void moedaParaAntesDoMovel() {
        assertNull(e.distrair());
        e.interagir(e.mapa.objetoEm(3,8));
        double[] alvo=e.distrair();
        assertNotNull(alvo);
        assertTrue(alvo[1]>5 && alvo[1]<8.2);
        assertEquals(4,e.moedas());
        assertTrue(e.mapa.livreParaCirculo(alvo[0],alvo[1],.2));
    }

    @Test void cansacoERecuperacao() {
        for(int i=0;i<53;i++)e.correr(true,.1);
        assertFalse(e.correr(true,.1));
        for(int i=0;i<40;i++)e.correr(false,.1);
        assertTrue(e.correr(true,.1));
    }

    @Test void somDirecionalSemDispositivo() {
        try(var som=new SomCasa()){
            byte[] buf=new byte[4096];
            som.atualizar(1,Math.PI/2,1);
            som.sintetizar(buf);
            long esquerda=0,direita=0;
            for(int i=0;i<buf.length;i+=4){
                esquerda+=Math.abs((int)(short)((buf[i]&255)|(buf[i+1]<<8)));
                direita+=Math.abs((int)(short)((buf[i+2]&255)|(buf[i+3]<<8)));
            }
            assertTrue(direita>esquerda && esquerda>0);
        }
    }
}
