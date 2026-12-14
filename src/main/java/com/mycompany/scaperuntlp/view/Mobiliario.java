package com.mycompany.scaperuntlp.view;

import com.mycompany.scaperuntlp.model.ObjetoMapa;

final class Mobiliario {
    interface Caixa {
        void por(double x0,double y0,double x1,double y1,double baixo,double alto,int cor);
    }
    private static final int MOGNO=0x513127, ESCURO=0x241A17, OURO=0xB68648, LOUCA=0xBBB39D;
    static void montar(ObjetoMapa o,Caixa c) {
        double w=o.getLargura()/2,d=o.getProfundidade()/2,h=o.getAlturaRelativa();
        switch(o.getTipo()) {
            case SOFA, POLTRONA -> {
                int tecido=o.getX()%2==0 ? 0x653831 : 0x42534D;
                c.por(-w,-d,w,d,.045,.18,ESCURO);
                c.por(-w,-d,w,-d+.21,.15,h,tecido);
                for (double x:new double[]{-w,w-.12}) c.por(x,-d,x+.12,d,.12,.37,tecido);
                int n=w>1?3:1;
                double passo=(2*w-.26)/n;
                for(int i=0;i<n;i++){
                    double x=-w+.13+i*passo;
                    c.por(x,-d+.2,x+passo-.012,d,.18,.26,tecido+0x160D09);
                    c.por(x,-d+.2,x+passo-.012,-d+.31,.26,h-.04,tecido+0x0A0705);
                }
                c.por(-w+.15,-.12,-w+.41,.04,.265,.47,0xAD8D60);
            }
            case PORTA_PRINCIPAL -> {
                c.por(-w,-d,w,d,0,h,0x59392F);
                for(double x:new double[]{-w,w-.065})c.por(x,-d,x+.065,d+.025,0,h,0x8D694F);
                c.por(-w,-d,w,d+.027,h-.065,h,0x8D694F);
                for(double x:new double[]{-.55,.055})for(double z:new double[]{.12,.67}){
                    c.por(x,d,x+.49,d+.012,z,z+.47,0x9B6D49);
                    c.por(x+.025,d+.012,x+.465,d+.023,z+.025,z+.445,0x624433);
                }
                c.por(.40,d+.025,.48,d+.055,.46,.66,0xB28D53);
                c.por(.35,d+.055,.48,d+.092,.56,.59,0xDCBB72);
                c.por(.424,d+.055,.452,d+.06,.49,.52,0x201815);
                c.por(-.05,d+.023,.05,d+.054,.96,1.015,0xB28D53);
            }
            case BANCO -> {
                c.por(-w,-d,w,d,.20,.25,0x946C4A);
                c.por(-w,-d,w,-d+.05,.23,h,MOGNO);
                for(double x:new double[]{-w+.05,w-.11})for(double y:new double[]{-d+.03,d-.09})
                    c.por(x,y,x+.06,y+.06,0,.20,MOGNO);
                for(double x:new double[]{-.32,-.15})c.por(x,-.09,x+.125,.16,0,.09,0x40332B);
            }
            case MESA_CENTRO -> {
                c.por(-w,-d,w,d,h-.04,h,0x886048);
                for(double x:new double[]{-w+.06,w-.12})
                    for(double y:new double[]{-d+.04,d-.10})
                        c.por(x,y,x+.06,y+.06,0,h-.04,MOGNO);
                c.por(-.24,-.12,.08,.11,h,h+.027,0x3D4742);
                c.por(-.11,-.19,.14,.05,h+.027,h+.043,0x7F5641);
            }
            case JANTAR, CADEIRA -> {
                c.por(-w,-d,w,d,h*.33,h*.33+.04,MOGNO);
                double topo=w>1?h:.25;
                c.por(-w,-d,w,d,topo-.045,topo,0x906040);
                for(double x:new double[]{-w+.02,w-.07}) for(double y:new double[]{-d+.02,d-.07})
                    c.por(x,y,x+.05,y+.05,0,topo,MOGNO);
                if(w<1){
                    for(int i=-2;i<=2;i++) c.por(i*.11-.016,-d,i*.11+.016,-d+.035,topo,h,MOGNO);
                    c.por(-w,-d,w,-d+.055,h-.075,h,MOGNO);
                } else {
                    for(double x:new double[]{-.8,0,.8}) for(double y:new double[]{-.33,.19})
                        c.por(x-.105,y,x+.105,y+.16,h,h+.012,LOUCA);
                    c.por(-.05,-.05,.05,.05,h,h+.18,0x304B36);
                    c.por(-.02,-.02,.02,.02,h+.18,h+.27,0x304B36);
                }
            }
            case COMODA, BALCAO -> {
                c.por(-w,-d,w,d,.03,h,MOGNO);
                c.por(-w-.025,-d-.02,w+.025,d+.025,h-.04,h+.01,w>1?LOUCA:0x875337);
                int n=w>1?4:2;
                for(int i=0;i<n;i++) for(int j=0;j<3;j++){
                    double x=-w+i*2*w/n,z=.045+j*(h-.10)/3;
                    c.por(x+.015,d,x+2*w/n-.015,d+.022,z,z+(h-.10)/3-.01,w>1?0x657266:0x724532);
                    c.por(x+w/n-.048,d+.022,x+w/n+.048,d+.05,z+.055,z+.074,OURO);
                }
                if(w>1){
                    c.por(-.38,-.21,.38,.2,h+.01,h+.02,0x364344);
                    c.por(-.02,-.29,.02,-.25,h,h+.19,0xA1A396);
                    c.por(-.02,-.26,.02,-.1,h+.16,h+.19,0xA1A396);
                }
            }
            case FOGAO, LAVADORA, GELADEIRA -> {
                c.por(-w,-d,w,d,0,h,LOUCA);
                c.por(-w,d,w,d+.02,h-.15,h-.13,ESCURO);
                if(h>.8) {
                    c.por(-w+.06,d,-w+.095,d+.065,.4,.78,0x625D51);
                    c.por(.06,d,.27,d+.01,.56,.74,0xDEBB87);
                } else {
                    c.por(-.28,d,.28,d+.03,.055,h-.17,0x202329);
                    for(int i=-2;i<=2;i++) c.por(i*.13-.025,d,i*.13+.025,d+.048,h-.091,h-.04,ESCURO);
                    if(h<.5) for(double x:new double[]{-.31,.09}) for(double y:new double[]{-.32,.08})
                        c.por(x,y,x+.22,y+.22,h,h+.019,0x211D1B);
                }
            }
            case ABAJUR -> {
                c.por(-.14,-.14,.14,.14,0,.035,ESCURO);
                c.por(-.018,-.018,.018,.018,0,.86,OURO);
                for(int i=0;i<6;i++){
                    double a=.21-.015*i;
                    c.por(-a,-a,a,a,.68+.045*i,.726+.045*i,0xFFCB76-i*0x030708);
                }
            }
            case PIANO -> {
                c.por(-w,-d,w,.04,0,h,0x301C18);
                c.por(-w,-d,w,.09,h-.05,h+.01,MOGNO);
                c.por(-w,0,w,d,.31,.39,ESCURO);
                for(int i=0;i<28;i++){
                    double x=-.84+.06*i;
                    c.por(x,.04,x+.056,d,.39,.413,LOUCA);
                    if(i%7!=2 && i%7!=6)c.por(x+.041,.04,x+.071,.22,.415,.44,ESCURO);
                }
                for(double x:new double[]{-.85,.77})c.por(x,.2,x+.08,.31,0,.38,MOGNO);
            }
            case PIA -> {
                c.por(-.13,-.14,.13,.13,0,h-.11,LOUCA);
                c.por(-w,-d,w,d,h-.12,h-.085,LOUCA);
                for(double x:new double[]{-w,w-.11})c.por(x,-d,x+.11,d,h-.085,h,LOUCA);
                for(double y:new double[]{-d,d-.08})c.por(-w,y,w,y+.08,h-.085,h,LOUCA);
                c.por(-.13,-.13,.13,.14,h-.085,h-.078,0x6C807F);
                c.por(-.027,-d+.02,.027,-d+.07,h,h+.10,0x777E7D);
                c.por(-.027,-d+.06,.027,-d+.14,h+.07,h+.10,0x777E7D);
            }
            case VASO -> {
                c.por(-.15,-.06,.15,.20,0,.28,LOUCA);
                c.por(-w,-d,w,-.15,.13,h,LOUCA);
                c.por(-w,-.15,w,d-.05,.24,.32,0xD9D3C5);
                c.por(-.16,d-.06,.16,d,.24,.32,LOUCA);
                c.por(-.16,-.07,.16,d-.08,.32,.325,0x687777);
                c.por(-.045,-d+.035,.045,-d+.095,h,h+.012,0x777E7D);
            }
            case BANHEIRA -> {
                c.por(-w,-d,w,d,.05,.20,LOUCA);
                c.por(-w,-d,w,d,.2,.205,0x364E4A);
                for(double x:new double[]{-w,w-.08}) c.por(x,-d,x+.08,d,.20,h,LOUCA);
                for(double y:new double[]{-d,d-.08}) c.por(-w,y,w,y+.08,.20,h,LOUCA);
            }
            default -> { }
        }
    }
}
