# SGTCC — Sistema de Gestão de TCC

Projeto da disciplina de Programação Orientada a Objetos 2 (UVV — Ciência da Computação).

- **Back-end:** Java 17 + Spring Boot 3.5 (Web, Data JPA, Validation), banco **PostgreSQL** no localhost
- **Front-end:** React 18 + Vite + React Router, baseado no protótipo do Figma (Sprint 2)

## Sprint 7 — user stories implementadas

| User story | Onde está no front-end | API | Regra de domínio |
|---|---|---|---|
| **Gerenciar composição da banca** (US16) | Professor → *Gerenciar bancas* (menu lateral) → escolher o TCC → *Convidar avaliadores* (e *Cancelar* nos convites pendentes). O mesmo painel aparece na tela do TCC | `GET /api/tccs/{id}/banca`, `GET /api/tccs/{id}/banca/avaliadores-disponiveis`, `POST /api/tccs/{id}/banca/convites` (JSON: `avaliadoresIds`) e `POST /api/convites-banca/{id}/cancelamento` | `Tcc.convidarParaBanca()` e `Tcc.cancelarConvite()` |
| **Responder ao convite da banca** (US17) | Avaliador → *Bancas* → *Convites pendentes* → *Aceitar convite* / *Recusar* | `GET /api/minhas-bancas` e `POST /api/convites-banca/{id}/resposta` (JSON: `aceitar` e `motivo`, obrigatório na recusa) | `Tcc.responderConvite()` |
| **Convidar novos participantes para a banca** (US18) | Avaliador → *Bancas* → *Minhas bancas* → *Convidar avaliadores* | `POST /api/tccs/{id}/banca/convites` | `Tcc.podeConvidarParaBanca()` |
| **Avaliar o TCC** (US19) | *Apresentação* (o orientador agenda) e *Minha avaliação*, na banca do orientador e do avaliador | `PUT /api/tccs/{id}/banca/apresentacao` (JSON: `dataHora`) e `PUT /api/tccs/{id}/banca/minha-avaliacao` (JSON: `nota`, `mensagem`) | `Tcc.agendarApresentacao()`, `Tcc.isAvaliacaoAberta()` e `Tcc.registrarAvaliacao()` |
| **Encerrar avaliação individual da banca** (US20) | *Minha avaliação* → *Encerrar avaliação* | `POST /api/tccs/{id}/banca/minha-avaliacao/encerramento` | `Tcc.encerrarAvaliacao()` e `Tcc.isAvaliacaoDaBancaConcluida()` |
| **Consolidar resultado da banca e comunicar o aluno** (US21) | Orientador: *Resultado final* → *Divulgar resultado*. Aluno: *Versão final e banca* → *Resultado da banca*, e *Revisões e histórico* | `POST /api/tccs/{id}/banca/resultado` (JSON: `mensagem`); o aluno lê em `GET /api/meu-tcc` | `Tcc.getMediaDaBanca()` e `Tcc.divulgarResultado()` |

A banca agora é formada por **convites**. O orientador convida professores avaliadores, que aceitam ou recusam (a recusa exige um motivo, que só o orientador e quem convidou leem). Quem aceitou também pode convidar outros. O encaminhamento da versão final (US14) não pede mais a lista de avaliadores: ele envia para quem aceitou e exige ao menos um aceite. Quem aceitar depois do encaminhamento também recebe a versão final.

Depois do encaminhamento, o orientador **agenda a apresentação**. O campo de avaliação abre sozinho nesse horário, nunca antes. O orientador e cada avaliador registram uma nota de 0 a 10 (com até uma casa decimal) e comentários. Dá para corrigir até encerrar. Depois de encerrada, a avaliação não muda mais. O orientador consulta as notas e os comentários de todos e acompanha quantos já encerraram.

Quando todos encerram, o sistema calcula a média. O orientador escreve a mensagem final e **divulga o resultado**. O aluno recebe só a nota final e essa mensagem, que também ficam no histórico do TCC. As notas e os comentários individuais nunca vão para o aluno. Concluir o TCC continua sendo uma decisão do orientador e exige todas as avaliações encerradas.

[Explicação do código da Sprint 7](explica%C3%A7%C3%A3o%20sp7.md)

## Sprint 6 — user stories implementadas

| User story | Onde está no front-end | API | Regra de domínio |
|---|---|---|---|
| **Professor transfere a orientação de um aluno e registra o motivo da troca** (US12) | Professor → *Meus orientandos* → TCC do aluno → *Transferir orientação* | `GET /api/tccs/{id}/orientadores-disponiveis` e `POST /api/tccs/{id}/transferencia-orientacao` (JSON: `novoOrientadorId`, `motivo`) | `Tcc.transferirOrientacao()` |
| **Novo orientador consulta o histórico completo do TCC** (US13) | Professor → *Meus orientandos* → TCC do aluno → *Histórico do TCC* e *Ver entregas e revisões* | `GET /api/tccs/{id}` e `GET /api/tccs/{id}/historico` | `TccService.buscarComAcesso()` |
| **Aluno recebe a notificação da troca e vê o novo orientador** | Aluno → sininho → *Revisões e histórico do TCC*. O nome também aparece no painel do aluno | `GET /api/notificacoes`, `GET /api/meu-tcc` e `GET /api/tccs/{id}` | `GestaoTccService.transferirOrientacao()` e `TccDetalheDTO.de()` |

O orientador atual escolhe outro professor com perfil de orientador e informa o motivo (até 1000 caracteres). A troca vale imediatamente. O aluno e o novo orientador recebem uma notificação, e o histórico do TCC registra quem transferiu, quem assumiu, o motivo e a data.

O novo orientador pode abrir todas as versões enviadas, ler pareceres e correções e baixar os arquivos originais e revisados. Rascunhos continuam visíveis apenas ao aluno. O aviso do aluno abre o histórico do TCC transferido e mostra o orientador atual no cabeçalho.

[Explicação do código da Sprint 6](explica%C3%A7%C3%A3o%20sp6.md)

## Sprint 5 — user stories implementadas

| User story | Onde está no front-end | API | Regra de domínio |
|---|---|---|---|
| **Professor cadastra o TCC de um aluno** (US01) | Professor → *Meus orientandos* → *Cadastrar TCC* | `POST /api/tccs` (JSON: `alunoId`, `tema`, `dataInicio`) e `GET /api/alunos-sem-tcc` | `Tcc.cadastrar()` |
| **Professor edita o tema e a situação do TCC** (US01) | Tela do TCC → *Editar TCC* | `PUT /api/tccs/{id}` (JSON: `tema`, `situacao`, `motivo`) | `Tcc.alterarTema()` e `Tcc.alterarSituacao()` |
| **Professor visualiza seus alunos orientados** (US02) | *Meus orientandos*: filtros, busca e destaque "Precisa da sua ação" | `GET /api/orientandos` (com `comPendencias` e `entregasAtrasadas`) | `TccResumoDTO.de()` |

### Critérios de aceite atendidos
- **US01, cadastro:** o professor escolhe um aluno que ainda não tem TCC em andamento e informa o tema e a data de início. Ele passa a ser o orientador e o aluno é notificado. Um aluno não pode ter dois TCCs em andamento, o tema é obrigatório (até 300 caracteres) e a data de início não pode estar no futuro.
- **US01, edição:**
  - o tema só muda com o TCC em andamento;
  - **concluir** exige que a versão final já tenha sido encaminhada à banca;
  - **reprovar** e **reabrir** exigem um motivo.
  - Toda mudança fica no histórico e avisa o aluno. TCC concluído ou reprovado não recebe novas entregas, envios nem revisões.
- **US02:**
  - a lista mostra tema, situação, progresso das entregas, data de início, próxima entrega e entregas atrasadas;
  - tem filtros *Todos*, *Com pendências*, *Em andamento*, *Concluídos* e *Reprovados*, com a quantidade em cada um;
  - os alunos que precisam de uma ação do professor (entrega aguardando revisão ou versão final para encaminhar) aparecem primeiro, destacados.

## Sprint 4 — user stories implementadas

| User story | Onde está no front-end | API | Regra de domínio |
|---|---|---|---|
| **Professor solicita uma entrega ao aluno** (US03) | Professor → *Meus orientandos* → TCC do aluno → *Solicitar entrega* | `POST /api/tccs/{id}/entregas` (JSON: `titulo`, `descricao`, `prazo`) | `Tcc.solicitarEntrega()` |
| **Professor revisa uma entrega enviada pelo aluno** (US06) | Botão *Revisar entrega* nas entregas "Em revisão" | `POST /api/entregas/{id}/revisao` (multipart: `resultado`, `parecer`, `correcoes`, `documento` opcional) | `Entrega.registrarRevisao()` |
| **Professor solicita correções em uma entrega** (US07) | Mesma tela da revisão → *Solicitar correções* | mesmo endpoint, `resultado=CORRECAO_NECESSARIA` (exige `correcoes`) | `Entrega.validarRevisao()` |
| **Professor conclui uma entrega após a revisão** (US09) | Mesma tela da revisão → *Aprovar e concluir* | mesmo endpoint, `resultado=APROVADO` | situação passa a `CONCLUIDA` |

O orientador pode anexar um **documento revisado**, com as anotações dele, que o aluno baixa no detalhe da entrega (`GET /api/revisoes/{id}/documento`). Cada ação notifica o aluno e fica registrada no histórico do TCC.

### Critérios de aceite atendidos
- **US03:** o professor escolhe o TCC e informa título, descrição e prazo. O prazo não pode estar no passado. A solicitação fica no histórico, e o aluno vê a entrega como *Pendente* e é notificado.
- **US06:** o professor vê e baixa o envio do aluno e registra o resultado e o parecer. A data da revisão é registrada e o aluno vê o resultado.
- **US07:** pedir correções exige a descrição do que ajustar. A entrega passa para *Correção solicitada* e o aluno vê as correções e pode reenviar (US08).
- **US09:** a entrega só pode ser concluída depois de enviada e revisada. Ela passa para *Concluída*, fica registrada no histórico e não aceita nova revisão.

## Sprint 3 — user stories implementadas

| User story | Onde está no front-end | API | Regra de domínio |
|---|---|---|---|
| **Aluno realizar uma entrega** (US05, com reenvio da US08) | Aluno → *Minhas entregas* → painel "Nova entrega" (rascunho, enviar para revisão, cancelar) | `POST /api/entregas/{id}/envios` (multipart: `arquivo`, `observacoes`, `acao=RASCUNHO\|REVISAO`) | `Entrega.salvarRascunho()` / `Entrega.enviarParaRevisao()` |
| **Aluno encaminha a versão final do TCC para o professor orientador** | Aluno → *Versão final e banca* | `POST /api/tccs/{id}/versao-final` (multipart: `arquivo` PDF, `observacoes`) | `Tcc.enviarVersaoFinalAoOrientador()` |
| **Professor encaminha a versão final do aluno para a banca de avaliadores** (US14) | Professor → *Meus orientandos* → TCC do aluno → "Versão final e banca" | `POST /api/tccs/{id}/versao-final/encaminhamento` (JSON: `observacoes`; desde a Sprint 7 a banca vem dos convites aceitos) | `Tcc.encaminharVersaoFinalParaBanca()` |

Junto com as três, entraram o que elas precisavam para serem demonstradas:

- login e cadastro de aluno;
- painel do aluno;
- histórico do TCC, preenchido automaticamente a cada evento;
- lista de orientandos do professor;
- tela do professor avaliador com os trabalhos recebidos;
- notificações no sininho. O encaminhamento à banca notifica os avaliadores, manda uma **cópia para o orientador** e avisa o aluno, como pede o enunciado.

### Critérios de aceite atendidos

- **US05:** o aluno envia um arquivo PDF ou DOCX, que fica associado à entrega e ao TCC. A data do envio é registrada, a entrega passa para *Em revisão* (pronta para revisão) e o orientador consegue ver e baixar o envio. Não é possível enviar duas vezes enquanto a entrega aguarda revisão.
- **US08:** quando uma entrega tem correção solicitada, o reenvio gera a versão 2 e as versões anteriores são preservadas.
- **Versão final ao orientador:** o aluno envia o PDF, o orientador é notificado e o envio fica registrado no histórico. O aluno pode substituir o arquivo até o encaminhamento à banca.
- **US14:** o orientador escolhe os avaliadores e o sistema registra a data e a banca. O encaminhamento fica no histórico, e depois disso a versão final não pode mais ser substituída nem reencaminhada.
- **US15 (parcial):** o aluno acompanha a situação da versão final, a data do encaminhamento e quem são os membros da banca.

## Como rodar

> **Primeira vez rodando o projeto?** Siga o passo a passo completo em [COMO_RODAR.md](COMO_RODAR.md), com o que instalar no Windows, Linux e macOS, como funciona o banco e as soluções para erros comuns.

### Pré-requisitos
- JDK 17 ou superior (`javac -version`). No Fedora: `sudo dnf install java-21-openjdk-devel`
- Node.js 20 ou superior (`node -v`)
- **Não é preciso instalar o Maven:** o projeto traz o Maven Wrapper (`./mvnw`), que baixa o Maven 3.9.11 para `~/.m2/wrapper` na primeira execução. No Windows, use `mvnw.cmd`. Se aparecer "Permissão negada", rode `chmod +x mvnw` uma vez.

### 1. Banco PostgreSQL
Ligue o PostgreSQL e tenha um banco chamado `sgtcc` (usuário `postgres`, senha `postgres`):
```bash
sudo systemctl start postgresql
sudo -u postgres createdb sgtcc      # só na primeira vez
```
Se o seu usuário ou senha forem outros, troque em `backend/src/main/resources/application.properties`.

As tabelas são criadas sozinhas na primeira execução, e os dados de exemplo são carregados quando o banco está vazio.

### 2. Back-end (porta 8080)
```bash
cd backend
./mvnw spring-boot:run
```
Na primeira execução o wrapper baixa o Maven e as dependências, o que leva alguns minutos. Os arquivos enviados ficam em `backend/uploads/`.

Testes (domínio + integração com MockMvc). Com o PostgreSQL ligado e o sistema **parado**:
```bash
cd backend
./mvnw test
```
**Atenção:** os testes apagam e recriam os dados do banco `sgtcc`, voltando aos dados de exemplo.

### 3. Front-end (porta 5173)
Em outro terminal:
```bash
cd frontend
npm install
npm run dev
```
Abra http://localhost:5173. O Vite repassa as chamadas `/api` para o back-end.

### Usuários de exemplo (senha `123456` para todos)

| Perfil | Matrícula | Situação de exemplo |
|---|---|---|
| Aluno | `202310001` | Feliphe: entregas em todos os estados e versão final ainda não enviada → **demonstra as user stories 1 e 2** |
| Aluno | `202310002` | Ana: versão final já está com o orientador; Ricardo aceitou a banca e o convite de Claudia está pendente → **demonstra a Sprint 7** |
| Aluno | `202310003` | Lucas: versão final já encaminhada à banca |
| Aluno | `202310004` | Rafael: TCC no início → **bom para demonstrar a Sprint 4** (solicitar, revisar, corrigir e concluir) |

| Orientador | `prof001` | Jorge: orientador dos alunos acima → **demonstra a user story 3** (encaminhar a versão final da Ana) |
| Orientador | `prof002` | Marina: outra orientadora (serve para testar as permissões) |
| Avaliador | `aval001`, `aval002`, `aval003` | Ricardo, Julia e Claudia (banca) |

Para demonstrar a Sprint 5, crie um aluno novo pela tela de login (*Cadastrar*): ele ainda não tem TCC.

### Roteiro de demonstração — Sprint 7
1. Entre como `aval003` (Claudia). Em *Bancas*, o convite para a banca da Ana aparece em *Convites pendentes*. Clique em *Aceitar convite* (US17).
2. Ainda como Claudia, em *Minhas bancas*, clique em *Convidar avaliadores* e convide Julia (US18).
3. Entre como `aval002` (Julia) e recuse o convite. Sem motivo, o botão fica bloqueado.
4. Entre como `prof001`, clique em *Gerenciar bancas* no menu e escolha o TCC da Ana. Veja os membros, os convites e o motivo da recusa (US16).
5. Clique em *Encaminhar para a banca*: a versão final vai para Ricardo e Claudia.
6. Em *Apresentação*, agende para daqui a um ou dois minutos. O campo *Minha avaliação* só aparece quando chega o horário, sem recarregar a página (US19).
7. Informe a nota e os comentários, salve e clique em *Encerrar avaliação* (US20).
8. Entre como `aval001` e `aval003`, avalie e encerre. O orientador é notificado a cada encerramento.
9. Como `prof001`, veja as notas, os comentários e a média. Escreva a mensagem final e clique em *Divulgar resultado* (US21).
10. Entre como `202310002` (Ana): em *Versão final e banca* aparecem só a nota final e a mensagem do orientador.

Para mostrar a avaliação sem esperar, use o TCC do Lucas: nos dados de exemplo, a apresentação dele já aconteceu.

### Roteiro de demonstração — Sprint 6
1. Entre como `prof001` e abra o TCC de Feliphe em *Meus orientandos*. Os dados de exemplo já incluem entregas revisadas.
2. Clique em *Transferir orientação*, selecione Marina (`prof002`), informe o motivo e confirme. Feliphe sai da lista de Jorge.
3. Entre como `prof002`, abra o TCC e confira o motivo em *Histórico do TCC*. Clique em *Ver entregas e revisões* e confira os envios, pareceres e correções das entregas.
4. Entre como Feliphe (`202310001`) e confirme que Marina aparece como orientadora no painel. Abra a notificação no sininho para ver o motivo e o nome da nova orientadora no histórico.

### Roteiro de demonstração — Sprint 5
1. Na tela de login, clique em *Cadastrar* e crie um aluno novo.
2. Entre como `prof001`. Em *Meus orientandos*, mostre os filtros e o destaque *Precisa da sua ação* (Ana e Feliphe).
3. Clique em *Cadastrar TCC*, escolha o aluno novo, escreva o tema e confirme.
4. Abra o TCC dele, clique em *Editar TCC* e mude o tema. A mudança aparece no histórico.
5. Em *Editar TCC*, tente marcar *Concluído*: o sistema explica que falta a banca. Marque *Reprovado* e informe o motivo. A tela mostra o aviso e esconde *Solicitar entrega*.
6. Entre como o aluno novo: ele vê o aviso de TCC reprovado e não consegue enviar nada.
7. Volte como `prof001` e reabra o TCC (filtro *Reprovados* → *Editar TCC* → *Em andamento* com motivo).

### Roteiro de demonstração — Sprint 4
1. Entre como `prof001` e abra o TCC do **Rafael**. Clique em *Solicitar entrega*, preencha título, descrição e prazo e confirme.
2. Entre como `202310004` (Rafael). A entrega aparece como *Pendente*. Envie um PDF para revisão.
3. Volte como `prof001`. Clique em *Revisar entrega*, escolha *Solicitar correções*, escreva o parecer e as correções e, se quiser, anexe um documento revisado.
4. Como Rafael, veja a correção (e baixe o documento revisado clicando no título da entrega) e reenvie. O envio vira a versão 2.
5. Como `prof001`, revise de novo e escolha *Aprovar e concluir*. A entrega fica *Concluída* e tudo aparece no histórico.

Também dá para revisar a Entrega 04 do Feliphe, que já vem *Em revisão* nos dados de exemplo.

### Roteiro de demonstração — Sprint 3
1. Entre como `202310001`. Em **Minhas entregas**, clique em *Enviar trabalho* na Entrega 05, anexe um PDF e clique em *Enviar para revisão*.
2. Na Entrega 03 (correção solicitada), faça *Salvar como rascunho* e depois *Enviar para revisão*. O envio vira a versão 2.
3. Em **Versão final e banca**, anexe um PDF e clique em *Encaminhar para o professor*.
4. Saia e entre como `prof001`. O sininho mostra os avisos. Abra o TCC da Ana e clique em *Encaminhar para a banca* (desde a Sprint 7, a banca vem dos convites aceitos).
5. Entre como `aval001`. O trabalho aparece em **Bancas** → *Minhas bancas*, com o PDF para baixar.

## Estrutura

```
backend/src/main/java/br/edu/uvv/sgtcc/
├── domain/       entidades e regras (Usuario abstrata → Aluno, ProfessorOrientador, ProfessorAvaliador;
│                 Tcc, Entrega, Envio, Revisao, Correcao, VersaoFinal, ConviteBanca, AvaliacaoBanca, ResultadoBanca,
│                 RegistroHistorico, Notificacao, enums)
├── repository/   interfaces Spring Data JPA
├── service/      casos de uso (EntregaService, OrientacaoService, GestaoTccService, VersaoFinalService, BancaService, TccService...) e permissões
├── controller/   endpoints REST
├── dto/          records de entrada/saída da API
├── exception/    exceções de negócio + TratadorDeErros (JSON padronizado)
└── config/       Clock, BCrypt, CORS e DadosDeExemplo
frontend/src/
├── pages/aluno | professor | avaliador
├── components/   Layout, TabelaEntregas, SeletorArquivo, Timeline, Notificacoes, BancaPainel, ConvidarBancaModal...
└── api.js        cliente HTTP
```

### Conceitos de POO aplicados
- **Herança e polimorfismo:** `Usuario` é abstrata e cada subclasse implementa `getPerfil()`. No banco, a herança é JOINED, como no DER.
- **Encapsulamento / modelo rico:** as listas são expostas como somente leitura. A situação de `Entrega` e de `VersaoFinal` só muda pelos métodos de negócio, que validam as transições (por exemplo, `garantirQuePermiteEnvio()`).
- **Agregado:** o `Tcc` cria as entregas e registra o histórico. Assim, todo evento importante fica no histórico sem depender do controller e continua acessível mesmo se o orientador mudar (US12/US13).
- **Enum com comportamento:** `SituacaoEntrega.permiteEnvio()` e `permiteRevisao()`.
- **Objeto de valor:** `ArquivoArmazenado` (`@Embeddable`).
- **Injeção de dependência:** os serviços recebem repositórios, `Clock` e `PasswordEncoder` pelo construtor, o que facilita os testes.

## Simplificações atuais
- **Autenticação:** o login confere a senha (com hash BCrypt), e depois o front-end envia o id do usuário no cabeçalho `X-Usuario-Id`. Os serviços verificam o perfil e se o usuário é dono do recurso. Isso **não é seguro para produção**. O próximo passo é trocar o cabeçalho por JWT com Spring Security, sem mexer nos serviços.
- **Banco:** o esquema é criado e atualizado pelo Hibernate (`ddl-auto=update`). Numa versão final, o ideal seria versionar o esquema com Flyway.
