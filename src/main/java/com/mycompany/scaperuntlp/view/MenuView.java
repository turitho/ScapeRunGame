package com.mycompany.scaperuntlp.view;

import javafx.animation.AnimationTimer;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

import java.util.Random;

/**
 * Menu inicial do jogo: Iniciar (ou Continuar), Controles, Créditos e Sair.
 * Usa o mesmo tema de terror da árvore de habilidades.
 */
public class MenuView extends StackPane {

    // ------------------------------------------------------------------
    // Conteúdo editável
    // ------------------------------------------------------------------

    /** Linhas da tela de controles: {tecla, descrição}. */
    private static final String[][] CONTROLES = {
        {"W", "Andar para frente"},
        {"S", "Andar para trás"},
        {"←   →", "Girar a câmera"},
        {"SHIFT", "Correr (precisa da habilidade Corrida)"},
        {"TAB", "Abrir / fechar a árvore de habilidades"},
        {"CLIQUE", "Evoluir uma habilidade (na árvore)"},
        {"R", "Resetar habilidades (na árvore)"},
        {"ESC", "Voltar ao menu"},
    };

    /** Créditos: {título da seção, linha1, linha2, ...}. EDITE com os nomes da equipe. */
    private static final String[][] CREDITOS = {
        {"JOGO", "ScapeRun — Protótipo 3D"},
        {"DESENVOLVIMENTO", "Nome do integrante 1", "Nome do integrante 2", "Nome do integrante 3"},
        {"TECNOLOGIA", "Java 11  •  JavaFX 13  •  PostgreSQL"},
    };

    // ------------------------------------------------------------------
    // Estilos
    // ------------------------------------------------------------------

    private static final Color OURO = Color.rgb(222, 184, 80);
    private static final Color SANGUE = Color.rgb(190, 30, 40);

    private static final String SEM_FOCO =
            "-fx-focus-color: transparent; -fx-faint-focus-color: transparent;";

    private static final String BOTAO =
            "-fx-background-color: linear-gradient(#2c1116, #120709);"
            + "-fx-text-fill: #e8dccb; -fx-font-family: 'Serif'; -fx-font-size: 20px;"
            + "-fx-font-weight: bold; -fx-border-color: rgba(222,184,80,0.55);"
            + "-fx-border-width: 2; -fx-background-radius: 8; -fx-border-radius: 8;"
            + "-fx-cursor: hand;" + SEM_FOCO;

    private static final String BOTAO_HOVER =
            "-fx-background-color: linear-gradient(#5a1f28, #2a0e13);"
            + "-fx-text-fill: white; -fx-font-family: 'Serif'; -fx-font-size: 20px;"
            + "-fx-font-weight: bold; -fx-border-color: #deb850;"
            + "-fx-border-width: 2; -fx-background-radius: 8; -fx-border-radius: 8;"
            + "-fx-cursor: hand;" + SEM_FOCO;

    private static final String PAINEL =
            "-fx-background-color: rgba(14,11,14,0.94);"
            + "-fx-border-color: rgba(222,184,80,0.55); -fx-border-width: 2;"
            + "-fx-border-radius: 12; -fx-background-radius: 12;";

    private static final String TECLA =
            "-fx-background-color: linear-gradient(#3a3a44, #1e1e26);"
            + "-fx-text-fill: white; -fx-font-family: 'Monospaced'; -fx-font-weight: bold;"
            + "-fx-font-size: 14px; -fx-padding: 6 12 6 12; -fx-alignment: center;"
            + "-fx-border-color: #deb850; -fx-border-radius: 5; -fx-background-radius: 5;";

    // ------------------------------------------------------------------
    // Estado
    // ------------------------------------------------------------------

    private final Canvas fundo;
    private final VBox menuPrincipal;
    private final VBox painelControles;
    private final VBox painelCreditos;
    private final Button botaoIniciar;

    private final AnimationTimer animacao;
    private double tempo = 0;

    private static final int N_POEIRA = 55;
    private final double[] poeiraX = new double[N_POEIRA];
    private final double[] poeiraY = new double[N_POEIRA];
    private final double[] poeiraV = new double[N_POEIRA];
    private final double[] poeiraR = new double[N_POEIRA];

    public MenuView(double largura, double altura, Runnable aoIniciar, Runnable aoSair) {
        setPrefSize(largura, altura);
        setStyle("-fx-background-color: black;");

        fundo = new Canvas(largura, altura);
        fundo.setMouseTransparent(true);

        Random rnd = new Random(11);
        for (int i = 0; i < N_POEIRA; i++) {
            poeiraX[i] = rnd.nextDouble() * largura;
            poeiraY[i] = rnd.nextDouble() * altura;
            poeiraV[i] = 5 + rnd.nextDouble() * 14;
            poeiraR[i] = 0.8 + rnd.nextDouble() * 1.8;
        }

        // ---- Painéis (criados PRIMEIRO, pois os botões do menu os usam) ----
        painelControles = criarPainel("CONTROLES", montarControles());
        painelCreditos = criarPainel("CRÉDITOS", montarCreditos());
        painelControles.setVisible(false);
        painelCreditos.setVisible(false);

        // ---- Menu principal ----
        botaoIniciar = criarBotao("INICIAR JOGO", aoIniciar);
        Button botaoControles = criarBotao("CONTROLES", () -> mostrar(painelControles));
        Button botaoCreditos = criarBotao("CRÉDITOS", () -> mostrar(painelCreditos));
        Button botaoSair = criarBotao("SAIR", aoSair);

        menuPrincipal = new VBox(14, botaoIniciar, botaoControles, botaoCreditos, botaoSair);
        menuPrincipal.setAlignment(Pos.TOP_CENTER);
        menuPrincipal.setPadding(new Insets(270, 0, 0, 0));
        menuPrincipal.setPickOnBounds(false);

        getChildren().addAll(fundo, menuPrincipal, painelControles, painelCreditos);

        // ESC volta do painel para o menu
        setFocusTraversable(true);
        setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ESCAPE && !menuPrincipal.isVisible()) {
                mostrarMenuPrincipal();
                e.consume();
            }
        });

        // Animação só roda enquanto o menu está dentro de uma cena
        animacao = new AnimationTimer() {
            private long inicio = 0;

            @Override
            public void handle(long agora) {
                if (inicio == 0) {
                    inicio = agora;
                }
                tempo = (agora - inicio) / 1_000_000_000.0;
                desenharFundo();
            }
        };
        sceneProperty().addListener((obs, antiga, nova) -> {
            if (nova != null) {
                animacao.start();
            } else {
                animacao.stop();
            }
        });
    }

    // ------------------------------------------------------------------
    // API pública
    // ------------------------------------------------------------------

    /** Troca o texto do primeiro botão: "CONTINUAR" se já há um jogo em andamento. */
    public void setJogoEmAndamento(boolean emAndamento) {
        botaoIniciar.setText(emAndamento ? "CONTINUAR" : "INICIAR JOGO");
    }

    public void mostrarMenuPrincipal() {
        mostrar(null);
    }

    // ------------------------------------------------------------------
    // Construção dos componentes
    // ------------------------------------------------------------------

    private void mostrar(VBox painel) {
        menuPrincipal.setVisible(painel == null);
        painelControles.setVisible(painel == painelControles);
        painelCreditos.setVisible(painel == painelCreditos);
        requestFocus();
    }

    private Button criarBotao(String texto, Runnable acao) {
        Button b = new Button(texto);
        b.setPrefSize(300, 52);
        b.setStyle(BOTAO);
        b.setOnMouseEntered(e -> {
            b.setStyle(BOTAO_HOVER);
            b.setEffect(new DropShadow(18, SANGUE));
        });
        b.setOnMouseExited(e -> {
            b.setStyle(BOTAO);
            b.setEffect(null);
        });
        b.setOnAction(e -> acao.run());
        return b;
    }

    private VBox criarPainel(String titulo, Node conteudo) {
        Label t = new Label(titulo);
        t.setStyle("-fx-text-fill: #f0e1cd; -fx-font-family: 'Serif';"
                + "-fx-font-size: 30px; -fx-font-weight: bold;");
        t.setEffect(new DropShadow(16, SANGUE));

        Region divisoria = new Region();
        divisoria.setPrefHeight(2);
        divisoria.setMaxWidth(260);
        divisoria.setStyle("-fx-background-color: rgba(222,184,80,0.6);");

        Button voltar = criarBotao("VOLTAR", this::mostrarMenuPrincipal);
        voltar.setPrefSize(200, 44);

        VBox p = new VBox(18, t, divisoria, conteudo, voltar);
        p.setAlignment(Pos.TOP_CENTER);
        p.setPadding(new Insets(28, 36, 28, 36));
        p.setStyle(PAINEL);
        p.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        return p;
    }

    private Node montarControles() {
        GridPane g = new GridPane();
        g.setHgap(22);
        g.setVgap(10);
        g.setAlignment(Pos.CENTER);

        for (int i = 0; i < CONTROLES.length; i++) {
            Label tecla = new Label(CONTROLES[i][0]);
            tecla.setStyle(TECLA);
            tecla.setMinWidth(96);
            tecla.setAlignment(Pos.CENTER);

            Label desc = new Label(CONTROLES[i][1]);
            desc.setStyle("-fx-text-fill: #cfc3b4; -fx-font-family: 'Serif'; -fx-font-size: 16px;");

            g.add(tecla, 0, i);
            g.add(desc, 1, i);
        }
        return g;
    }

    private Node montarCreditos() {
        VBox v = new VBox(14);
        v.setAlignment(Pos.CENTER);
        v.setMinWidth(380);

        for (String[] secao : CREDITOS) {
            Label titulo = new Label(secao[0]);
            titulo.setStyle("-fx-text-fill: #deb850; -fx-font-family: 'Serif';"
                    + "-fx-font-size: 15px; -fx-font-weight: bold;");
            v.getChildren().add(titulo);

            for (int i = 1; i < secao.length; i++) {
                Label linha = new Label(secao[i]);
                linha.setStyle("-fx-text-fill: #e8dccb; -fx-font-family: 'Serif'; -fx-font-size: 17px;");
                v.getChildren().add(linha);
            }
        }
        return v;
    }

    // ------------------------------------------------------------------
    // Fundo animado
    // ------------------------------------------------------------------

    private void desenharFundo() {
        GraphicsContext gc = fundo.getGraphicsContext2D();
        double w = fundo.getWidth();
        double h = fundo.getHeight();
        double vx = w / 2;
        double vy = h * 0.40; // ponto de fuga do corredor

        gc.setEffect(null);

        // Base escura
        gc.setFill(new RadialGradient(0, 0, vx, vy, Math.max(w, h) * 0.8,
                false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(42, 12, 16)),
                new Stop(1, Color.rgb(4, 3, 6))));
        gc.fillRect(0, 0, w, h);

        // Corredor em perspectiva (combina com o raycaster)
        gc.setLineWidth(1.2);
        for (int i = -7; i <= 7; i++) {
            gc.setStroke(Color.rgb(222, 184, 80, 0.07));
            gc.strokeLine(vx, vy, vx + i * 140, h);
            gc.strokeLine(vx, vy, vx + i * 140, 0);
        }
        for (int i = 1; i <= 7; i++) {
            double f = Math.pow(i / 7.0, 2.0);     // molduras mais próximas = maiores
            double mw = w * 1.1 * f;
            double mh = h * 0.95 * f;
            gc.setStroke(Color.rgb(222, 184, 80, 0.05 + 0.10 * f));
            gc.strokeRect(vx - mw / 2, vy - mh / 2, mw, mh);
        }

        // Poeira
        for (int i = 0; i < N_POEIRA; i++) {
            double py = ((poeiraY[i] - tempo * poeiraV[i]) % h + h) % h;
            double px = poeiraX[i] + Math.sin(tempo * 0.6 + i) * 8;
            double brilho = 0.15 + 0.15 * Math.sin(tempo * 1.3 + i * 1.7);
            gc.setFill(Color.rgb(230, 200, 170, Math.max(0.05, brilho)));
            gc.fillOval(px, py, poeiraR[i], poeiraR[i]);
        }

        // Vinheta que respira
        double pulso = 0.80 + 0.06 * Math.sin(tempo * 1.1);
        gc.setFill(new RadialGradient(0, 0, w / 2, h / 2, Math.max(w, h) * 0.72,
                false, CycleMethod.NO_CYCLE,
                new Stop(0.40, Color.rgb(0, 0, 0, 0)),
                new Stop(1, Color.rgb(0, 0, 0, pulso))));
        gc.fillRect(0, 0, w, h);

        // Título com "falha de luz" ocasional
        boolean falha = Math.sin(tempo * 23) * Math.sin(tempo * 7.3) > 0.92;
        double alfa = falha ? 0.35 : 1.0;

        gc.setTextAlign(TextAlignment.CENTER);
        gc.setEffect(new DropShadow(falha ? 6 : 34, SANGUE));
        gc.setFill(Color.rgb(240, 225, 205, alfa));
        gc.setFont(Font.font("Serif", FontWeight.BOLD, 84));
        gc.fillText("SCAPERUN", w / 2, 150);
        gc.setEffect(null);

        gc.setFill(Color.rgb(170, 150, 135));
        gc.setFont(Font.font("Serif", FontWeight.BOLD, 18));
        gc.fillText("P R O T Ó T I P O   3 D", w / 2, 188);

        // Divisória
        gc.setStroke(Color.rgb(222, 184, 80, 0.6));
        gc.setLineWidth(1);
        gc.strokeLine(w / 2 - 200, 206, w / 2 - 12, 206);
        gc.strokeLine(w / 2 + 12, 206, w / 2 + 200, 206);
        gc.setFill(OURO);
        gc.fillPolygon(new double[]{w / 2, w / 2 + 6, w / 2, w / 2 - 6},
                new double[]{200, 206, 212, 206}, 4);

        // Rodapé
        gc.setFill(Color.rgb(110, 102, 96));
        gc.setFont(Font.font("Serif", 12));
        gc.setTextAlign(TextAlignment.RIGHT);
        gc.fillText("v1.0", w - 20, h - 16);
    }
}
