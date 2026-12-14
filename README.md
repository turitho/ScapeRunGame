# Scape Run

Jogo de terror em primeira pessoa para a disciplina de TLP2. Encontre os diários, abra os cofres, recupere os fusíveis e conserte os três geradores para escapar pela garagem.

## Executar

1. Instale o JDK 17 ou 21 e inicie o PostgreSQL.
2. Copie `banco.properties.exemplo` para `banco.properties` na pasta do `pom.xml`. Preencha a senha e ajuste usuário e porta à sua instalação.
3. Abra essa pasta no NetBeans e execute o projeto. Pelo terminal, use `mvn javafx:run`.
4. Digite seu nome e clique em **Jogar**. Para salvar partidas, compras de upgrades e ranking, deixe **Treino sem salvar** desmarcado.

O primeiro acesso ao banco cria `scaperun`, as tabelas e o catálogo de melhorias. Para criar o banco automaticamente, o usuário precisa de permissão `CREATEDB`. Também é possível executar `psql -h localhost -U postgres -d postgres -f sql/instalar.psql` na pasta do projeto. Pelo pgAdmin, execute `sql/criar_banco.sql` em `postgres` se o banco ainda não existir. Em seguida, abra o Query Tool em `scaperun` e execute `src/main/resources/schema.sql`.

## Controles

WASD ou setas para andar, mouse para olhar, **E** para interagir, **Q** para a lanterna e **Esc** para pausar. **I** abre o inventário, **M** mostra a planta e **L** abre a loja. O menu **Como jogar** explica os reparos e o desafio final.
