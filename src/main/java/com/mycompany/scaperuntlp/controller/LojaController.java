package com.mycompany.scaperuntlp.controller;

import com.mycompany.scaperuntlp.model.Item;
import com.mycompany.scaperuntlp.view.LinhaCompra;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

public class LojaController {
    private final Navegador nav;
    @FXML private VBox lista;
    @FXML private Label saldo;
    public LojaController(Navegador nav) { this.nav = nav; }

    @FXML private void initialize() {
        var jogo = nav.partida;
        lista.getChildren().clear();
        saldo.setText(jogo.moedas() + " moedas disponíveis   •   Os itens valem só nesta partida.");
        for (Item i : Item.values()) {
            boolean tem = jogo.possui(i);
            lista.getChildren().add(new LinhaCompra(i.nome, i.efeito, tem ? "Adquirido" : i.preco + " moedas",
                    !tem && jogo.moedas() >= i.preco, () -> { jogo.comprar(i); initialize(); }));
        }
    }
    @FXML private void voltar() { nav.voltarAoJogo(); }
}
