package com.mycompany.scaperuntlp.view;

import java.util.Random;

final class Acabamento {
    static final int[] MADEIRA=new int[512*512], TETO=new int[512*512], LADRILHO=new int[512*512];
    static final int[] PAPEL=new int[256*256], TAPETE=new int[256*256];
    static final byte[] PAPEL_COLUNA=new byte[256*256];
    static {
        Random r=new Random(731);
        for(int y=0;y<512;y++)for(int x=0;x<512;x++){
            int i=y*512+x, faixa=y/32;
            int ru = r.nextInt(12)-6;
            int veios = (int)(5*Math.sin(.86*y+1.8*Math.sin(x*.049+faixa)) + 3*Math.sin(y*.24+x*.01));
            int junta=(x+faixa*79)%256;
            int tom=ru+veios+((faixa*31+junta/230)%19)-9;
            MADEIRA[i]=cor(0x80624B,(y%32<2||junta<2)?-49:tom);
            TETO[i]=cor(0x474441, y%128<6 ? -25:ru);
            LADRILHO[i]=cor(((x/64+y/64)%2==0)?0x897F6E:0x454B49, x%64<3||y%64<3?-37:ru);
            if(x<256 && y<256){
                int u=x%64-32,v=y%64-32;
                int flor=Math.abs(u)+Math.abs(v);
                int mancha=(int)(6*Math.sin(x*.06+y*.02)+4*Math.cos(y*.11-x*.04));
                PAPEL[y*256+x]=ru+mancha-(flor<8||Math.abs(flor-23)<2||x%64<3?19:0);
                PAPEL_COLUNA[x*256+y]=(byte)PAPEL[y*256+x];
                int borda=Math.min(Math.min(x,255-x),Math.min(y,255-y));
                TAPETE[y*256+x]=cor(borda<4||borda>9&&borda<13||flor==23||flor<6?0xAA8354:0x73332D,ru);
            }
        }
    }
    static int cor(int rgb,int delta) {
        int r=Math.max(0,Math.min(255,((rgb>>16)&255)+delta));
        int g=Math.max(0,Math.min(255,((rgb>>8)&255)+delta));
        int b=Math.max(0,Math.min(255,(rgb&255)+delta));
        return 0xff000000|(r<<16)|(g<<8)|b;
    }
}
