package com.mycompany.scaperuntlp.model;

import java.util.*;

/** Cada bilhete dá uma pista parcial. A regra só aparece no painel do cofre. */
public class Cofre {
    public final ObjetoMapa bilhete, caixa;
    public final String origem, destino, regra, pista;
    private final String senha;
    private String entrada = "";

    public Cofre(ObjetoMapa bilhete, String origem, ObjetoMapa caixa, String destino, int tipo) {
        this.bilhete = bilhete;
        this.caixa = caixa;
        this.origem = origem;
        this.destino = destino;
        List<Integer> numeros = new ArrayList<>(List.of(1,2,3,4,5,6,7,8,9));
        Collections.shuffle(numeros);
        int a = numeros.get(0), b = numeros.get(1), c = numeros.get(2);
        pista = a + "  " + b + "  " + c;
        switch (tipo) {
            case 0 -> {
                regra = "O espelho lê o bilhete da direita para a esquerda.";
                senha = "" + c + b + a;
            }
            case 1 -> {
                regra = "O menor primeiro. O maior por último.";
                int min = Math.min(a,Math.min(b,c)), max = Math.max(a,Math.max(b,c));
                senha = "" + min + (a+b+c-min-max) + max;
            }
            default -> {
                regra = "Cada número e seu par somam dez. Digite os pares na mesma ordem.";
                senha = "" + (10-a) + (10-b) + (10-c);
            }
        }
    }
    public String visor() { return entrada + "_".repeat(3-entrada.length()); }
    public void limpar() { entrada = ""; }
    public void digitar(int n) { if (n>=1 && n<=9 && entrada.length()<3) entrada += n; }
    public boolean completo() { return entrada.length()==3; }
    public boolean correto() { return senha.equals(entrada); }
}
