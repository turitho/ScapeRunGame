package com.mycompany.scaperuntlp.prototipo;

public class Eixos {

    public double x = 2.5;
    public double y = 2.5;

    public double angulo = 0;

    // Valores base (sem bônus da árvore de habilidades)
    public static final double VELOCIDADE_BASE = 3.0;
    public static final double ROTACAO_BASE = 2.0;

    // Valores atuais (recalculados a cada frame em Sala)
    public double velocidade = VELOCIDADE_BASE;
    public double velocidadeRotacao = ROTACAO_BASE;

    /** 0 = visão normal, até 0.8 = enxerga bem mais longe no escuro. */
    public double luz = 0;

}
