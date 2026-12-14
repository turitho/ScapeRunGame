package com.mycompany.scaperuntlp.model;

public class Jogador {

    private double x = 3.5;
    private double y = 3.5;
    private double angulo;
    private double inclinacaoCamera;
    private static final double INCLINACAO_MAXIMA = Math.toRadians(50);

    private double velocidade = 3.0;
    public void aplicarPerfil(Perfil perfil) { velocidade = 3 * (1 + 0.08 * perfil.nivel(Melhoria.PASSO)); }
    public boolean sobCama() { return isEscondido() && armarioAtual.getTipo() == TipoObjeto.CAMA; }

    private ObjetoMapa armarioAtual;
    private double saidaX;
    private double saidaY;
    private double anguloAntesDeEsconder;
    private double inclinacaoAntesDeEsconder;

    public double getX() { return x; }
    public double getY() { return y; }
    public double getAngulo() { return angulo; }
    public double getInclinacaoCamera() { return inclinacaoCamera; }
    public double getVelocidade() { return velocidade; }
    public boolean isEscondido() { return armarioAtual != null; }
    public ObjetoMapa getArmarioAtual() { return armarioAtual; }

    public void mover(double dx, double dy) {
        x += dx;
        y += dy;
    }

    public void posicionar(double novoX, double novoY, double novoAngulo) {
        x = novoX;
        y = novoY;
        angulo = novoAngulo;
        inclinacaoCamera = 0;
    }

    public void girar(double diferenca) {
        angulo += diferenca;
    }

    public void inclinar(double diferenca) {
        inclinacaoCamera = Math.max(-INCLINACAO_MAXIMA,
                Math.min(INCLINACAO_MAXIMA, inclinacaoCamera + diferenca));
    }

    public void entrarNoArmario(ObjetoMapa armario, double xSeguro, double ySeguro) {
        if (isEscondido()) {
            return;
        }
        if (armario.getTipo() != TipoObjeto.CAMA) armario.ocupar();

        saidaX = xSeguro;
        saidaY = ySeguro;
        anguloAntesDeEsconder = angulo;
        inclinacaoAntesDeEsconder = inclinacaoCamera;
        armarioAtual = armario;

        x = armario.getCentroX();
        y = armario.getCentroY();
        angulo = Math.atan2(armario.getFrenteY(), armario.getFrenteX());
        if (sobCama()) angulo = Math.atan2(ySeguro - y, xSeguro - x);
        inclinacaoCamera = 0;
    }

    public void sairDoArmario() {
        if (!isEscondido()) {
            return;
        }
        armarioAtual.desocupar();
        armarioAtual = null;
        x = saidaX;
        y = saidaY;
        angulo = anguloAntesDeEsconder;
        inclinacaoCamera = inclinacaoAntesDeEsconder;
    }

    public double getSaidaX() { return saidaX; }
    public double getSaidaY() { return saidaY; }
}
