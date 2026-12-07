package com.mycompany.scaperuntlp.controller;

import com.mycompany.scaperuntlp.model.GameState;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

public class InventarioController {
    private final GameState partida;
    @FXML private ListView<String> itens;
    @FXML private Label saldo;
    public InventarioController(GameState partida) { this.partida = partida; }
    @FXML private void initialize() {
        saldo.setText("Fusíveis disponíveis: " + partida.fusiveis() + "     •     Moedas: " + partida.moedas());
        itens.getItems().addAll(partida.inventario());
        itens.setPlaceholder(new Label("Examine as mesas e visite a loja."));
    }
    @FXML private void fechar() { ((Stage) itens.getScene().getWindow()).close(); }
}
