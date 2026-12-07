package com.mycompany.scaperuntlp.model;

/**
 * Dimensões em unidades do mapa (1 unidade = altura de uma parede).
 * A câmera fica a 0.64 unidades do piso: mesas e camas precisam ficar abaixo
 * dela, enquanto armários e estantes ficam próximos da altura de uma parede.
 */
public enum TipoObjeto {
    SOFA(.54,2.22,.93), POLTRONA(.58,.94,.93), JANTAR(.39,2.30,1.04),
    CADEIRA(.58,.54,.53), BALCAO(.48,2.45,.78), GELADEIRA(1.01,.86,.83),
    FOGAO(.48,.88,.79), PIANO(.82,1.78,.69), COMODA(.58,1.53,.64),
    ABAJUR(.96,.42,.42), BANHEIRA(.38,1.88,.87), LAVADORA(.55,.86,.8),
    ESCADA(1.06, 1.65, 2.40),
    COFRE(.61,.78,.64),
    CAIXOTE(.46,.94,.94),
    GERADOR(0.65, 1.20, 0.85),
    SAIDA(0.96, 1.40, 0.26),
    MESA(0.32, 0.90, 0.72),
    ESTANTE(0.74, 0.86, 0.40),
    ARMARIO(0.84, 0.92, 0.80),
    CAMA(0.22, 0.91, 1.65);

    private final double altura;
    private final double largura;
    private final double profundidade;

    TipoObjeto(double altura, double largura, double profundidade) {
        this.altura = altura;
        this.largura = largura;
        this.profundidade = profundidade;
    }

    public double getAlturaRelativa() { return altura; }
    public double getLargura() { return largura; }
    public double getProfundidade() { return profundidade; }
}
