package com.mycompany.scaperuntlp.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.util.Properties;

public final class ConnectionFactory {
    private ConnectionFactory() {}

    private record Config(String url, Properties credenciais) {}

    private static Config configuracao() throws SQLException {
        Properties dados = new Properties();
        Path arquivo = Path.of("banco.properties");
        if (Files.exists(arquivo)) {
            try (var leitor = Files.newBufferedReader(arquivo, StandardCharsets.UTF_8)) {
                dados.load(leitor);
            } catch (IOException | IllegalArgumentException ex) {
                throw new SQLException("Erro ao ler banco.properties.", ex);
            }
        }
        var env = System.getenv();
        String url = env.getOrDefault("SCAPERUN_URL", dados.getProperty("url", "jdbc:postgresql://localhost:5432/scaperun"));
        Properties p = new Properties();
        p.setProperty("user", env.getOrDefault("SCAPERUN_USUARIO", dados.getProperty("usuario", "postgres")));
        p.setProperty("password", env.getOrDefault("SCAPERUN_SENHA", dados.getProperty("senha", "")));
        p.setProperty("connectTimeout", "4");
        p.setProperty("socketTimeout", "8");
        return new Config(url, p);
    }

    public static Connection abrir() throws SQLException {
        var config = configuracao();
        return DriverManager.getConnection(config.url(), config.credenciais());
    }

    private static Connection abrirParaInstalacao() throws SQLException {
        var config = configuracao();
        try {
            return DriverManager.getConnection(config.url(), config.credenciais());
        } catch (SQLException ex) {
            int parametros = config.url().indexOf('?');
            String base = parametros < 0 ? config.url() : config.url().substring(0, parametros);
            if (!"3D000".equals(ex.getSQLState()) || !base.endsWith("/scaperun")) throw ex;
            String manutencao = base.substring(0, base.lastIndexOf('/') + 1) + "postgres"
                    + (parametros < 0 ? "" : config.url().substring(parametros));
            try (var c = DriverManager.getConnection(manutencao, config.credenciais());
                 var sql = c.createStatement()) {
                sql.executeUpdate("CREATE DATABASE scaperun");
            } catch (SQLException criar) {

                if (!"42P04".equals(criar.getSQLState()) && !"23505".equals(criar.getSQLState())) throw criar;
            }
            return DriverManager.getConnection(config.url(), config.credenciais());
        }
    }

    public static void preparar() throws SQLException {
        try (var arquivo = ConnectionFactory.class.getResourceAsStream("/criar_banco.sql");
             var c = abrirParaInstalacao(); var comando = c.createStatement()) {
            if (arquivo == null) throw new SQLException("criar_banco.sql ausente.");
            c.setAutoCommit(false);
            comando.execute("SELECT pg_advisory_xact_lock(71634209)");
            String script = new String(arquivo.readAllBytes(), StandardCharsets.UTF_8).stripLeading();
            String criarBanco = "CREATE DATABASE scaperun;";
            if (script.startsWith(criarBanco)) script = script.substring(criarBanco.length());
            for (String trecho : script.split(";")) {
                String sql = trecho.strip();
                if (sql.isEmpty()) continue;
                var ponto = c.setSavepoint();
                try {
                    comando.execute(sql);
                } catch (SQLException ex) {
                    if (!"42P07".equals(ex.getSQLState())) throw ex;
                    c.rollback(ponto);
                }
                c.releaseSavepoint(ponto);
            }
            c.commit();
        } catch (IOException ex) {
            throw new SQLException("Erro ao ler criar_banco.sql.", ex);
        }
    }

    @FunctionalInterface
    public interface Operacao<T> { T executar(Connection c) throws SQLException; }

    public static <T> T transacao(Operacao<T> operacao) throws SQLException {
        try (Connection c = abrir()) {
            c.setAutoCommit(false);
            try {
                T valor = operacao.executar(c);
                c.commit();
                return valor;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }
}
