package com.mycompany.scaperuntlp.prototipo;

import com.mycompany.scaperuntlp.controller.JogoController;
import com.mycompany.scaperuntlp.view.JogoView;
import com.mycompany.scaperuntlp.view.MenuView;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.application.Application;

/** Ponto de entrada: menu principal e, depois, partida 3D MVC. */
public class Sala extends Application {
    @Override
    public void start(Stage stage) {
        MenuView menu = new MenuView(960, 640, () -> iniciarJogo(stage), stage::close);
        Scene cenaMenu = new Scene(menu, 960, 640);
        stage.setTitle("ScapeRun - Protótipo 3D");
        stage.setScene(cenaMenu);
        stage.setResizable(false);
        stage.show();
        menu.requestFocus();
    }

    private void iniciarJogo(Stage stage) {
        JogoView view = new JogoView();
        Scene cenaJogo = new Scene(view, 960, 640);
        JogoController controller = new JogoController(view);
        stage.setScene(cenaJogo);
        view.requestFocus();
        controller.iniciar(cenaJogo);
    }

    public static void main(String[] args) {
        launch(args);
    }
}