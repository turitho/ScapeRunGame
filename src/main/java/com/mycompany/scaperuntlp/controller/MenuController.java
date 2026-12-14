package com.mycompany.scaperuntlp.controller;

import com.mycompany.scaperuntlp.dao.PartidaDAO;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import java.sql.SQLException;

public class MenuController {
    private final Navegador nav;
    @FXML private TextField nome;
    @FXML private Label erro;
    @FXML private CheckBox treino;

    public MenuController(Navegador nav) { this.nav = nav; }

    @FXML private void initialize() {
        if (nome != null && nav.perfil != null) {
            nome.setText(nav.perfil.nome());
            treino.setSelected(nav.perfil.id() == 0);
        }
    }

    private boolean selecionar() {
        try {
            nav.entrar(nome.getText().strip(), treino.isSelected());
            return true;
        } catch (SQLException e) {
            erro.setText(nav.mensagemBanco(e));
        } catch (IllegalArgumentException e) {
            erro.setText(e.getMessage());
        }
        return false;
    }

    @FXML private void jogar() { if (selecionar()) nav.jogar(); }
    @FXML private void upgrades() { if (selecionar()) nav.upgrades(null); }
    @FXML private void ranking() {
        try {
            nav.conectar();
            nav.tela("Ranking", new RankingController(nav, new PartidaDAO().ranking()));
        } catch (SQLException e) { erro.setText(nav.mensagemBanco(e)); }
    }
    @FXML private void creditos() { nav.tela("Creditos", this); }
    @FXML private void controles() { nav.tela("Controles", this); }
    @FXML private void voltar() { nav.menu(); }
    @FXML private void sair() { nav.palco.close(); }
}
