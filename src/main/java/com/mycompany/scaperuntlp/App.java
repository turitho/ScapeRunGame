package com.mycompany.scaperuntlp;

import com.mycompany.scaperuntlp.controller.Navegador;
import javafx.application.Application;
import javafx.stage.Stage;

public class App extends Application {
    @Override public void start(Stage palco) {
        palco.setTitle("Scape Run  •  A última noite");
        palco.setResizable(false);
        new Navegador(palco).menu();
        palco.show();
    }

    public static void main(String[] args) { launch(args); }
}
