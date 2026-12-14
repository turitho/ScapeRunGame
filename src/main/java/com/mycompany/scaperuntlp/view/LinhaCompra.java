package com.mycompany.scaperuntlp.view;

import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

public class LinhaCompra extends HBox {
    public LinhaCompra(String titulo, String detalhe, String preco, boolean disponivel, Runnable comprar) {
        Label nome = new Label(titulo);
        nome.getStyleClass().add("item");
        VBox texto = new VBox(5, nome, new Label(detalhe));
        HBox.setHgrow(texto, Priority.ALWAYS);
        Button botao = new Button(preco);
        botao.setPrefWidth(160);
        botao.setDisable(!disponivel);
        botao.setOnAction(ev -> comprar.run());
        setAlignment(Pos.CENTER_LEFT);
        getStyleClass().add("linha");
        getChildren().addAll(texto, botao);
    }
}
