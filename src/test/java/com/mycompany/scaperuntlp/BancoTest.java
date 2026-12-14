package com.mycompany.scaperuntlp;

import com.mycompany.scaperuntlp.dao.*;
import com.mycompany.scaperuntlp.model.*;
import com.mycompany.scaperuntlp.util.ConnectionFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import static org.junit.jupiter.api.Assertions.*;
import java.util.UUID;

/** Use apenas um banco de testes vazio e separado do banco de jogo. */
@EnabledIfEnvironmentVariable(named="SCAPERUN_TESTAR_BANCO", matches="sim")
class BancoTest {
    @Test void gravaBuscaCompraERanking() throws Exception {
        ConnectionFactory.preparar();
        ConnectionFactory.preparar();
        String nome = "Teste" + UUID.randomUUID().toString().substring(0,8);
        var jogadores = new JogadorDAO();
        var partidas = new PartidaDAO();
        Perfil perfil = jogadores.entrar(nome);
        assertEquals(perfil, jogadores.entrar(nome));
        var resultado = new Resultado(UUID.randomUUID(), Resultado.Fim.FUGA, 1450, 15, 3, 3, 108, 1);
        partidas.salvar(perfil, resultado);
        perfil = partidas.salvar(perfil, resultado);
        assertEquals(15, perfil.pontos());
        assertEquals(1, perfil.vitorias());
        var upgrades = new UpgradeDAO();
        Perfil compra = upgrades.comprar(perfil, Melhoria.PASSO);
        assertEquals(12, compra.pontos());
        assertEquals(compra, upgrades.comprar(perfil, Melhoria.PASSO));
        assertEquals(compra, jogadores.entrar(nome));
        assertEquals(1, compra.nivel(Melhoria.PASSO));
        var segunda = upgrades.comprar(compra, Melhoria.PASSO);
        assertEquals(6,segunda.pontos());
        assertEquals(segunda,upgrades.comprar(segunda,Melhoria.PASSO));
        assertTrue(partidas.ranking().contains(new Classificacao(nome,1450,1,1)));
    }
}
