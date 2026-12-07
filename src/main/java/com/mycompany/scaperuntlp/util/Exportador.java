package com.mycompany.scaperuntlp.util;

import com.mycompany.scaperuntlp.model.Classificacao;
import java.io.IOException;
import java.nio.file.*;
import java.util.List;

public final class Exportador {
    private Exportador() {}

    public static void csv(Path arquivo, List<Classificacao> lista) throws IOException {
        try (var out = Files.newBufferedWriter(arquivo)) {
            out.write("\uFEFFPosição;Jogador;Recorde;Fugas;Partidas\r\n");
            int pos = 1;
            for (var jogador : lista) {
                String nome = jogador.nome().replace("\"", "\"\"");
                if (nome.matches("^[=+@-].*")) nome = "'" + nome;
                out.write(pos++ + ";\"" + nome + "\";" + jogador.recorde() + ";"
                        + jogador.fugas() + ";" + jogador.partidas() + "\r\n");
            }
        }
    }
}
