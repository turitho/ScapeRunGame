package com.mycompany.scaperuntlp.model;

import java.util.*;
import static com.mycompany.scaperuntlp.model.Resultado.Fim;

public class GameState {
    public final MapaJogo terreo = new MapaJogo(), superior = new MapaJogo(true);
    public MapaJogo mapa = terreo;
    private final List<Cofre> cofres = new ArrayList<>();
    private Cofre painel;
    private double chegada;
    private boolean ruido;
    public Cofre painel() { return painel; }
    public boolean inimigoPresente() { return chegada <= 0; }
    public boolean ouvir() { boolean houve = ruido; ruido = false; return houve; }
    public String objetivo() {
        if (geradores == 3) return "Garagem  /  térreo   •   acesse a saída";
        if (fusiveis > 0) {
            for (var andar : List.of(mapa, mapa == terreo ? superior : terreo))
                for (var o : andar.getObjetos()) if (o.getTipo()==TipoObjeto.GERADOR && !o.utilizado())
                    return "Repare o gerador  /  " + andar.nomeSala(andar.sala(o.getX(),o.getY())) + " • " + andar.andar();
        }
        for (var c : cofres) if (c.bilhete.utilizado() && !c.caixa.utilizado()) return "Abra o cofre  /  " + c.destino;
        for (var c : cofres) if (!c.bilhete.utilizado()) return "Procure o diário  /  " + c.origem;
        return "Procure a garagem";
    }

    public void fecharPainel() { painel = null; }
    public void digitar(int tecla) {
        if (painel == null || resultado != null) return;
        painel.digitar(tecla);
        if (!painel.completo()) return;
        if (painel.correto()) {
            painel.caixa.usar();
            fusiveis++;
            placar += 80;
            itens.add("Cofre aberto  •  " + painel.destino);
            avisar("Fusível recuperado. Agora procure um gerador.");
            painel = null;
        } else {
            painel.limpar();
            ruido = true;
            avisar("Código errado! O alarme atraiu o perseguidor.");
        }
    }

    private void escada(ObjetoMapa alvo) {
        boolean perseguido = inimigoPresente() && inimigo.getEstado()==Inimigo.Estado.PERSEGUINDO;
        mapa = mapa == terreo ? superior : terreo;
        jogador.posicionar(alvo.getCentroX(), alvo.getCentroY()-1.83, -Math.PI/2);
        inimigo.definirPosicao(alvo.getCentroX()-1.35, alvo.getCentroY());
        chegada = perseguido ? 2.5 : 9;
        ruido = false;
        avisar(mapa.andar() + (perseguido ? "  •  Ele está logo atrás de você!" : "  •  Você ouve passos na escada."));
    }
    public final Jogador jogador = new Jogador();
    public final Inimigo inimigo = new Inimigo();
    public final Perfil perfil;
    public final Puzzle puzzle;
    private final List<String> itens = new ArrayList<>();
    private final Set<Item> compras = EnumSet.noneOf(Item.class);
    private int placar, moedas, fusiveis, geradores, acertos, pistas;
    private double restante, duracao, fase, avisoTempo;
    private String aviso = "";
    public enum Reparo { OFICINA, BIBLIOTECA, MOTOR }
    private final List<Integer> chaves = new ArrayList<>(List.of(1,2,3));
    private static final List<String> SIMBOLOS = List.of("Lua","Sol","Olho");
    private double rotacao;
    private boolean notaLida;
    public double rotacao(){ return rotacao; }
    public String nota(){
        return String.join(" → ",chaves.stream().map(n -> SIMBOLOS.get(n-1)).toList());
    }
    public Reparo tipoReparo(){
        if(reparo==null) return null;
        if(mapa.superior) return Reparo.MOTOR;
        return mapa.sala(reparo.getX(),reparo.getY())==3 ? Reparo.BIBLIOTECA : Reparo.OFICINA;
    }
    public boolean chave(int numero){
        if(tipoReparo()!=Reparo.BIBLIOTECA || numero<1 || numero>3)return false;
        if(chaves.get(acertos)!=numero){acertos=0;return true;}
        if(++acertos==3)concluirReparo();
        return false;
    }
    public void acelerar(boolean ligado,double dt){
        if(tipoReparo()!=Reparo.MOTOR)return;
        rotacao=Math.max(0,Math.min(1,rotacao+(ligado?.24:-.29)*dt));
        if(rotacao>=1)concluirReparo();
    }
    private ObjetoMapa reparo;
    private Resultado resultado;
    private boolean noFinal;

    public GameState(Perfil perfil) {
        this.perfil = perfil;
        Collections.shuffle(chaves);
        jogador.aplicarPerfil(perfil);
        inimigo.configurar(perfil.dificuldade());
        puzzle = new Puzzle(perfil.dificuldade());
        restante = 480 + 30 * perfil.nivel(Melhoria.TEMPO) - 15 * (perfil.dificuldade() - 1);
        jogador.girar(Math.PI / 2);
        var destinos = new ArrayList<>(List.of(superior.objetoEm(3,22), superior.objetoEm(36,36)));
        Collections.shuffle(destinos);
        var regras = new ArrayList<>(List.of(0,1,2));
        Collections.shuffle(regras);
        cofres.add(new Cofre(terreo.objetoEm(3,8), "Entrada • térreo", terreo.objetoEm(2,35), "Despensa • térreo", regras.get(0)));
        cofres.add(new Cofre(terreo.objetoEm(36,3), "Cozinha • térreo", destinos.get(0),
                superior.nomeSala(superior.sala(destinos.get(0).getX(),destinos.get(0).getY()))+" • superior",regras.get(1)));
        cofres.add(new Cofre(superior.objetoEm(36,16), "Quarto azul • superior", destinos.get(1),
                superior.nomeSala(superior.sala(destinos.get(1).getX(),destinos.get(1).getY()))+" • superior",regras.get(2)));
        avisar("A última página do diário foi arrancada. Examine a escrivaninha com E.");
    }

    private double folego=1;
    private boolean cansado;
    public double folego(){ return folego; }
    public boolean correr(boolean solicitado,double dt){
        boolean corre=solicitado && !cansado;
        folego=Math.max(0,Math.min(1,folego+dt*(corre?-.19:.105)));
        if(folego==0) cansado=true;
        if(folego>=.35) cansado=false;
        return corre;
    }

    public double[] distrair(){
        if (moedas==0 || jogador.isEscondido() || resultado!=null){
            avisar("Você precisa de uma moeda e espaço para lançar.");
            return null;
        }
        double x=jogador.getX(), y=jogador.getY();
        double dx=.1*Math.cos(jogador.getAngulo()),dy=.1*Math.sin(jogador.getAngulo());
        int n=0;
        while(n<95 && mapa.livreParaCirculo(x+dx,y+dy,.21)){ x+=dx; y+=dy; n++; }
        if(n<15){ avisar("Mire em uma passagem livre."); return null; }
        moedas--;
        avisar("A moeda caiu a "+Math.round(n*.1)+" m. Afaste-se em silêncio.");
        return new double[]{x,y};
    }

    public int placar() { return placar; }
    public int moedas() { return moedas; }
    public int fusiveis() { return fusiveis; }
    public int geradores() { return geradores; }
    public int acertos() { return acertos; }
    public double restante() { return restante; }
    public boolean noFinal() { return noFinal; }
    public boolean reparando() { return reparo != null; }
    public Resultado resultado() { return resultado; }
    public String aviso() { return avisoTempo > 0 ? aviso : ""; }
    public void avisar(String texto) { aviso = texto; avisoTempo = 3.5; }
    public List<String> inventario() { return List.copyOf(itens); }
    public boolean possui(Item item) { return compras.contains(item); }
    public double marcador() { return 1 - Math.abs(1 - fase); }
    public double faixa() { return 0.26 + 0.05 * perfil.nivel(Melhoria.PRECISAO); }
    public double centro() { return acertos == 0 ? 0.65 : 0.35; }

    public void avancar(double dt) {
        if (resultado != null) return;
        duracao += dt;
        if (noFinal) {
            puzzle.avancar(dt);
            if (puzzle.falhou()) terminar(Fim.BLOQUEIO);
            else if (puzzle.resolvido()) terminar(Fim.FUGA);
            return;
        }
        restante = Math.max(0, restante - dt);
        avisoTempo -= dt;
        chegada -= dt;
        if (reparando()) fase = (fase + dt * (0.8 + 0.08 * perfil.dificuldade())) % 2;
        if (restante <= 0) terminar(Fim.TEMPO);
    }

    public boolean comprar(Item item) {
        if (resultado != null || noFinal || possui(item) || moedas < item.preco) return false;
        moedas -= item.preco;
        compras.add(item);
        if (item == Item.RELOGIO) restante += 45;
        itens.add(item.nome + (item == Item.RELOGIO ? "  ·  +45 s aplicados" : "  ·  disponível"));
        return true;
    }

    private void consumir(Item item) {
        compras.remove(item);
        itens.remove(item.nome + "  ·  disponível");
        itens.add(item.nome + "  ·  usado");
    }

    public void interagir(ObjetoMapa alvo) {
        if (resultado != null || noFinal || jogador.isEscondido() || alvo == null || reparando() || painel != null || !mapa.getObjetos().contains(alvo)) return;
        if (alvo.utilizado()) {
            avisar(alvo.getTipo() == TipoObjeto.GERADOR ? "Gerador em funcionamento." : "Você já revistou este móvel.");
            return;
        }
        switch (alvo.getTipo()) {
            case PORTA_PRINCIPAL -> avisar("Trancada por fora. A saída fica na garagem.");
            case ESCADA -> escada(alvo);
            case COFRE -> {
                Cofre c = cofres.stream().filter(k -> k.caixa == alvo).findFirst().orElseThrow();
                if (!c.bilhete.utilizado()) avisar("Falta o diário de " + c.origem);
                else { painel = c; painel.limpar(); avisoTempo = 0; }
            }
            case CAIXOTE -> avisar("Caixote fechado. Use-o para despistar o perseguidor.");
            case MESA -> {
                Cofre c = cofres.stream().filter(k -> k.bilhete == alvo).findFirst().orElseThrow();
                alvo.usar();
                String pista = puzzle.pista(pistas++);
                itens.add(c.origem + "   •   " + pista);
                itens.add(switch(cofres.indexOf(c)){
                    case 0 -> "03h17   A luz caiu. Ele ainda está lá em cima.";
                    case 1 -> "03h21   Ele para para ouvir cada porta.";
                    default -> "03h29   As três marcas abrem a garagem.";
                });
                itens.add(c.destino + "  •  " + c.pista);
                placar += 20;
                moedas += 5;
                avisar("Diário: " + c.pista + "   /   Cofre: " + c.destino);
            }
            case ESTANTE -> {
                alvo.usar();
                placar += 40;
                moedas += 3;
                avisar("Você encontrou 3 moedas na estante.");
            }
            case ANOTACAO -> {
                if(!notaLida){itens.add("Circuitos da biblioteca • "+nota());notaLida=true;}
                avisar("Ordem dos circuitos • "+nota());
            }
            case GERADOR -> {
                if (fusiveis == 0) { avisar("Encontre um diário e resolva o enigma do cofre."); return; }
                reparo = alvo;
                acertos = 0;
                fase = 0;
                avisoTempo = 0;
                if (possui(Item.KIT)) {
                    consumir(Item.KIT);
                    concluirReparo();
                }
            }
            case SAIDA -> {
                if (geradores == 3) noFinal = true;
                else avisar("Ligue os três geradores para destrancar a garagem.");
            }
            default -> { }
        }
    }

    public void cancelarReparo() { reparo = null; acertos = 0; rotacao=0; }

    public boolean testarReparo() {
        if (tipoReparo()!=Reparo.OFICINA || resultado != null) return false;
        if (Math.abs(marcador() - centro()) > faixa() / 2) {
            acertos = 0;
            avisar("O barulho chamou a atenção do perseguidor!");
            return true;
        }
        if (++acertos == 2) concluirReparo();
        return false;
    }

    private void concluirReparo() {
        reparo.usar();
        cancelarReparo();
        fusiveis--;
        geradores++;
        placar += 250;
        moedas += 5;
        if (geradores == 3) terreo.abrirGaragem();
        avisar(geradores == 3 ? "A garagem abriu! Vá até o painel de saída." : "Gerador ligado. +250 de placar e +5 moedas.");
    }

    public boolean capturar() {
        if (resultado != null || noFinal || jogador.isEscondido()) return false;
        if (possui(Item.AMULETO)) {
            consumir(Item.AMULETO);
            avisar("O amuleto afastou o perseguidor.");
            return true;
        }
        terminar(Fim.CAPTURA);
        return false;
    }

    public Resultado terminar(Fim fim) {
        if (resultado == null) {
            if (fim == Fim.FUGA) placar += 500 + (int) restante;
            int pontos = placar / 100 + (fim == Fim.DESISTENCIA ? 0 : 1);
            resultado = new Resultado(UUID.randomUUID(), fim, placar, pontos, moedas,
                    geradores, (int) duracao, perfil.dificuldade());
        }
        return resultado;
    }
}
