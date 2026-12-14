package com.mycompany.scaperuntlp.dao;

import com.mycompany.scaperuntlp.model.*;
import com.mycompany.scaperuntlp.util.ConnectionFactory;
import java.sql.SQLException;

public class UpgradeDAO {
    public Perfil comprar(Perfil jogador, Melhoria melhoria) throws SQLException {
        return ConnectionFactory.transacao(c -> {
            try (var trava = c.prepareStatement("SELECT id FROM jogadores WHERE id=? FOR UPDATE")) {
                trava.setInt(1, jogador.id());
                try (var rs = trava.executeQuery()) {
                    if (!rs.next()) throw new SQLException("Jogador ausente.");
                }
            }
            Perfil atual = JogadorDAO.buscar(c, jogador.nome());
            int nivel = atual.nivel(melhoria);
            int custo = melhoria.custo(nivel);
            if (nivel != jogador.nivel(melhoria) || nivel >= Melhoria.MAXIMO || atual.pontos() < custo)
                return atual;
            try (var st = c.prepareStatement("UPDATE jogadores SET pontos=pontos-? WHERE id=?")) {
                st.setInt(1, custo);
                st.setInt(2, atual.id());
                st.executeUpdate();
            }
            try (var st = c.prepareStatement("""
                    INSERT INTO upgrades_jogador(jogador_id,upgrade_codigo,nivel) VALUES(?,?,?)
                    ON CONFLICT (jogador_id,upgrade_codigo) DO UPDATE SET nivel=EXCLUDED.nivel
                    """)) {
                st.setInt(1, atual.id());
                st.setString(2, melhoria.name());
                st.setInt(3, nivel + 1);
                st.executeUpdate();
            }
            return JogadorDAO.buscar(c, jogador.nome());
        });
    }
}
