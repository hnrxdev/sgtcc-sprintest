# Sprint 7: explicação do código

**User stories implementadas:**
- **US16 — Gerenciar composição da banca:** o orientador convida professores avaliadores para a banca do TCC e cancela convites ainda não respondidos.
- **US17 — Responder ao convite da banca:** o avaliador aceita ou recusa o convite.
- **US18 — Convidar novos participantes:** o avaliador que aceitou convida outros professores.
- **US19 — Avaliar o TCC:** o orientador e os avaliadores da banca registram uma nota e uma mensagem.
- **US20 — Encerrar a avaliação individual:** cada membro confirma que terminou, e a avaliação não muda mais.

---

## 1. Visão geral: o caminho de uma ação

```
Tela (React) → Controller → Service → Domínio → Repository → PostgreSQL
```

| Camada | Arquivos da Sprint 7 | Responsabilidade |
|---|---|---|
| Front-end | `BancaPainel`, `ConvidarBancaModal`, `Bancas` (avaliador), `TccProfessor`, `EditarTccModal`, `Timeline` | Mostra membros, convites e avaliações; envia convites, respostas, notas e encerramentos |
| Controller | `BancaController` | Endpoints da banca e da avaliação |
| Service | `BancaService`, `VersaoFinalService` | Permissões, transação com bloqueio do TCC e notificações |
| Domínio | `Tcc`, `ConviteBanca`, `AvaliacaoBanca`, `SituacaoConvite`, `VersaoFinal`, `TipoEvento` | Regras dos convites, da avaliação, da média e da conclusão do TCC |
| Repository | `TccRepository.listarBancasDoAvaliador`, `ConviteBancaRepository` | Bancas e convites de cada avaliador |
| DTO | `BancaDTO`, `MembroBancaDTO`, `ConviteBancaDTO`, `AvaliacaoBancaDTO` e os requests | Dados da banca vistos por quem está logado |

---

## 2. O modelo

- **`ConviteBanca`** liga um TCC a um `ProfessorAvaliador`. Guarda quem convidou, a situação (`PENDENTE`, `ACEITO`, `RECUSADO`, `CANCELADO`) e as datas do convite e da resposta. Há um convite por professor e TCC: se ele recusar ou o convite for cancelado, um novo convite reaproveita o mesmo registro.
- **`AvaliacaoBanca`** guarda a nota (0 a 10, até uma casa decimal), a mensagem, a data do registro e se foi encerrada. Há uma avaliação por membro e TCC.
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

`POST /api/convites-banca/{id}/resposta` recebe `aceitar: true | false`. O serviço confere se o convite é do avaliador logado.

`Tcc.responderConvite()`:
- só responde convite pendente;
- ao aceitar depois que a versão final já foi para a banca, inclui o avaliador em `VersaoFinal.avaliadores`, e ele recebe o trabalho;
- registra `BANCA_CONVITE_ACEITO` ou `BANCA_CONVITE_RECUSADO`.

O orientador e quem convidou são notificados.

### Mudança na US14 (encaminhamento)

`POST /api/tccs/{id}/versao-final/encaminhamento` recebe só `observacoes`. `Tcc.encaminharVersaoFinalParaBanca()` usa os membros da banca (convites aceitos) e exige ao menos um.

---

## 5. US19: avaliar

`PUT /api/tccs/{id}/banca/minha-avaliacao` recebe `nota` e `mensagem`.

`Tcc.registrarAvaliacao()` exige que:
- o TCC esteja em andamento e a versão final, encaminhada à banca;
- quem avalia seja o orientador ou um membro da banca.

`AvaliacaoBanca.registrar()` valida a nota (0 a 10, até uma casa decimal) e a mensagem (obrigatória, até 2000 caracteres). Enquanto não for encerrada, a avaliação pode ser corrigida.

**Quem vê o quê:** cada membro vê a própria nota e mensagem. O orientador vê as dos outros membros depois que cada um encerra. Os avaliadores veem só a situação dos colegas (aguardando, em aberto, encerrada).

---

## 6. US20: encerrar

`POST /api/tccs/{id}/banca/minha-avaliacao/encerramento`.

`Tcc.encerrarAvaliacao()` exige uma avaliação registrada, marca a data e registra `AVALIACAO_ENCERRADA` com a nota. Depois disso, `registrar()` e `encerrar()` são recusados.

O orientador é notificado de cada encerramento. Quando todos encerram (`Tcc.isAvaliacaoDaBancaConcluida()`), ele recebe a **média** (`Tcc.getMediaDaBanca()`, com duas casas).

**Concluir o TCC** (`Tcc.alterarSituacao(CONCLUIDO)`) agora exige a versão final encaminhada **e** a avaliação de toda a banca encerrada. A decisão de concluir ou reprovar continua com o orientador.

---

## 7. Pontos para explicar

- **Agregado:** convites e avaliações pertencem ao TCC. O histórico registra cada passo, e as regras não dependem do controller.
- **Encapsulamento:** `ConviteBanca` e `AvaliacaoBanca` só mudam por métodos de pacote chamados pelo `Tcc`.
- **Enum com comportamento:** `SituacaoConvite.ativo()` diz se o convite ainda ocupa a vaga na banca.
- **Objeto de valor numérico:** a nota é `BigDecimal`, sem erro de arredondamento na média.
- **Concorrência:** as alterações usam `TccRepository.buscarParaAlteracao()` (bloqueio de escrita). Duas respostas ao mesmo convite são processadas em sequência.
- **Compatibilidade:** os avaliadores escolhidos direto no encaminhamento, antes da Sprint 7, continuam contando como membros (`Tcc.membroDaBanca()`). `AjusteEsquemaBanco` remove a restrição antiga de tipos de evento da tabela `notificacao`.

---

## 8. Como demonstrar

Veja o *Roteiro de demonstração — Sprint 7* no [README](README.md).

`BancaTest` cobre as regras de domínio (convites, respostas, notas, encerramento e média). `FluxoSprint7Test` percorre a API do começo ao fim:
1. cadastra um TCC;
2. convida, aceita, recusa, faz um membro convidar e cancela um convite;
3. encaminha, avalia com notas inválidas e válidas e encerra;
4. confere a média e conclui o TCC.
