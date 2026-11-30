package com.mycompany.scaperuntlp.prototipo;

import com.mycompany.scaperuntlp.controller.JogoController;
import com.mycompany.scaperuntlp.view.JogoView;
import com.mycompany.scaperuntlp.view.MenuView;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;

/** Inicializa o menu e entrega a cena ao jogo quando o usuário inicia. */
public class Sala extends Application {
    private Scene cena;
    private JogoView jogoView;
    private boolean jogoIniciado;

    @Override
    public void start(Stage stage) {
        jogoView = new JogoView();
        MenuView menu = new MenuView(960, 640, this::iniciarJogo, Platform::exit);
        cena = new Scene(menu, 960, 640);

        stage.setTitle("ScapeRun");
        stage.setScene(cena);
        stage.setResizable(false);
        stage.show();
        menu.requestFocus();
    }

    private void iniciarJogo() {
        cena.setRoot(jogoView);
        jogoView.requestFocus();

        // Conecta os controles e inicia o loop somente após clicar em INICIAR.
        if (!jogoIniciado) {
            new JogoController(jogoView).iniciar(cena);
            jogoIniciado = true;
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
