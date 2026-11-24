# Sprint 6: explicação do código

**User stories implementadas:**
- **US12 — Transferir orientação:** o professor transfere a orientação de um aluno para outro orientador e registra o motivo da troca.
- **US13 — Consultar o histórico após a troca:** o novo orientador consulta as entregas, os pareceres, as correções e os arquivos do TCC.
- **Avisar o aluno da troca:** o aluno recebe a notificação e vê quem é o orientador atual do TCC.

---

## 1. Visão geral: o caminho de uma ação

```
Tela (React) → Controller → Service → Domínio → Repository → PostgreSQL
```

| Camada | Arquivos da Sprint 6 | Responsabilidade |
|---|---|---|
| Front-end | `TccProfessor`, `TransferirOrientacaoModal`, `Timeline`, `ListaEnvios`, `Notificacoes`, `Historico`, `CabecalhoTcc` | Confirma a troca, exibe o histórico com acesso a entregas e revisões e abre o TCC relacionado ao aviso |
| Controller | `GestaoTccController` | Lista os destinos e recebe o pedido de transferência |
| Service | `GestaoTccService`, `TccService`, `NotificacaoService` | Valida a troca, autoriza o acesso ao TCC e persiste os avisos |
| Domínio | `Tcc`, `TipoEvento`, `Notificacao` | Mantém o vínculo da orientação, o evento do histórico e os avisos associados à troca |
| Repository | `UsuarioRepository`, `TccRepository` | Busca outros orientadores e bloqueia a linha do TCC durante a alteração |
| DTO | `OrientadorResumoDTO`, `TransferenciaOrientacaoRequest`, `TccDetalheDTO`, `NotificacaoDTO` | Define os dados da transferência, do TCC e da notificação |

---

## 2. US12: Professor transfere a orientação

**Requisições:**
- `GET /api/tccs/{id}/orientadores-disponiveis` retorna o id, o nome e a matrícula dos outros orientadores.
- `POST /api/tccs/{id}/transferencia-orientacao` recebe `novoOrientadorId` e `motivo` e retorna `204 No Content` após a gravação.

### O service (`GestaoTccService.transferirOrientacao`)

O serviço confere se o professor logado é o orientador atual e se o destino tem perfil de orientador. O bloqueio de escrita no TCC faz com que dois pedidos para o mesmo trabalho sejam processados em sequência. Depois que o primeiro confirma a troca, um pedido do antigo orientador é recusado.

### O domínio (`Tcc.transferirOrientacao`)

O método exige outro orientador e um motivo de até 1000 caracteres. Registra o evento `ORIENTACAO_TRANSFERIDA` com os nomes dos professores, o motivo e a data antes de atualizar o vínculo. Assim, o professor que fez a troca aparece como autor do registro.

**Pontos para explicar:**
- **Encapsulamento:** a mudança do vínculo e o registro no histórico acontecem no mesmo método de domínio.
- **Transação:** a alteração, o evento e as duas notificações são gravados juntos.
- **Agregado:** as entregas, a versão final e os registros anteriores pertencem ao TCC. O novo orientador abre o mesmo trabalho com todos esses dados.
- **Permissões:** a consulta de orientandos e o acesso ao TCC usam o vínculo atual. Assim que a troca é confirmada, o trabalho aparece para quem assumiu a orientação.

---

## 3. US13: Novo orientador acessa o histórico do TCC

`GET /api/tccs/{id}/historico` devolve a linha do tempo do mesmo TCC, com os autores originais. `GET /api/tccs/{id}` devolve as entregas com os envios e a revisão de cada versão. A revisão inclui o parecer, as correções solicitadas e os dados do documento revisado, quando houver.

**Pontos para explicar:**
- **Permissão de leitura:** `TccService.buscarComAcesso()` usa o orientador atual. A mesma checagem protege os downloads de arquivos enviados e revisados.
- **Dados do TCC:** o botão *Ver entregas e revisões* leva à seção de entregas. O componente `ListaEnvios` apresenta as versões, os pareceres e as correções com os links de download.
- **Privacidade:** o aluno mantém acesso aos próprios rascunhos. O professor recebe as versões enviadas para revisão.

---

## 4. Aluno recebe o aviso e vê o orientador atual

`GestaoTccService.transferirOrientacao()` grava para o aluno uma notificação com o nome do novo orientador, o identificador do TCC e o tipo `ORIENTACAO_TRANSFERIDA`. O sininho usa esse tipo para abrir o histórico do TCC vinculado. Os avisos de troca gravados antes desse campo continuam abrindo o histórico.

O painel do aluno consulta `GET /api/meu-tcc`. Ao abrir o aviso, a tela consulta `GET /api/tccs/{id}` e exibe, no `CabecalhoTcc`, o nome que vem do vínculo de orientação atual. O histórico conserva o motivo da troca e os nomes dos professores envolvidos naquele evento.

---

## 5. Como demonstrar

1. Entre como `prof001` (senha `123456`) e abra o TCC de Feliphe em *Meus orientandos*. Ele já tem entregas revisadas nos dados de exemplo.
2. Clique em *Transferir orientação*, selecione Marina (`prof002`) e escreva o motivo. Sem motivo, a confirmação fica desabilitada.
3. Confirme a troca e veja a lista de Jorge sem o TCC transferido.
4. Entre como Marina, abra o TCC, confira o evento no *Histórico do TCC* e clique em *Ver entregas e revisões* para consultar os envios e as correções anteriores.
5. Entre como Feliphe (`202310001`), confira o nome de Marina no painel e abra a notificação para ver o orientador atual e o motivo da troca.

`FluxoSprint6Test` cadastra um TCC, solicita e revisa uma entrega com correções e um PDF, transfere a orientação e verifica o acesso aos registros e aos arquivos. O teste também confere o nome do novo orientador no TCC do aluno e o aviso de troca.
