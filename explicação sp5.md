# Sprint 5: explicação do código

**User stories implementadas:**
- **US01 — Gerenciar TCC:**
  - Professor cadastra o TCC de um aluno (aluno, tema e data de início).
  - Professor edita o tema e a situação do TCC (em andamento, concluído ou cancelado).
- **US02 — Visualizar alunos orientados:** Professor visualiza seus alunos orientados, com filtro por situação e destaque para as pendências.

---

## 1. Visão geral: o caminho de uma ação

As camadas são as mesmas das sprints anteriores:

```
Tela (React) → Controller → Service → Domínio → Repository → PostgreSQL
```

| Camada | Arquivos da Sprint 5 | Responsabilidade |
|---|---|---|
| Controller | `GestaoTccController` | Recebe a requisição HTTP e devolve JSON |
| Service | `GestaoTccService` | Verifica o perfil e o orientador, aplica a regra "um TCC em andamento por aluno" e notifica o aluno |
| Domínio | `Tcc` (`cadastrar`, `alterarTema`, `alterarSituacao`) | Guarda as regras de negócio |
| Repository | `AlunoRepository` (novo), `TccRepository` | Consultas ao banco |
| DTO | `CadastroTccRequest`, `EdicaoTccRequest`, `AlunoResumoDTO`, `TccResumoDTO` | O que entra e sai da API |

---

## 2. US01: Professor cadastra o TCC de um aluno

**Requisição:** `POST /api/tccs` com `alunoId`, `tema` e `dataInicio`.
A tela busca antes `GET /api/alunos-sem-tcc` para montar a lista de alunos que podem receber um TCC.

### O service (`GestaoTccService.cadastrar`)

```java
ProfessorOrientador orientador = orientadorLogado(usuarioId);
Aluno aluno = alunoRepository.findById(request.alunoId())
        .orElseThrow(() -> new RecursoNaoEncontradoException("Aluno não encontrado."));
if (tccRepository.existsByAlunoIdAndSituacao(aluno.getId(), SituacaoTcc.EM_ANDAMENTO)) {
    throw new RegraNegocioException("Este aluno já tem um TCC em andamento.");
}

Tcc tcc = Tcc.cadastrar(request.tema(), request.dataInicio(), aluno, orientador, hoje());
tccRepository.save(tcc);
notificacaoService.notificar(aluno, orientador.getNome() + " cadastrou o seu TCC: ...", tcc.getId());
```

### O domínio (`Tcc.cadastrar`): um método fábrica

```java
public static Tcc cadastrar(String tema, LocalDate dataInicio, Aluno aluno,
                            ProfessorOrientador orientador, LocalDate hoje) {
    String temaValido = validarTema(tema);            // obrigatório, até 300 caracteres
    if (dataInicio == null)
        throw new RegraNegocioException("Informe a data de início do TCC.");
    if (dataInicio.isAfter(hoje))
        throw new RegraNegocioException("A data de início não pode estar no futuro.");
    return new Tcc(temaValido, dataInicio, aluno, orientador);
}
```

**Pontos para explicar:**
- **Método fábrica (factory method):** em vez de chamar o construtor direto, o código chama `Tcc.cadastrar(...)`, que valida antes de criar. Assim não existe TCC inválido no sistema.
- **Onde cada regra fica:**
  - "Tema obrigatório" e "data não pode ser futura" dependem só dos dados, então ficam no **domínio**.
  - "Um aluno só pode ter um TCC em andamento" precisa **consultar o banco**, então fica no **service**, usando `existsByAlunoIdAndSituacao`, um método que o Spring Data gera só pelo nome.
- O professor logado vira o orientador automaticamente. O `instanceof` com *pattern matching* garante que ele é mesmo um `ProfessorOrientador`:
  ```java
  if (!(usuario instanceof ProfessorOrientador orientador)) throw ...
  ```
- O próprio construtor do `Tcc` já registra o evento `TCC_CADASTRADO` no histórico.

### Lista de alunos sem TCC (`AlunoRepository`)

```java
@Query("select a from Aluno a where not exists ("
        + "select t from Tcc t where t.aluno = a and t.situacao = :situacao) order by a.nome")
List<Aluno> listarSemTccNaSituacao(@Param("situacao") SituacaoTcc situacao);
```
Uma consulta JPQL com `not exists`: traz só os alunos que não têm TCC em andamento. Um aluno cujo TCC foi cancelado volta a aparecer.

---

## 3. US01: Professor edita o tema e a situação

**Requisição:** `PUT /api/tccs/{id}` com `tema`, `situacao` e `motivo`.

### Tema (`Tcc.alterarTema`)

```java
public void alterarTema(String novoTema, LocalDateTime momento) {
    garantirEmAndamento();
    String temaValido = validarTema(novoTema);
    if (temaValido.equals(tema)) return;            // nada mudou: não suja o histórico
    registrarEvento(TipoEvento.TEMA_ALTERADO,
            "Tema alterado de \"" + tema + "\" para \"" + temaValido + "\"", orientador, momento);
    this.tema = temaValido;
}
```

### Situação (`Tcc.alterarSituacao`): as transições permitidas

```
                 concluir (exige versão final na banca)
EM_ANDAMENTO ───────────────────────────────▶ CONCLUIDO
     │  ▲                                         │
     │  │ reabrir (exige motivo)                  │
     │  └─────────────────────────────────────────┘
     │  ▲
     │  │ reabrir (exige motivo)
     ▼  │
  CANCELADO   (cancelar exige motivo)
```

```java
switch (nova) {
    case CONCLUIDO -> {
        garantirEmAndamento();
        if (getSituacaoVersaoFinal() != SituacaoVersaoFinal.ENCAMINHADA_BANCA)
            throw new RegraNegocioException(
                "Só é possível concluir o TCC depois que a versão final for encaminhada à banca.");
        registrarEvento(TipoEvento.TCC_CONCLUIDO, ...);
    }
    case CANCELADO -> {
        garantirEmAndamento();
        exigirMotivo(motivoLimpo, "cancelar");
        registrarEvento(TipoEvento.TCC_CANCELADO, "TCC cancelado: " + motivoLimpo, ...);
    }
    case EM_ANDAMENTO -> {
        exigirMotivo(motivoLimpo, "reabrir");
        registrarEvento(TipoEvento.TCC_REABERTO, "TCC reaberto: " + motivoLimpo, ...);
    }
}
this.situacao = nova;
```

**Pontos para explicar:**
- **Encapsulamento:** não existe `setSituacao()`. A situação só muda por `alterarSituacao()`, que valida a transição e registra no histórico.
- **Conexão com as sprints anteriores:** concluir o TCC depende da versão final ter ido para a banca, que é a US14 da Sprint 3. Ou seja, o domínio garante a ordem certa do processo.
- **Efeito em cascata:** com o TCC cancelado ou concluído, as regras que já existiam passam a bloquear tudo, porque `Entrega` também chama `tcc.garantirEmAndamento()`:
  ```java
  public void garantirQuePermiteEnvio() {
      tcc.garantirEmAndamento();   // Sprint 5
      ...
  }
  ```
  Assim o aluno não envia arquivos, o professor não solicita nem revisa entregas e a versão final não é enviada. Tudo isso vem de uma regra só, em um lugar só.
- **Reabrir:** o service confere antes se o aluno já não tem **outro** TCC em andamento. É mais uma regra que precisa do banco.
- **Enum `TipoEvento`:** ganhou `TEMA_ALTERADO`, `TCC_CONCLUIDO`, `TCC_CANCELADO` e `TCC_REABERTO`, e o histórico mostra cada um com um ícone próprio.

---

## 4. US02: Professor visualiza seus alunos orientados

**Requisição:** `GET /api/orientandos`. A resposta é uma lista de `TccResumoDTO`.

O DTO ganhou três campos:
```java
int atrasadas = (int) entregas.stream().filter(entrega -> entrega.isAtrasada(hoje)).count();
// "pendência" = algo esperando uma ação do orientador
boolean comPendencias = tcc.isEmAndamento()
        && (emRevisao > 0 || tcc.getSituacaoVersaoFinal() == SituacaoVersaoFinal.ENVIADA_AO_ORIENTADOR);
```
O terceiro campo é a `dataInicio`.

**Na tela (`Orientandos.jsx`):**
- **Filtros:** *Todos*, *Com pendências*, *Em andamento*, *Concluídos* e *Cancelados*, cada um com a quantidade. Cada filtro é uma função:
  ```js
  { id: 'pendencias', rotulo: 'Com pendências', aceita: (t) => t.comPendencias },
  ```
- **Busca** por nome, matrícula ou tema.
- **Ordenação:** primeiro os que têm pendências, depois os em andamento, depois os encerrados. Dentro de cada grupo, a ordem é alfabética.
- **Destaque:** quem precisa de ação aparece com a borda laranja e o selo **"Precisa da sua ação"**. Os cards também mostram as etiquetas "N aguardando revisão", "Versão final para encaminhar" e "N atrasada(s)".
- **Métricas no topo:** TCCs em andamento, entregas aguardando revisão, versões finais para encaminhar e entregas atrasadas.

**Por que filtrar na tela e não no banco?** Um professor orienta cerca de 20 alunos. Com tão poucos registros, a lista vem inteira de uma vez e os filtros trocam na hora, sem ir ao servidor, e ainda dá para mostrar a quantidade de cada filtro.

---

## 5. Front-end

- `Orientandos.jsx`: filtros, busca, destaque de pendências e o botão **Cadastrar TCC**.
- `CadastrarTccModal.jsx`: lista de alunos sem TCC (`GET /api/alunos-sem-tcc`), tema e data de início, que já vem preenchida com hoje e não aceita data futura.
- `EditarTccModal.jsx`:
  - campo de tema e três opções de situação;
  - o campo de motivo aparece quando é preciso;
  - ao tentar concluir sem banca, avisa antes de enviar.
- `TccProfessor.jsx`: botão **Editar TCC** e aviso quando o TCC está concluído ou cancelado. Nesses casos também esconde *Solicitar entrega*, *Revisar entrega* e *Encaminhar para a banca*.
- Telas do aluno: mostram o aviso "Seu TCC foi cancelado/concluído" e deixam a tabela de entregas só para consulta.

---

## 6. Detalhe técnico: o banco PostgreSQL e o enum novo

O Hibernate cria a coluna `tipo_evento` da tabela `historico` com uma restrição CHECK que lista os valores do enum **no dia em que a tabela foi criada**. Com `ddl-auto=update`, ele não atualiza essa restrição, então um banco já existente recusaria os eventos novos desta sprint.

A classe `AjusteEsquemaBanco` remove essa restrição ao iniciar o sistema:
```java
jdbc.execute("ALTER TABLE historico DROP CONSTRAINT IF EXISTS historico_tipo_evento_check");
```
Assim ninguém do grupo precisa apagar o banco. Se a restrição não existir, o comando não faz nada.

---

## 7. Testes

- `GestaoTccTest`: 8 testes de domínio, sem banco. Cobrem:
  - tema e data de início;
  - mudança de tema;
  - cancelar sem motivo;
  - TCC cancelado bloqueando entregas e envios;
  - concluir sem banca e com banca;
  - reabrir.
- `FluxoSprint5Test`: 2 testes de integração pela API com PostgreSQL. Cobrem:
  - o ciclo cadastrar → editar tema → recusar conclusão → cancelar → bloquear entrega → reabrir;
  - o ciclo cadastrar → versão final → pendência na lista → banca → concluir;
  - as permissões (outra orientadora não edita).

Ao todo, o projeto tem **45 testes**: 34 de domínio e 11 de integração.

---

## Perguntas que ela pode fazer

- **Por que um método fábrica em vez do construtor?** Porque o construtor também é usado pelos dados de exemplo, e o método fábrica deixa claro que, a partir da tela, todo TCC passa pelas validações.
- **Por que a regra "um TCC em andamento por aluno" está no service e não no domínio?** Porque, para saber disso, é preciso consultar os outros TCCs no banco. Um objeto `Tcc` sozinho não conhece os outros.
- **O que acontece com as entregas quando o TCC é cancelado?** Elas ficam guardadas, com o histórico, mas nada novo é aceito, porque `Entrega` verifica `tcc.garantirEmAndamento()`. Se o TCC for reaberto, tudo volta a funcionar.
- **Por que concluir exige a banca?** Para seguir a ordem real do processo: o TCC só termina depois que a versão final é avaliada.
