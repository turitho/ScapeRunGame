package com.mycompany.scaperuntlp.model;

public class Inimigo {
    public enum Estado { PATRULHANDO, PERSEGUINDO, PROCURANDO }
    private double x = 21.5, y = 19.5, destinoX, destinoY;
    private Estado estado = Estado.PATRULHANDO;
    private double velocidade = 2.12, raioDeteccao = 7;

    private double corpo, olhar, passos;
    public double corpo() { return corpo; }
    public double olhar() { return olhar; }
    public double passos() { return passos; }
    public void orientar(double dx,double dy) {
        if (Math.hypot(dx,dy) > .00001) olhar = Math.atan2(dy,dx);
    }

    public void configurar(int dificuldade) {
        velocidade = 2.12 + 0.16 * (dificuldade - 1);
        raioDeteccao = 7 + 0.5 * (dificuldade - 1);
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public double getVelocidade() { return velocidade; }
    public double getRaioDeteccao() { return raioDeteccao; }
    public double getRaioFuga() { return 13; }
    public double getDestinoX() { return destinoX; }
    public double getDestinoY() { return destinoY; }
    public Estado getEstado() { return estado; }
    public void setEstado(Estado estado) { this.estado = estado; }
    public void setDestino(double x, double y) { destinoX = x; destinoY = y; }
    public void mover(double dx, double dy) {
        passos += Math.hypot(dx,dy)*7.8;
        corpo = Math.atan2(dy,dx);
        x += dx; y += dy;
        if (estado==Estado.PERSEGUINDO) orientar(destinoX-x,destinoY-y);
        else olhar=corpo;
    }
    public void definirPosicao(double x, double y) { this.x = x; this.y = y; }
}
