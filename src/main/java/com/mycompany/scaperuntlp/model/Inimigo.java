package com.mycompany.scaperuntlp.model;
/** Estado e posição do perseguidor no mapa 3D (plano X/Y). */
public class Inimigo {
 public enum Estado { PATRULHANDO, PERSEGUINDO, PROCURANDO }
 private double x=12.5,y=3.5,destinoX=12.5,destinoY=3.5;
 private Estado estado=Estado.PATRULHANDO;
 private final double velocidade=2.25,raioDeteccao=8.0,raioFuga=13.0;
 public double getX(){return x;} public double getY(){return y;}
 public double getVelocidade(){return velocidade;} public double getRaioDeteccao(){return raioDeteccao;}
 public double getRaioFuga(){return raioFuga;} public double getDestinoX(){return destinoX;}
 public double getDestinoY(){return destinoY;} public Estado getEstado(){return estado;}
 public void setEstado(Estado e){estado=e;} public void setDestino(double x,double y){destinoX=x;destinoY=y;}
 public void mover(double dx,double dy){x+=dx;y+=dy;} public void definirPosicao(double x,double y){this.x=x;this.y=y;}
}