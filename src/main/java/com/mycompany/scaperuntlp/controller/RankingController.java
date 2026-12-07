package com.mycompany.scaperuntlp.controller;

import com.mycompany.scaperuntlp.model.Classificacao;
import com.mycompany.scaperuntlp.util.Exportador;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import java.io.IOException;
import java.util.List;

public class RankingController {
    private final Navegador nav;
    private final List<Classificacao> lista;
    @FXML private TableView<Classificacao> tabela;
    @FXML private TableColumn<Classificacao,String> nome, recorde, fugas, partidas;
    @FXML private Button exportar;

    public RankingController(Navegador nav, List<Classificacao> lista) {
        this.nav = nav;
        this.lista = lista;
    }

    @FXML private void initialize() {
        nome.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().nome()));
        recorde.setCellValueFactory(c -> new ReadOnlyStringWrapper("" + c.getValue().recorde()));
        fugas.setCellValueFactory(c -> new ReadOnlyStringWrapper("" + c.getValue().fugas()));
        partidas.setCellValueFactory(c -> new ReadOnlyStringWrapper("" + c.getValue().partidas()));
        tabela.setPlaceholder(new Label("Termine uma partida com o PostgreSQL conectado para entrar no ranking."));
        tabela.getItems().setAll(lista);
        exportar.setDisable(lista.isEmpty());
    }

    @FXML private void exportar() {
        FileChooser salvar = new FileChooser();
        salvar.setTitle("Exportar ranking");
        salvar.setInitialFileName("ranking-scape-run.csv");
        salvar.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV", "*.csv"));
        var arquivo = salvar.showSaveDialog(nav.palco);
        if (arquivo == null) return;
        try {
            Exportador.csv(arquivo.toPath(), lista);
            nav.aviso("Ranking exportado com sucesso.");
        } catch (IOException e) { nav.aviso("Não foi possível gravar o arquivo. Escolha outra pasta."); }
    }
    @FXML private void voltar() { nav.menu(); }
}
