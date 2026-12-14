package com.mycompany.scaperuntlp;

import com.mycompany.scaperuntlp.controller.*;
import com.mycompany.scaperuntlp.model.*;
import com.mycompany.scaperuntlp.util.Exportador;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import static com.mycompany.scaperuntlp.model.Resultado.Fim.*;

class ScapeRunTest {
    private final GameState jogo = new GameState(new Perfil(1,"Teste",0,0,Map.of()));

    @Test void camera() { TesteCameraEMovimento.main(new String[0]); }
    @Test void moveis() { TesteMecanicas.main(new String[0]); }
    @Test void cache() throws Exception { TesteOtimizacao.main(new String[0]); }

    @Test void coletaECompras() {
        ObjetoMapa mesa = jogo.mapa.objetoEm(3,8);
        jogo.interagir(mesa);
        jogo.interagir(mesa);
        assertEquals(5, jogo.moedas());
        assertEquals(0, jogo.fusiveis());
        abrir(jogo.mapa.objetoEm(2,35));
        assertEquals(1, jogo.fusiveis());
        assertFalse(jogo.comprar(Item.AMULETO));
        jogo.interagir(jogo.mapa.objetoEm(36,3));
        assertTrue(jogo.comprar(Item.AMULETO));
        assertEquals(0, jogo.moedas());
        assertTrue(jogo.capturar());
        assertNull(jogo.resultado());
        assertFalse(jogo.capturar());
        assertEquals(CAPTURA, jogo.resultado().fim());
        assertSame(jogo.resultado(), jogo.terminar(FUGA));
    }

    @Test void kitETempo() {
        coletar();
        assertTrue(jogo.comprar(Item.RELOGIO));
        assertEquals(525, jogo.restante());
        assertFalse(jogo.comprar(Item.RELOGIO));
        assertTrue(jogo.comprar(Item.KIT));
        jogo.interagir(jogo.mapa.objetoEm(19,5));
        assertEquals(1, jogo.geradores());
        assertEquals(2, jogo.fusiveis());
        assertFalse(jogo.possui(Item.KIT));
        jogo.avancar(525);
        assertEquals(TEMPO, jogo.resultado().fim());
    }

    private void abrir(ObjetoMapa caixa) {
        jogo.interagir(caixa);
        Cofre c = jogo.painel();
        assertNotNull(c);
        int[] n = Arrays.stream(c.pista.split("  ")).mapToInt(Integer::parseInt).toArray();
        if (c.regra.contains("espelho")) n = new int[]{n[2],n[1],n[0]};
        else if (c.regra.contains("menor")) Arrays.sort(n);
        else for (int i=0;i<3;i++) n[i]=10-n[i];
        for (int d:n) jogo.digitar(d);
        assertNull(jogo.painel());
        assertTrue(caixa.utilizado());
    }

    private void escada() {
        jogo.interagir(jogo.mapa.objetoEm(10,9));
        assertTrue(jogo.mapa.livreParaCirculo(jogo.jogador.getX(),jogo.jogador.getY(),.2));
    }

    @Test void alarmeEAndares() {
        ObjetoMapa caixa = jogo.mapa.objetoEm(2,35);
        jogo.interagir(caixa);
        assertNull(jogo.painel());
        jogo.interagir(jogo.mapa.objetoEm(3,8));
        jogo.interagir(caixa);
        for (int i=0;i<3;i++) jogo.digitar(1);
        assertTrue(jogo.ouvir());
        assertFalse(caixa.utilizado());
        jogo.fecharPainel();
        abrir(caixa);
        escada();
        assertTrue(jogo.mapa.superior);
        assertFalse(jogo.inimigoPresente());
        jogo.avancar(10);
        assertTrue(jogo.inimigoPresente());
        jogo.interagir(jogo.mapa.objetoEm(29,21));
        assertSame(jogo.terreo,jogo.mapa);
        assertEquals(1,jogo.fusiveis());
        assertTrue(caixa.utilizado());
    }

    private void coletar() {
        jogo.interagir(jogo.mapa.objetoEm(3,8));
        jogo.interagir(jogo.mapa.objetoEm(36,3));
        abrir(jogo.mapa.objetoEm(2,35));
        escada();
        jogo.interagir(jogo.mapa.objetoEm(36,16));
        abrir(jogo.mapa.objetoEm(3,22));
        abrir(jogo.mapa.objetoEm(36,36));
        escada();
    }

    private void reparar() {
        coletar();
        repararAndar();
        escada();
        repararAndar();
        escada();
    }

    private void repararAndar() {
        for (var o : jogo.mapa.getObjetos()) if (o.getTipo() == TipoObjeto.GERADOR) {
            jogo.interagir(o);
            assertTrue(jogo.testarReparo());
            jogo.cancelarReparo();
            jogo.interagir(o);
            for (int k = 0; k < 2; k++) {
                for (int i = 0; i < 300 && Math.abs(jogo.marcador()-jogo.centro()) > .02; i++) jogo.avancar(.01);
                assertFalse(jogo.testarReparo());
            }
            assertTrue(o.utilizado());
        }
    }

    @Test void trancasEFuga() {
        var porta = jogo.mapa.objetoEm(37,32);
        jogo.interagir(porta);
        assertFalse(jogo.noFinal());
        assertTrue(jogo.mapa.celulaParede(26,32));
        reparar();
        assertEquals(3, jogo.geradores());
        assertEquals(0, jogo.fusiveis());
        assertFalse(jogo.mapa.celulaParede(26,32));
        jogo.interagir(porta);
        assertTrue(jogo.noFinal());
        for (int k = 0; k < 9; k++) {
            String simbolo = jogo.puzzle.ordem().split("   →   ")[jogo.puzzle.indice()];
            String pista = jogo.puzzle.pista(Puzzle.SIMBOLOS.indexOf(simbolo));
            jogo.puzzle.digitar(Integer.parseInt(pista.split(" = ")[1]));
        }
        jogo.avancar(0);
        assertEquals(FUGA, jogo.resultado().fim());
        assertTrue(jogo.resultado().placar() > 1500);
    }

    @Test void bloqueioFinal() {
        reparar();
        jogo.interagir(jogo.mapa.objetoEm(37,32));
        jogo.avancar(37);
        assertEquals(BLOQUEIO, jogo.resultado().fim());
        var puzzle = new Puzzle(1);
        for (int k = 0; k < 3; k++) puzzle.digitar(0);
        assertTrue(puzzle.falhou());
    }

    @Test void patrulhaPercorreACasaSemColidir() {
        var j = jogo.jogador;
        j.entrarNoArmario(jogo.mapa.objetoEm(5,36), 6.5,32.5);
        var ia = new InimigoController(jogo.inimigo, j, jogo.mapa);
        Set<Integer> salas = new HashSet<>();
        for (int k=0; k<4000; k++) {
            ia.atualizar(.05);
            double x = jogo.inimigo.getX(), y = jogo.inimigo.getY();
            assertTrue(jogo.mapa.livreParaCirculo(x,y,.20));
            salas.add(jogo.mapa.sala(x,y));
        }
        assertEquals(Set.of(0,1,2,3,4,5,6,7),salas);
    }

    @Test void patrulhaSuperior() {
        escada();
        var j = jogo.jogador;
        j.entrarNoArmario(jogo.mapa.objetoEm(30,3),6.5,28.5);
        var ia = new InimigoController(jogo.inimigo,j,jogo.mapa);
        Set<Integer> salas = new HashSet<>();
        for (int i=0;i<4000;i++) {
            ia.atualizar(.05);
            double x=jogo.inimigo.getX(), y=jogo.inimigo.getY();
            assertTrue(jogo.mapa.livreParaCirculo(x,y,.20));
            salas.add(jogo.mapa.sala(x,y));
        }
        assertEquals(Set.of(0,1,2,3,4,5,6,7,8),salas);
    }

    @Test void camaEPerseguicao() {
        var j = jogo.jogador;
        var controle = new JogadorController(j,jogo.mapa,new InputController());
        var ia = new InimigoController(jogo.inimigo,j,jogo.mapa);
        jogo.inimigo.definirPosicao(8.5,5.5);
        j.posicionar(11,5.5,0);
        ia.atualizar(.05);
        assertEquals(Inimigo.Estado.PERSEGUINDO, jogo.inimigo.getEstado());
        controle.interagir();
        assertTrue(j.sobCama());
        controle.moverComColisao(1,1);
        assertEquals(12.5,j.getX());
        ia.atualizar(.05);
        assertEquals(Inimigo.Estado.PROCURANDO, jogo.inimigo.getEstado());
        for(int k=0;k<260;k++) ia.atualizar(.05);
        assertEquals(Inimigo.Estado.PATRULHANDO, jogo.inimigo.getEstado());
        controle.interagir();
        assertFalse(j.isEscondido());
        assertEquals(11,j.getX());
    }

    @Test void mapaAcessivel() {
        assertEquals(40,MapaJogo.ALTURA);
        assertEquals(40,MapaJogo.LARGURA);
        for (int etapa=0;etapa<3;etapa++) {
            boolean aberta = etapa>0;
            if (etapa==2) escada();
            if (aberta) jogo.mapa.abrirGaragem();
            var fila = new ArrayDeque<Integer>();
            var vistos = new HashSet<Integer>();
            Set<ObjetoMapa> alcancados = new HashSet<>();
            fila.add(123);
            var j = jogo.jogador;
            var c = new JogadorController(j,jogo.mapa,new InputController());
            while (!fila.isEmpty()) {
                int pos = fila.remove();
                double x=pos%40+.5, y=pos/40+.5;
                if (!vistos.add(pos) || !jogo.mapa.livreParaCirculo(x,y,.2)) continue;
                for (var o : jogo.mapa.getObjetos()) {
                    if (Math.hypot(x-o.getCentroX(),y-o.getCentroY()) > 2) continue;
                    j.posicionar(x,y,Math.atan2(o.getCentroY()-y,o.getCentroX()-x));
                    if (c.getAlvoInteracao() == o) alcancados.add(o);
                }
                for (int delta : new int[]{-1,1,-40,40}) fila.add(pos+delta);
            }
            for (var o : jogo.mapa.getObjetos())
                assertEquals(aberta || jogo.mapa.sala(o.getX(),o.getY())!=8, alcancados.contains(o), o.getTipo()+" "+o.getX()+","+o.getY());
        }
    }

    @Test void csv(@TempDir Path pasta) throws Exception {
        Path arq = pasta.resolve("ranking.csv");
        Exportador.csv(arq,List.of(new Classificacao("Luiz Flávio",1300,1,3)));
        assertTrue(Files.readString(arq).contains("1;\"Luiz Flávio\";1300;1;3"));
    }

    @Test void progressao() {
        var avancado = new GameState(new Perfil(1,"Ana",0,8,Map.of(Melhoria.PASSO,2, Melhoria.PRECISAO,1)));
        assertEquals(5,avancado.perfil.dificuldade());
        assertTrue(avancado.jogador.getVelocidade() > jogo.jogador.getVelocidade());
        assertTrue(avancado.inimigo.getVelocidade() > jogo.inimigo.getVelocidade());
        assertTrue(avancado.faixa() > jogo.faixa());
        assertTrue(avancado.restante() < jogo.restante());
    }
}
