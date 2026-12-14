# Scape Run

Abra a pasta do pom.xml no NetBeans com JDK 17 ou 21. Recarregue o projeto Maven e execute. Pelo terminal, use `mvn clean javafx:run`.

Para salvar no PostgreSQL, edite **banco.properties** e substitua o valor de **senha** pela sua senha local. Ajuste usuário, endereço e porta se necessário. Mantenha a senha real apenas no seu computador.

No pgAdmin, abra o Query Tool no banco **scaperun** e execute **sql/criar_banco.sql** inteiro. Atualize **Schemas → public → Tables**. Se o banco ainda não existir, crie-o antes ou deixe o jogo criá-lo com um usuário que tenha permissão CREATEDB. O jogo também aplica esse mesmo SQL automaticamente ao entrar com **Treino sem salvar** desmarcado.
