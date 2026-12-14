package com.mycompany.scaperuntlp.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Mapa 40x40. Coordena colisões físicas com paredes e móveis. */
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
        criarLimites();
        criarDivisorias();
        if (superior) {
            abrirGaragem();
            andarSuperior();
        } else adicionarMoveis();
        adicionar(TipoObjeto.ESCADA, 10, 9, 1.06, 180);
        adicionar(TipoObjeto.ESCADA, 29, 21, 1.06, 180);
    }

    public record Portal(int x, int y, boolean horizontal) {}
    private final List<Portal> portais = new ArrayList<>();
    public List<Portal> portais() { return Collections.unmodifiableList(portais); }

    private void parede(boolean horizontal,int eixo,int inicio,int fim,int... portas) {
        for(int i=inicio;i<=fim;i++) paredes[horizontal?eixo:i][horizontal?i:eixo]=1;
        for(int i:portas) {
            int x=horizontal?i:eixo, y=horizontal?eixo:i;
            paredes[y][x]=0;
            portais.add(new Portal(x,y,horizontal));
        }
    }

    private void mob(TipoObjeto tipo,int x,int y,int graus) {
        adicionar(tipo,x,y,tipo.getAlturaRelativa(),graus);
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
        mob(TipoObjeto.CADEIRA,19,5,90);
        mob(TipoObjeto.ARMARIO,23,2,0);
        mob(TipoObjeto.CAMA,30,3,0);
        mob(TipoObjeto.CAMA,35,3,0);
        mob(TipoObjeto.COMODA,33,2,0);
        mob(TipoObjeto.ABAJUR,31,3,0);
        mob(TipoObjeto.ARMARIO,37,8,90);
        mob(TipoObjeto.SOFA,33,9,180);
        for(int x:new int[]{2,3,4,5,8,9,10}) mob(TipoObjeto.ESTANTE,x,16,0);
        for(int y:new int[]{18,19,20,21}) mob(TipoObjeto.ESTANTE,10,y,90);
        mob(TipoObjeto.ARMARIO,2,18,270);
        mob(TipoObjeto.POLTRONA,5,22,180);
        mob(TipoObjeto.SOFA,16,19,270);
        mob(TipoObjeto.ABAJUR,16,17,0);
        mob(TipoObjeto.CAMA,35,20,90);
        mob(TipoObjeto.ARMARIO,37,22,90);
        mob(TipoObjeto.COMODA,32,16,0);
        mob(TipoObjeto.BANHEIRA,4,36,0);
        mob(TipoObjeto.BALCAO,2,30,270);
        mob(TipoObjeto.COMODA,9,37,180);
        mob(TipoObjeto.CAIXOTE,18,35,0);
        mob(TipoObjeto.LAVADORA,17,37,0);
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
            parede(true,25,1,38,6,18,32);
            parede(false,12,26,38,31);
            parede(false,26,26,38,33);
            parede(false,6,26,32,30);
            parede(true,32,1,5,4);
            parede(true,32,34,38,36);
            parede(true,8,1,4);
            parede(false,22,15,20,18);
            parede(true,22,14,21,16);
        } else {
            // Vestíbulo com alcova, passagem de serviço e corredor em L.
            parede(true,9,1,5);
            parede(false,6,1,9,5,8);
            parede(false,14,1,11,7);
            parede(false,24,1,11,4);
            parede(true,12,1,38,7,20,31);
            parede(true,15,1,10,6);
            parede(true,15,24,38,34);
            parede(false,12,16,24,21);
            parede(false,25,16,24,18);
            parede(true,25,1,38,5,19);
            parede(false,11,26,38,30);
            parede(false,26,26,38);
            parede(true,33,1,7,3);
            parede(false,16,26,32,29);
            parede(false,21,1,6,3);
            parede(true,8,28,33,30);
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
        adicionar(TipoObjeto.SAIDA,37,32,.96,90);
        mob(TipoObjeto.COMODA,2,2,0);
        mob(TipoObjeto.ABAJUR,2,8,0);
        mob(TipoObjeto.POLTRONA,5,7,90);
        mob(TipoObjeto.ARMARIO,9,2,0);
        mob(TipoObjeto.CAMA,12,5,0);
        mob(TipoObjeto.COMODA,11,2,0);
        mob(TipoObjeto.BALCAO,17,2,0);
        mob(TipoObjeto.ESTANTE,16,9,0);
        mob(TipoObjeto.CAIXOTE,23,5,0);
        mob(TipoObjeto.ARMARIO,22,9,0);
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
        mob(TipoObjeto.POLTRONA,23,19,90);
        mob(TipoObjeto.ABAJUR,22,16,0);
        mob(TipoObjeto.PIANO,14,18,270);
        mob(TipoObjeto.COMODA,20,23,180);
        mob(TipoObjeto.ARMARIO,27,22,270);
        mob(TipoObjeto.CAMA,35,18,90);
        mob(TipoObjeto.COMODA,37,21,90);
        mob(TipoObjeto.ABAJUR,35,17,0);
        mob(TipoObjeto.CAMA,5,36,0);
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
                if (celulaParede(cx, cy)) {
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
        // Um setor tem 4 × 4 células. Cadastra o móvel também na borda vizinha.
        for (int sy=(int)novo.getMinY()/4; sy<=(int)novo.getMaxY()/4; sy++)
            for (int sx=(int)novo.getMinX()/4; sx<=(int)novo.getMaxX()/4; sx++)
                setores.get(sy*10+sx).add(novo);
        return novo;
    }

    public boolean celulaParede(int x, int y) {
        return x < 0 || y < 0 || x >= LARGURA || y >= ALTURA || paredes[y][x] != 0;
    }

    public boolean parede(double x, double y) {
        return celulaParede((int) Math.floor(x), (int) Math.floor(y));
    }

    /** Mantido para consultas pela célula central do móvel. */
    public ObjetoMapa objetoEm(int x, int y) {
        for (ObjetoMapa objeto : objetos) {
            if (objeto.getX() == x && objeto.getY() == y) return objeto;
        }
        return null;
    }

    /** Consulta pela área física do móvel, inclusive camas maiores que uma célula. */
    public ObjetoMapa objetoEm(double x, double y) {
        for (ObjetoMapa objeto : objetos) {
            if (objeto.contem(x, y)) return objeto;
        }
        return null;
    }

    public boolean bloqueado(double x, double y) {
        return !livreParaCirculo(x, y, 0);
    }

    /** Testa círculos contra os retângulos das paredes e dos móveis. */
    public boolean livreParaCirculo(double x, double y, double raio) {
        if (raio < 0 || !Double.isFinite(x) || !Double.isFinite(y)) return false;
        int minX = (int) Math.floor(x - raio);
        int maxX = (int) Math.floor(x + raio);
        int minY = (int) Math.floor(y - raio);
        int maxY = (int) Math.floor(y + raio);

        for (int cy = minY; cy <= maxY; cy++) {
            for (int cx = minX; cx <= maxX; cx++) {
                if (!celulaParede(cx, cy)) continue;
                double pontoX = Math.max(cx, Math.min(x, cx + 1.0));
                double pontoY = Math.max(cy, Math.min(y, cy + 1.0));
                double dx = x - pontoX;
                double dy = y - pontoY;
                if (dx * dx + dy * dy <= raio * raio) return false;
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

    public boolean linhaDeVisao(double x, double y, double x2, double y2) {
        int passos = (int)Math.ceil(Math.hypot(x2-x,y2-y)/.08);
        for (int i=0;i<passos;i++) {
            double px=x+(x2-x)*i/passos, py=y+(y2-y)*i/passos;
            if (parede(px,py)) return false;
            var vizinhos = setores.get((int)py/4*10+(int)px/4);
            for (int k=0;k<vizinhos.size();k++) {
                var o=vizinhos.get(k);
                if (o.getAlturaRelativa()>=.68 && o.contem(px,py)) return false;
            }
        }
        return true;
    }

    /** A linha é bloqueada por paredes, útil para verificação de interação. */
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
