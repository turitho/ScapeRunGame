package com.mycompany.scaperuntlp.controller;

import com.mycompany.scaperuntlp.App;
import com.mycompany.scaperuntlp.model.*;
import com.mycompany.scaperuntlp.dao.*;
import com.mycompany.scaperuntlp.util.ConnectionFactory;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.stage.*;
import java.io.IOException;
import java.sql.SQLException;
import java.util.*;

public final class Navegador {
    final Stage palco;
    Perfil perfil;
    boolean hudAmpliado;
    double volume=75;
    boolean mudo;
    GameState partida;
    private JogoController jogo;
    private BossController boss;
    private boolean preparado;
    private final Map<String, Perfil> treino = new HashMap<>();

    public Navegador(Stage palco) {
        this.palco = palco;
        palco.setOnCloseRequest(e -> {
            if (partida != null && (partida.resultado() == null || !salvo)) {
                e.consume();
                if (boss != null) boss.desistir();
                else if (jogo != null) jogo.pausar();
                else aviso("O resultado ainda não foi salvo. Tente novamente ou descarte na tela de resultado.");
            }
        });
    }

    private Scene carregar(String nome, Object controle, int largura, int altura) {
        var loader = new FXMLLoader(App.class.getResource(nome + ".fxml"));
        loader.setControllerFactory(tipo -> tipo.cast(controle));
        try {
            Parent raiz = loader.load();
            var cena = new Scene(raiz, largura, altura);
            cena.getStylesheets().add(App.class.getResource("tema.css").toExternalForm());
            return cena;
        } catch (IOException ex) {
            throw new IllegalStateException("Falha ao carregar " + nome, ex);
        }
    }

    void tela(String nome, Object controle) {
        palco.setScene(carregar(nome, controle, 960, 640));
    }

    public void menu() {
        partida = null;
        jogo = null;
        boss = null;
        tela("Menu", new MenuController(this));
    }

    void conectar() throws SQLException {
        if (!preparado) {
            ConnectionFactory.preparar();
            preparado = true;
        }
    }

    void entrar(String nome, boolean local) throws SQLException {
        if (!nome.matches("[\\p{L}\\p{N}][\\p{L}\\p{N} ._-]{0,23}"))
            throw new IllegalArgumentException("Digite um nome de 1 a 24 caracteres, começando por letra ou número.");
        if (local) perfil = treino.computeIfAbsent(nome, n -> new Perfil(0, n, 0, 0, Map.of()));
        else {
            conectar();
            perfil = new JogadorDAO().entrar(nome);
        }
    }

    void jogar() {
        salvo = false;
        partida = new GameState(perfil);
        jogo = new JogoController(this);
        tela("Gameplay", jogo);
        jogo.iniciar(palco.getScene());
    }

    void inventario() {
        var janela = new Stage();
        janela.initOwner(palco);
        janela.initModality(Modality.WINDOW_MODAL);
        janela.setResizable(false);
        janela.setTitle("Scape Run  •  Inventário");
        janela.setScene(carregar("Inventario", new InventarioController(partida), 490, 480));
        janela.setOnHidden(e -> Platform.runLater(jogo::retomar));
        janela.show();
    }

    void loja() { tela("Loja", new LojaController(this)); }
    void voltarAoJogo() { jogo.retomar(); }

    void desafio() {
        if (!partida.noFinal() || partida.geradores() != 3) return;
        jogo.encerrar();
        jogo = null;
        boss = new BossController(this);
        tela("Boss", boss);
        boss.iniciar();
    }

    private boolean salvo;
    void concluir(Resultado.Fim fim) {
        if (jogo != null) jogo.encerrar();
        jogo = null;
        boss = null;
        Resultado r = partida.terminar(fim);
        try {
            if (!salvo) {
                if (perfil.id() != 0) perfil = new PartidaDAO().salvar(perfil, r);
                else {
                    perfil = new Perfil(0, perfil.nome(), perfil.pontos() + r.pontos(),
                            perfil.vitorias() + (r.fim() == Resultado.Fim.FUGA ? 1 : 0), perfil.niveis());
                    treino.put(perfil.nome(), perfil);
                }
                salvo = true;
            }
            upgrades(r);
        } catch (SQLException ex) {
            tela("Falha", new FalhaController(this, mensagemBanco(ex)));
        }
    }

    void upgrades(Resultado resultado) {
        tela("Upgrades", new UpgradesController(this, resultado));
    }

    void comprar(Melhoria m) throws SQLException {
        if (perfil.id() != 0) perfil = new UpgradeDAO().comprar(perfil, m);
        else {
            int nivel = perfil.nivel(m);
            if (nivel >= Melhoria.MAXIMO || perfil.pontos() < m.custo(nivel)) return;
            var niveis = new EnumMap<Melhoria,Integer>(Melhoria.class);
            niveis.putAll(perfil.niveis());
            niveis.put(m, nivel + 1);
            perfil = new Perfil(0, perfil.nome(), perfil.pontos()-m.custo(nivel), perfil.vitorias(), niveis);
            treino.put(perfil.nome(), perfil);
        }
    }

    String mensagemBanco(SQLException e) {
        preparado = false;
        String codigo = Objects.toString(e.getSQLState(), "");
        if (codigo.startsWith("28")) return "Verifique usuário e senha no banco.properties.";
        if (codigo.equals("3D000") || codigo.equals("42501")) return "Confira o usuário e as permissões. Veja a instalação do banco no README.";
        if (codigo.startsWith("08")) return "Confira o PostgreSQL, a porta e o arquivo banco.properties.";
        return "Falha no PostgreSQL (" + codigo + "). Confira o banco e as permissões.";
    }

    void aviso(String texto) {
        Alert alerta = new Alert(Alert.AlertType.INFORMATION, texto, ButtonType.OK);
        alerta.initOwner(palco);
        alerta.setHeaderText(null);
        alerta.showAndWait();
    }
}
