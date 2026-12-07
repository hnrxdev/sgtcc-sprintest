# Sprint 7: explicação do código

**User stories implementadas:**
- **US16 — Gerenciar composição da banca:** o orientador convida professores avaliadores para a banca do TCC e cancela convites ainda não respondidos.
- **US17 — Responder ao convite da banca:** o avaliador aceita ou recusa o convite.
- **US18 — Convidar novos participantes:** o avaliador que aceitou convida outros professores.
- **US19 — Avaliar o TCC:** o orientador e os avaliadores da banca registram uma nota e uma mensagem.
- **US20 — Encerrar a avaliação individual:** cada membro confirma que terminou, e a avaliação não muda mais.
- **US21 — Consolidar o resultado e comunicar o aluno:** o orientador consulta a média, escreve a mensagem final e divulga o resultado.

---

## 1. Visão geral: o caminho de uma ação

```
Tela (React) → Controller → Service → Domínio → Repository → PostgreSQL
```

| Camada | Arquivos da Sprint 7 | Responsabilidade |
|---|---|---|
| Front-end | `GerenciarBancas` (menu do orientador), `BancaPainel`, `ConvidarBancaModal`, `VersaoFinal` (aluno), `Bancas` (avaliador), `TccProfessor`, `EditarTccModal`, `Timeline` | Mostra membros, convites e avaliações; envia convites, respostas, notas e encerramentos |
| Controller | `BancaController` | Endpoints da banca e da avaliação |
| Service | `BancaService`, `VersaoFinalService` | Permissões, transação com bloqueio do TCC e notificações |
| Domínio | `Tcc`, `ConviteBanca`, `AvaliacaoBanca`, `ResultadoBanca`, `SituacaoConvite`, `VersaoFinal`, `TipoEvento` | Regras dos convites, da avaliação, da média e da conclusão do TCC |
| Repository | `TccRepository.listarBancasDoAvaliador`, `ConviteBancaRepository` | Bancas e convites de cada avaliador |
| DTO | `BancaDTO`, `MembroBancaDTO`, `ConviteBancaDTO`, `AvaliacaoBancaDTO` e os requests | Dados da banca vistos por quem está logado |

---

## 2. O modelo

- **`ConviteBanca`** liga um TCC a um `ProfessorAvaliador`. Guarda quem convidou, a situação (`PENDENTE`, `ACEITO`, `RECUSADO`, `CANCELADO`) as datas do convite e da resposta e o motivo da recusa. Há um convite por professor e TCC: se ele recusar ou o convite for cancelado, um novo convite reaproveita o mesmo registro.
- **`AvaliacaoBanca`** guarda a nota (0 a 10, até uma casa decimal), a mensagem, a data do registro e se foi encerrada. Há uma avaliação por membro e TCC.
- **`Tcc.dataApresentacao`** é o horário em que a avaliação abre.
- **`ResultadoBanca`** (`@Embeddable`) guarda a nota final, a mensagem do orientador e a data da divulgação. É criado uma vez e não muda.
- As duas listas ficam no **agregado `Tcc`**, como as entregas e o histórico. Toda mudança passa por um método de `Tcc`, que valida a regra e registra o evento no histórico.

**Membros da banca** = avaliadores com convite aceito. O orientador participa da avaliação, mas não precisa de convite.

---

## 3. US16 e US18: convidar

`POST /api/tccs/{id}/banca/convites` recebe `avaliadoresIds`.

`Tcc.convidarParaBanca()`:
- só aceita o pedido do orientador ou de um avaliador que já aceitou (US18);
- recusa a lista inteira se algum professor já tiver convite pendente ou aceito. Assim, ninguém fica convidado pela metade;
- registra `BANCA_CONVITE_ENVIADO` com os nomes.

O serviço notifica cada convidado. Quando quem convida é um avaliador, o orientador também é avisado.

`POST /api/convites-banca/{id}/cancelamento` (só o orientador) cancela um convite **pendente** e registra `BANCA_CONVITE_CANCELADO`.

---

## 4. US17: responder

`POST /api/convites-banca/{id}/resposta` recebe `aceitar: true | false` e `motivo`. O serviço confere se o convite é do avaliador logado.

`Tcc.responderConvite()`:
- só responde convite pendente;
- ao recusar, exige o motivo. Ele fica no convite, visível para o orientador e para quem convidou, e não no histórico, porque o aluno lê o histórico;
- ao aceitar depois que a versão final já foi para a banca, inclui o avaliador em `VersaoFinal.avaliadores`, e ele recebe o trabalho;
- registra `BANCA_CONVITE_ACEITO` ou `BANCA_CONVITE_RECUSADO`.

O orientador e quem convidou são notificados.

### Mudança na US14 (encaminhamento)

`POST /api/tccs/{id}/versao-final/encaminhamento` recebe só `observacoes`. `Tcc.encaminharVersaoFinalParaBanca()` usa os membros da banca (convites aceitos) e exige ao menos um.

---

## 5. US19: avaliar

`PUT /api/tccs/{id}/banca/minha-avaliacao` recebe `nota` e `mensagem`.

**Agendamento:** `PUT /api/tccs/{id}/banca/apresentacao` (só o orientador) recebe `dataHora`. `Tcc.agendarApresentacao()` exige a versão final já encaminhada, para que no horário marcado a avaliação abra sem nenhuma outra ação. A data não pode estar no passado nem mudar depois que alguém começou a avaliar.

`Tcc.isAvaliacaoAberta(momento)` compara o relógio do servidor com o horário agendado. O `BancaDTO` informa quantos segundos faltam, e a tela se atualiza sozinha nesse momento.

`Tcc.registrarAvaliacao()` exige que:
- o TCC esteja em andamento e o horário da apresentação já tenha chegado;
- quem avalia seja o orientador ou um membro da banca.

`AvaliacaoBanca.registrar()` valida a nota (0 a 10, até uma casa decimal) e a mensagem (obrigatória, até 2000 caracteres). Enquanto não for encerrada, a avaliação pode ser corrigida.

**Quem vê o quê:** cada membro vê a própria nota e mensagem. O orientador consulta as de todos, com a indicação do que ainda pode mudar. O aluno não vê nenhuma. Os avaliadores veem só a situação dos colegas (aguardando, em aberto, encerrada).

---

## 6. US20: encerrar

`POST /api/tccs/{id}/banca/minha-avaliacao/encerramento`.

`Tcc.encerrarAvaliacao()` exige uma avaliação registrada, marca a data e registra `AVALIACAO_ENCERRADA` **sem a nota**, porque o aluno lê o histórico. `AjusteEsquemaBanco` remove a nota dos registros gravados antes dessa correção. Depois disso, `registrar()` e `encerrar()` são recusados.

O orientador é notificado de cada encerramento. Quando todos encerram (`Tcc.isAvaliacaoDaBancaConcluida()`), ele recebe a **média** (`Tcc.getMediaDaBanca()`, com duas casas).

**Concluir o TCC** (`Tcc.alterarSituacao(CONCLUIDO)`) agora exige a versão final encaminhada **e** a avaliação de toda a banca encerrada. A decisão de concluir ou reprovar continua com o orientador.

---

## 7. US21: consolidar e divulgar

`POST /api/tccs/{id}/banca/resultado` recebe `mensagem`. A nota não vem da tela: é a média aritmética calculada por `Tcc.getMediaDaBanca()`.

`Tcc.divulgarResultado()`:
- exige que todos os integrantes tenham encerrado e que a mensagem esteja preenchida (até 1500 caracteres);
- grava a nota final, a mensagem e a data em `ResultadoBanca`. O resultado só pode ser divulgado uma vez;
- cancela os convites sem resposta e fecha a banca para novos convites;
- registra `RESULTADO_DIVULGADO` no histórico, com a nota final e a mensagem.

O aluno é notificado e lê o resultado em `GET /api/meu-tcc` (`ResultadoBancaDTO`). Ele não tem acesso a `GET /api/tccs/{id}/banca`.

---

## 8. Pontos para explicar

- **Agregado:** convites e avaliações pertencem ao TCC. O histórico registra cada passo, e as regras não dependem do controller.
- **Encapsulamento:** `ConviteBanca` e `AvaliacaoBanca` só mudam por métodos de pacote chamados pelo `Tcc`.
- **Enum com comportamento:** `SituacaoConvite.ativo()` diz se o convite ainda ocupa a vaga na banca.
- **Objeto de valor:** `ResultadoBanca` nasce completo e não tem setters. As notas são `BigDecimal`.
- **Concorrência:** as alterações usam `TccRepository.buscarParaAlteracao()` (bloqueio de escrita), e o convite só é lido depois do bloqueio. Duas respostas ao mesmo convite são processadas em sequência.
- **Compatibilidade:** os avaliadores escolhidos direto no encaminhamento, antes da Sprint 7, continuam contando como membros (`Tcc.membroDaBanca()`). `AjusteEsquemaBanco` remove a restrição antiga de tipos de evento da tabela `notificacao`.

---

## 9. Como demonstrar

Veja o *Roteiro de demonstração — Sprint 7* no [README](README.md).

`BancaTest` cobre as regras de domínio (convites, respostas, agendamento, notas, encerramento, média e resultado). `FluxoSprint7Test` percorre a API do começo ao fim:
1. cadastra um TCC;
2. convida, aceita, recusa, faz um membro convidar e cancela um convite;
3. encaminha, agenda, tenta avaliar antes da hora, avalia e encerra;
4. confere a média, divulga o resultado e conclui o TCC;
5. confere que nada do que o aluno lê traz notas, comentários individuais ou o motivo de uma recusa.
