package com.mycompany.scaperuntlp.dao;

import com.mycompany.scaperuntlp.model.*;
import com.mycompany.scaperuntlp.util.ConnectionFactory;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class PartidaDAO {
    public Perfil salvar(Perfil jogador, Resultado r) throws SQLException {
        return ConnectionFactory.transacao(c -> {
            String sql = """
                INSERT INTO partidas(id,jogador_id,resultado,pontuacao,pontos_ganhos,moedas,
                    geradores,duracao_segundos,dificuldade)
                VALUES (?,?,?,?,?,?,?,?,?) ON CONFLICT (id) DO NOTHING
                """;
            try (var st = c.prepareStatement(sql)) {
                st.setObject(1, r.id());
                st.setInt(2, jogador.id());
                st.setString(3, r.fim().name());
                st.setInt(4, r.placar());
                st.setInt(5, r.pontos());
                st.setInt(6, r.moedas());
                st.setInt(7, r.geradores());
                st.setInt(8, r.segundos());
                st.setInt(9, r.dificuldade());
                // A mesma partida pode ser reenviada após uma falha de conexão.
                if (st.executeUpdate() == 1) {
                    try (var saldo = c.prepareStatement("UPDATE jogadores SET pontos=pontos+? WHERE id=?")) {
                        saldo.setInt(1, r.pontos());
                        saldo.setInt(2, jogador.id());
                        saldo.executeUpdate();
                    }
                }
            }
            return JogadorDAO.buscar(c, jogador.nome());
        });
    }

    public List<Classificacao> ranking() throws SQLException {
        String sql = """
            SELECT j.nome, MAX(p.pontuacao) AS recorde,
                COUNT(*) FILTER (WHERE p.resultado='FUGA') AS fugas, COUNT(*) AS total
            FROM partidas p JOIN jogadores j ON p.jogador_id=j.id
            GROUP BY j.id, j.nome ORDER BY recorde DESC, fugas DESC, j.nome LIMIT 10
            """;
        List<Classificacao> lista = new ArrayList<>();
        try (var c = ConnectionFactory.abrir(); var st = c.prepareStatement(sql); var rs = st.executeQuery()) {
            while (rs.next()) lista.add(new Classificacao(rs.getString(1), rs.getInt(2), rs.getInt(3), rs.getInt(4)));
        }
        return lista;
    }
}
