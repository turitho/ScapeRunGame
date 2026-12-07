package com.mycompany.scaperuntlp.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;

public class FalhaController {
    private final Navegador nav;
    private final String motivo;
    @FXML private Label detalhe;
    public FalhaController(Navegador nav, String motivo) { this.nav = nav; this.motivo = motivo; }
    @FXML private void initialize() { detalhe.setText(motivo); }
    @FXML private void repetir() { nav.concluir(nav.partida.resultado().fim()); }
    @FXML private void descartar() { nav.menu(); }
}
