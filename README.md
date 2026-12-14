# Scape Run

Abra a pasta do pom.xml no NetBeans com JDK 17 ou 21. Recarregue o projeto Maven e execute. Pelo terminal, use `mvn clean javafx:run`.

Para salvar no PostgreSQL, edite **banco.properties** e substitua o valor de **senha** pela sua senha local. Ajuste usuário, endereço e porta se necessário. Mantenha a senha real apenas no seu computador.

No pgAdmin, abra sql/criar_banco.sql. Se o banco ainda não existir, execute apenas a primeira linha no banco postgres, com autocommit ligado. Depois abra o Query Tool no banco scaperun e execute a partir de CREATE TABLE para instalar as quatro tabelas e as melhorias. Se scaperun já existir, comece diretamente pela criação das tabelas. O jogo também faz a instalação automaticamente.
