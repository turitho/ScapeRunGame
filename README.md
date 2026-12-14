# Scape Run — A última noite

Projeto de TLP2 de Luiz Felipe, Luiz Flávio, Samuel e Arthur Gomes. O jogador precisa restabelecer a energia de uma casa com dois andares e 18 cômodos e destrancar a garagem antes de ser encontrado.

## A casa às 03h17

A partida inclui escuridão, sons de aproximação e um susto breve na captura. V alterna o som. Se não houver uma saída de áudio disponível, a partida continua com avisos visuais.

A luz da lanterna aumenta a distância em que o perseguidor vê você. Com a lanterna desligada, segure Ctrl para andar devagar e reduzir ainda mais essa distância. A movimentação do rosto acompanha sua posição durante a perseguição. Ao perder você de vista, o inimigo procura no último ponto conhecido.

Correr consome fôlego. A barra reaparece durante o esforço e a recuperação. Se esgotar o fôlego, caminhe até recuperar 35%. Antes de ser visto, mire em uma passagem e use R para gastar uma moeda e atrair o perseguidor até onde ela cair. Você pode usar essa mesma moeda na loja se preferir guardá-la.

## Abrir no NetBeans

1. Extraia o ZIP inteiro. Abra a pasta **ScapeRun**, que contém o arquivo `pom.xml`.
2. Escolha um JDK 17 ou 21 para o projeto. A versão usada nos testes foi o JDK 21. O Maven baixa JavaFX, JDBC e as dependências dos testes na primeira execução.
3. Para jogar com progresso salvo, prepare o banco conforme a seção abaixo. Para uma demonstração rápida, execute o projeto, digite um nome e marque **Treino sem salvar**. Nesse modo, as melhorias duram até fechar a aplicação. Partidas de treino ficam fora do ranking.
4. Clique em **Executar Projeto** no NetBeans. Pelo terminal, dentro da pasta do projeto, use `mvn clean javafx:run`. A classe de entrada é `com.mycompany.scaperuntlp.App`.

## PostgreSQL

Com o servidor em execução, abra o Query Tool do pgAdmin conectado ao banco de manutenção `postgres`. Execute uma única vez o arquivo `sql/criar_banco.sql`, ou o comando abaixo. Se já existe um banco vazio chamado `scaperun`, pule esta etapa.

```sql
CREATE DATABASE scaperun;
```

Na mesma pasta do `pom.xml`, edite `banco.properties`. Preencha o usuário, a senha local e, se necessário, a porta. O arquivo é lido em UTF-8. Não compartilhe a cópia com sua senha preenchida.

```properties
url=jdbc:postgresql://localhost:5432/scaperun
usuario=postgres
senha=
```

As variáveis de ambiente `SCAPERUN_URL`, `SCAPERUN_USUARIO` e `SCAPERUN_SENHA` têm prioridade sobre o arquivo. Use uma conta com permissão de criação de tabelas no banco do jogo.

Ao acessar **Jogar**, **Upgrades** ou **Ranking** com conexão, a aplicação prepara as tabelas pelo arquivo `src/main/resources/schema.sql`. O mesmo script pode ser executado manualmente no Query Tool conectado a **scaperun**. Ele não apaga partidas. Se ocorrer falha ao finalizar, deixe a tela aberta, corrija a conexão e clique em **Tentar salvar novamente**. O identificador da partida impede crédito duplicado.

Cada nome identifica um perfil e diferencia maiúsculas de minúsculas. Digite sempre o mesmo nome para recuperar suas melhorias. O ranking lista os dez maiores recordes individuais. A opção **Exportar CSV** abre uma janela para escolher onde gravar o arquivo em UTF-8, com colunas separadas por ponto e vírgula.

## Como escapar

1. **Leia os diários.** O primeiro fica na escrivaninha à sua frente na entrada. Os outros ficam na cozinha e no quarto azul. Cada diário registra três números, o cômodo de um cofre e uma pista da saída. Consulte I para rever as anotações. Cada leitura inédita rende 20 de placar e 5 moedas.
2. **Procure o cofre indicado.** As faixas violetas identificam os cofres. A planta mostra diários e cofres ainda disponíveis quando você está a até quatro unidades deles. Combine a regra do painel com os números do diário e digite três números de 1 a 9. O enigma continua em tempo real. E permite sair do painel. Um erro alerta o perseguidor. Cada cofre fornece um fusível e 80 de placar.
3. **Mude de andar.** Há duas escadas, marcadas em ciano na planta. Uma liga a entrada à galeria e a outra liga o dormitório ao quarto azul. Aponte para os degraus e pressione E. A troca de piso é imediata. Você mantém inventário, reparos e tempo. O perseguidor chega pela escada em 2,5 segundos se estiver perseguindo você, ou 9 segundos nos outros casos.
4. **Repare os geradores.** Visite a oficina e a biblioteca no térreo e a casa de máquinas no andar superior. Inicie o reparo com E. Acerte a faixa verde com Espaço duas vezes. Errar faz barulho e reinicia a sequência. E cancela sem gastar o fusível. Cada reparo rende 250 de placar e 5 moedas. Procure moedas extras nas estantes.
5. **Despiste o perseguidor.** Correr com Shift atrai o inimigo a até 16 unidades. Use estantes altas e armários para interromper a linha de visão. Esconda-se sob uma cama ou entre em um armário. O relógio continua correndo nos esconderijos e com a planta aberta. Pausa, loja e inventário suspendem a partida.

- **Abra a saída.** Os três geradores liberam a garagem. Aproxime-se do painel e pressione E. As pistas associam um número a cada símbolo. Digite os três números na ordem pedida em cada uma das três rodadas. Três erros ou o fim do tempo bloqueiam a porta.
- **Evolua.** Uma fuga rende 500 de placar mais os segundos restantes da exploração. Cada 100 de placar vale um ponto de melhoria. Concluir a partida sem desistir concede um ponto adicional. Cada vitória aumenta a dificuldade até o nível 5. Aumentam a velocidade e o alcance de detecção do perseguidor e diminuem os tempos de exploração e do desafio final.

## Controles

| Comando | Função |
| --- | --- |
| WASD ou setas | Andar, inclusive em diagonal |
| Shift + movimento | Correr e produzir ruído |
| Ctrl + movimento | Andar devagar |
| R | Lançar uma moeda para distrair o perseguidor |
| V | Alternar som |
| F2 | Mostrar ou ocultar FPS e qualidade |
| Mouse | Olhar nos dois eixos. Clique para recapturar o cursor |
| E | Mudar de piso, ler diários, abrir ou fechar o painel, iniciar ou cancelar reparo, entrar e sair de esconderijos |
| E duas vezes na frente do armário | Abrir e entrar |
| F | Fechar um armário vazio |
| Espaço | Acertar a faixa verde durante o reparo |
| Q | Ligar ou desligar a lanterna |
| M | Mostrar ou ocultar a planta da casa |
| I | Abrir o inventário em outra janela |
| L | Comprar itens temporários com moedas da partida |
| F3 | Alternar qualidade média, alta e rápida |
| Esc | Pausar e liberar o mouse |
| 1 a 9 ou botões do painel | Nos cofres, use as teclas numéricas. No desafio final, também há botões na tela |

## Organização e testes

As duas matrizes de 40 × 40, os objetos, os personagens e as regras ficam em `model`. O pacote `view` usa raycasting DDA para localizar paredes visíveis e projeção de faces com teste de profundidade para desenhar paredes e móveis. Os arquivos FXML e o CSS ficam em `src/main/resources/com/mycompany/scaperuntlp`. O pacote `controller` coordena as cenas, o teclado, o mouse, o AnimationTimer e a IA. A persistência usa `dao` e `util/ConnectionFactory.java`.

- `mvn clean test` executa os testes locais. O teste JDBC é opcional e aparece como ignorado quando a variável de teste não está habilitada.
- Para incluir o teste JDBC, crie um banco separado e vazio, por exemplo `scaperun_teste`. Configure `SCAPERUN_URL` para esse banco e `SCAPERUN_TESTAR_BANCO=sim` antes de rodar os testes. O teste cria um perfil e uma partida de exemplo. Não o execute no banco de partidas reais.
- Para testar a navegação, entre em **Jogar**, avance até a primeira mesa e use E. Pressione I e feche a janela. Pressione L e volte à partida. Use Esc, escolha **Encerrar partida e ver upgrades**, depois **Voltar ao menu**. Confira o registro em **Ranking**. Para verificar a persistência, reabra o jogo e entre em **Upgrades** com o mesmo nome.

O comando `mvn clean package` compila e testa. Para iniciar o jogo com as dependências JavaFX, use o NetBeans ou `mvn javafx:run`.


## Desempenho e referências de projeto

As colisões consultam setores de 4 × 4 células. O renderizador reaproveita os raios de visibilidade para ignorar peças fora das células alcançadas e descarta faces voltadas para longe da câmera. Somente o andar ativo é desenhado.

- [The Level Design Book, Wayfinding](https://book.leveldesignbook.com/process/blockout/wayfinding) orientou a escolha de marcos visuais e rotas alternativas.
- [Game Programming Patterns, Spatial Partition](https://gameprogrammingpatterns.com/spatial-partition.html) serviu de referência para as consultas de colisão por região.
