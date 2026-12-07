package com.mycompany.scaperuntlp.dao;

import com.mycompany.scaperuntlp.model.*;
import com.mycompany.scaperuntlp.util.ConnectionFactory;
import java.sql.*;
import java.util.EnumMap;

public class JogadorDAO {
    public Perfil entrar(String nome) throws SQLException {
        if (!nome.matches("[\\p{L}\\p{N}][\\p{L}\\p{N} ._-]{0,23}"))
            throw new IllegalArgumentException("Use até 24 caracteres. Comece com uma letra ou número.");
        return ConnectionFactory.transacao(c -> {
            try (var st = c.prepareStatement("INSERT INTO jogadores(nome) VALUES (?) ON CONFLICT(nome) DO NOTHING")) {
                st.setString(1, nome);
                st.executeUpdate();
            }
            return buscar(c, nome);
        });
    }

    static Perfil buscar(Connection c, String nome) throws SQLException {
        String sql = """
            SELECT j.id, j.pontos, u.upgrade_codigo, u.nivel,
                (SELECT COUNT(*) FROM partidas p WHERE p.jogador_id = j.id AND p.resultado='FUGA') AS fugas
            FROM jogadores j LEFT JOIN upgrades_jogador u ON u.jogador_id=j.id
            WHERE j.nome=?
            """;
        try (var st = c.prepareStatement(sql)) {
            st.setString(1, nome);
            try (var rs = st.executeQuery()) {
                if (!rs.next()) throw new SQLException("Jogador ausente.");
                int id = rs.getInt("id"), pontos = rs.getInt("pontos"), fugas = rs.getInt("fugas");
                var niveis = new EnumMap<Melhoria,Integer>(Melhoria.class);
                do {
                    String codigo = rs.getString("upgrade_codigo");
                    if (codigo != null) niveis.put(Melhoria.valueOf(codigo), rs.getInt("nivel"));
                } while (rs.next());
                return new Perfil(id, nome, pontos, fugas, niveis);
            }
        }
    }
}
