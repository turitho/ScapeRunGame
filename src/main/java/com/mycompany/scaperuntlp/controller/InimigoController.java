package com.mycompany.scaperuntlp.controller;
import com.mycompany.scaperuntlp.model.Inimigo;
import com.mycompany.scaperuntlp.model.Jogador;
import com.mycompany.scaperuntlp.model.MapaJogo;
/** IA: patrulha, detecta, persegue, perde o alvo e investiga a última posição. */
public class InimigoController {
 private static final double RAIO=0.22;
 private final Inimigo inimigo; private final Jogador jogador; private final MapaJogo mapa;
 private final double[][] rota={{12.5,3.5},{17.5,3.5},{17.5,7.5},{12.5,7.5}};
 private int ponto; private double ultimaX,ultimaY,tempoBusca;
 public InimigoController(Inimigo i,Jogador j,MapaJogo m){inimigo=i;jogador=j;mapa=m;inimigo.setDestino(rota[0][0],rota[0][1]);ultimaX=j.getX();ultimaY=j.getY();}
 public void atualizar(double dt){
  double distancia=Math.hypot(jogador.getX()-inimigo.getX(),jogador.getY()-inimigo.getY());
  if(jogador.isEscondido()){if(inimigo.getEstado()==Inimigo.Estado.PERSEGUINDO){inimigo.setEstado(Inimigo.Estado.PROCURANDO);inimigo.setDestino(ultimaX,ultimaY);tempoBusca=5;}mover(dt);return;}
  if(inimigo.getEstado()==Inimigo.Estado.PATRULHANDO&&distancia<=inimigo.getRaioDeteccao())inimigo.setEstado(Inimigo.Estado.PERSEGUINDO);
  if(inimigo.getEstado()==Inimigo.Estado.PERSEGUINDO){if(distancia>inimigo.getRaioFuga()){inimigo.setEstado(Inimigo.Estado.PROCURANDO);inimigo.setDestino(ultimaX,ultimaY);tempoBusca=4;}else{ultimaX=jogador.getX();ultimaY=jogador.getY();inimigo.setDestino(ultimaX,ultimaY);}}
  if(inimigo.getEstado()==Inimigo.Estado.PROCURANDO){mover(dt);tempoBusca-=dt;if(distanciaDestino()<.3||tempoBusca<=0){inimigo.setEstado(Inimigo.Estado.PATRULHANDO);inimigo.setDestino(rota[ponto][0],rota[ponto][1]);}return;}
  if(inimigo.getEstado()==Inimigo.Estado.PATRULHANDO&&distanciaDestino()<.35){ponto=(ponto+1)%rota.length;inimigo.setDestino(rota[ponto][0],rota[ponto][1]);}
  mover(dt);
 }
 private double distanciaDestino(){return Math.hypot(inimigo.getDestinoX()-inimigo.getX(),inimigo.getDestinoY()-inimigo.getY());}
 private void mover(double dt){double dx=inimigo.getDestinoX()-inimigo.getX(),dy=inimigo.getDestinoY()-inimigo.getY(),d=Math.hypot(dx,dy);if(d<.03)return;double passo=Math.min(inimigo.getVelocidade()*dt,d),sx=dx/d*passo,sy=dy/d*passo;int n=Math.max(1,(int)Math.ceil(passo/.06));for(int k=0;k<n;k++){double mx=sx/n,my=sy/n;if(mapa.livreParaCirculo(inimigo.getX()+mx,inimigo.getY(),RAIO))inimigo.mover(mx,0);if(mapa.livreParaCirculo(inimigo.getX(),inimigo.getY()+my,RAIO))inimigo.mover(0,my);}}
}