# Sprint 6: explicação do código

**User story implementada:**
- **US12 — Transferir orientação:** o professor transfere a orientação de um aluno para outro orientador e registra o motivo da troca.

---

## 1. Visão geral: o caminho de uma ação

```
Tela (React) → Controller → Service → Domínio → Repository → PostgreSQL
```

| Camada | Arquivos da Sprint 6 | Responsabilidade |
|---|---|---|
| Front-end | `TccProfessor`, `TransferirOrientacaoModal`, `Timeline` | Abre o formulário, confirma a transferência e exibe o registro no histórico |
| Controller | `GestaoTccController` | Lista os destinos e recebe o pedido de transferência |
| Service | `GestaoTccService` | Verifica a permissão, localiza o destino e notifica o aluno e o novo orientador |
| Domínio | `Tcc`, `TipoEvento` | Valida a troca, muda o orientador e registra o evento |
| Repository | `UsuarioRepository`, `TccRepository` | Busca outros orientadores e bloqueia a linha do TCC durante a alteração |
| DTO | `OrientadorResumoDTO`, `TransferenciaOrientacaoRequest` | Define as opções exibidas na tela e os dados enviados na confirmação |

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

## 3. Como demonstrar

1. Entre como `prof001` (senha `123456`) e abra o TCC de Rafael em *Meus orientandos*.
2. Clique em *Transferir orientação*, selecione Marina (`prof002`) e escreva o motivo. Sem motivo, a confirmação fica desabilitada.
3. Confirme a troca e veja a lista de Jorge sem o TCC transferido.
4. Entre como Marina, abra o TCC e confira o evento no *Histórico do TCC*.
5. Entre como Rafael (`202310004`) e abra a notificação para ver o histórico.
