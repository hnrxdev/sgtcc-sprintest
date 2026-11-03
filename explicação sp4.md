# Sprint 4: explicação do código

**User stories implementadas:**
- **US03:** Professor solicita uma entrega ao aluno.
- **US06:** Professor revisa uma entrega enviada pelo aluno.
- **US07:** Professor solicita correções em uma entrega.
- **US09:** Professor conclui uma entrega após a revisão.

Nesta sprint o banco também passou a ser o **PostgreSQL**.

---

## 1. Visão geral: o caminho de uma ação

Toda ação do professor percorre as mesmas camadas:

```
Tela (React) → Controller → Service → Domínio → Repository → PostgreSQL
```

| Camada | Arquivo da Sprint 4 | Responsabilidade |
|---|---|---|
| Controller | `OrientacaoController` | Recebe a requisição HTTP e devolve JSON |
| Service | `OrientacaoService` | Verifica permissão, coordena a operação e envia as notificações |
| Domínio | `Tcc`, `Entrega`, `Envio`, `Revisao` | Guarda as **regras de negócio** |
| Repository | `EntregaRepository`, `RevisaoRepository` | Acessa o banco (Spring Data JPA) |

A ideia central é que as regras ficam nas classes do domínio, e não no controller ou no service. Isso é **encapsulamento**.

---

## 2. US03: Professor solicita uma entrega

**Requisição:** `POST /api/tccs/{id}/entregas` com título, descrição e prazo.

O **service** (`OrientacaoService`) verifica se o usuário é professor e se é o orientador daquele TCC. Depois chama o domínio:

```java
Entrega entrega = tcc.solicitarEntrega(request.titulo(), request.descricao(),
        request.prazo(), LocalDateTime.now(clock));
```

O **domínio** (`Tcc.java`) valida e cria a entrega:

```java
public Entrega solicitarEntrega(String titulo, String descricao, LocalDate prazo, LocalDateTime momento) {
    garantirEmAndamento();
    if (titulo == null || titulo.isBlank())
        throw new RegraNegocioException("Informe o título da entrega.");
    if (prazo.isBefore(momento.toLocalDate()))
        throw new RegraNegocioException("O prazo da entrega não pode estar no passado.");

    Entrega entrega = new Entrega(this, titulo, descricao, prazo);
    entregas.add(entrega);
    registrarEvento(TipoEvento.ENTREGA_SOLICITADA, "Entrega solicitada: " + titulo, orientador, momento);
    return entrega;
}
```

**Pontos para explicar:**
- Só o `Tcc` cria entregas, porque o construtor de `Entrega` não é público. O `Tcc` é a raiz do agregado: tudo o que acontece com as entregas passa por ele.
- Por isso o histórico é registrado automaticamente e ninguém consegue esquecer de registrar.
- Ao final, o service notifica o aluno.

---

## 3. US06, US07 e US09: revisar, pedir correções e concluir

As três user stories usam **um único endpoint**, porque são a mesma ação, a revisão, com resultados diferentes:

`POST /api/entregas/{id}/revisao` com `resultado` (`APROVADO` ou `CORRECAO_NECESSARIA`), `parecer`, `correcoes` e o `documento` revisado, que é opcional.

### A entrega funciona como uma máquina de estados (enum `SituacaoEntrega`)

```
PENDENTE ──aluno envia──▶ EM_REVISAO ──APROVADO──▶ CONCLUIDA        (US09)
                              │  ▲
             CORRECAO_NECESSARIA  aluno reenvia
                              ▼  │
                       CORRECAO_SOLICITADA                           (US07)
```

O próprio enum diz o que é permitido em cada estado. É um **enum com comportamento**:

```java
public boolean permiteRevisao() {
    return this == EM_REVISAO;
}
```

### As regras da revisão: `Entrega.validarRevisao()`

```java
if (!situacao.permiteRevisao()) {
    String motivo = switch (situacao) {
        case CONCLUIDA -> "Esta entrega já foi concluída.";
        case CORRECAO_SOLICITADA -> "As correções já foram solicitadas. Aguarde o reenvio do aluno.";
        default -> "O aluno ainda não enviou esta entrega para revisão.";
    };
    throw new RegraNegocioException(motivo);
}
if (parecer == null || parecer.isBlank())
    throw new RegraNegocioException("Registre o parecer da revisão.");
if (resultado == CORRECAO_NECESSARIA && (descricaoCorrecao == null || descricaoCorrecao.isBlank()))
    throw new RegraNegocioException("Descreva as correções necessárias.");
```

### O registro da revisão: `Entrega.registrarRevisao()`

O resultado decide o novo estado:

```java
validarRevisao(resultado, parecer, descricaoCorrecao);
Envio envio = getUltimoEnvio().orElseThrow(...);
Revisao revisao = envio.registrarRevisao(resultado, parecer, descricaoCorrecao, arquivoRevisado, momento);

if (resultado == ResultadoRevisao.APROVADO) {
    situacao = SituacaoEntrega.CONCLUIDA;               // US09
    tcc.registrarEvento(TipoEvento.REVISAO_APROVADA, ...);
} else {
    situacao = SituacaoEntrega.CORRECAO_SOLICITADA;     // US07
    tcc.registrarEvento(TipoEvento.CORRECAO_SOLICITADA, ...);
}
```

**Pontos para explicar:**
- A revisão fica ligada ao **envio** (versão 1, versão 2...), e não à entrega. Assim, o histórico de cada versão é preservado.
- Uma `Revisao` pode ter uma `Correcao`, exatamente como no diagrama de classes da Sprint 1.
- O documento revisado é um `ArquivoArmazenado`, um objeto de valor (`@Embeddable`) que já existia desde a Sprint 3 e foi reaproveitado.
- O atributo `situacao` não tem setter público. A única forma de mudar o estado é chamar os métodos de negócio.

---

## 4. Detalhes que vale mencionar

- **Sobrecarga (polimorfismo estático):** existem duas versões de `registrarRevisao`, uma com o documento revisado e outra sem. A versão sem documento foi mantida para o código antigo, como os dados de exemplo, continuar funcionando.
- **Validar antes de gravar o arquivo:** `validarRevisao()` é pública para o service poder validar **antes** de salvar o documento em disco. Assim, uma revisão inválida não deixa arquivo solto na pasta de uploads.
- **Bug encontrado pelos testes:** o service usava `saveAndFlush()`, que faz *merge* e grava uma cópia do objeto, então a API devolvia a entrega nova sem o `id`. O teste de integração pegou isso, e a correção foi usar `flush()`. Mostra que os testes servem para alguma coisa.
- **PostgreSQL:** nesta sprint o banco passou a ser o PostgreSQL no localhost, com as tabelas criadas pelo Hibernate.

---

## 5. Front-end

- `TccProfessor.jsx`: botão **Solicitar entrega** no card de entregas, e botão **Revisar entrega** nas entregas "Em revisão", que ficam destacadas em amarelo.
- `SolicitarEntregaModal.jsx`: formulário com título, descrição e prazo. O título já vem com o próximo número preenchido.
- `RevisarEntregaModal.jsx`: mostra o arquivo do aluno e as opções *Aprovar e concluir* ou *Solicitar correções*. O campo de correções só aparece na segunda opção, e o botão só é liberado quando o formulário está válido.

---

## 6. Testes: 35 passando

- `RevisaoEntregaTest`: 10 testes de domínio, sem banco. Cobrem prazo no passado, revisão sem envio, correção sem descrição, tentativa de concluir duas vezes e o ciclo completo.
- `FluxoSprint4Test`: testes de integração pela API com PostgreSQL. Simulam o professor solicitando, o aluno enviando, o professor pedindo correção com documento, o aluno reenviando e o professor concluindo. Também testam as permissões: outra orientadora e o aluno não podem solicitar entregas.

---

## Perguntas que ela pode fazer

- **Por que as regras ficam no domínio e não no service?** Porque assim a mesma regra vale venha a chamada de onde vier (API, dados de exemplo ou testes), e dá para testar sem banco.
- **Por que um endpoint só para três user stories?** Porque revisar, pedir correção e concluir são a mesma ação com resultados diferentes. Isso evita código repetido.
- **O que impede de concluir uma entrega que não foi enviada?** O `permiteRevisao()` do enum: só entregas `EM_REVISAO` podem ser revisadas.
