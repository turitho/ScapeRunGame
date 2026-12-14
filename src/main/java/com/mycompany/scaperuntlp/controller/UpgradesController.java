package com.mycompany.scaperuntlp.controller;

import com.mycompany.scaperuntlp.model.*;
import com.mycompany.scaperuntlp.view.LinhaCompra;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import java.sql.SQLException;

public class UpgradesController {
    private final Navegador nav;
    private final Resultado resultado;
    @FXML private VBox lista;
    @FXML private Label titulo, resumo, saldo;

    public UpgradesController(Navegador nav, Resultado resultado) {
        this.nav = nav;
        this.resultado = resultado;
    }

    @FXML private void initialize() {
        var p = nav.perfil;
        if (resultado != null) {
            titulo.setText(resultado.fim().titulo);
            resumo.setText(String.format("%d de 3 geradores   •   %d s   •   %d de placar   •   +%d pontos de melhoria",
                    resultado.geradores(), resultado.segundos(), resultado.placar(), resultado.pontos()));
        }
        saldo.setText(p.nome() + "    /    " + p.pontos() + " pontos    /    Dificuldade " + p.dificuldade()
                + (p.id() == 0 ? "    /    Treino sem salvar" : "    /    Progresso salvo"));
        lista.getChildren().clear();
        for (Melhoria m : Melhoria.values()) {
            int n = p.nivel(m), custo = m.custo(n);
            boolean max = n == Melhoria.MAXIMO;
            lista.getChildren().add(new LinhaCompra(m.titulo + "    " + n + "/3", m.efeito,
                    max ? "Máximo" : custo + " pontos", !max && p.pontos() >= custo, () -> comprar(m)));
        }
    }

    private void comprar(Melhoria melhoria) {
        try { nav.comprar(melhoria); initialize(); }
        catch (SQLException ex) { nav.aviso(nav.mensagemBanco(ex)); }
    }

    @FXML private void menu() { nav.menu(); }
    @FXML private void jogar() { nav.jogar(); }
}
