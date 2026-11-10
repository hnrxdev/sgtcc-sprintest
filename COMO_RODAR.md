# Como rodar o SGTCC na sua máquina (do zero)

Guia para quem só tem o link do repositório no GitHub. Funciona em **Windows, Linux e macOS**.

O sistema tem três partes, e as três precisam estar rodando ao mesmo tempo:

| Parte | Tecnologia | Endereço |
|---|---|---|
| Banco de dados | PostgreSQL | `localhost:5432` |
| Back-end (API) | Java 17 + Spring Boot | http://localhost:8080 |
| Front-end (telas) | React + Vite | http://localhost:5173 ← é este que você abre no navegador |

---

## 1. O que instalar (uma vez só)

| Programa | Versão | Para quê | Como conferir |
|---|---|---|---|
| **Git** | qualquer | baixar o projeto | `git --version` |
| **JDK** (Java) | 17 ou mais nova | rodar o back-end | `javac -version` |
| **Node.js** | 20 ou mais nova | rodar o front-end | `node -v` |
| **PostgreSQL** | 14 ou mais nova | banco de dados | `psql --version` |

**O Maven não precisa ser instalado.** O projeto traz o `mvnw` (Maven Wrapper), que baixa o Maven sozinho na primeira vez.

### Windows
1. **Git:** https://git-scm.com/download/win (avançar em tudo).
2. **JDK:** https://adoptium.net. Baixe o *Temurin 21 (LTS)* e marque a opção **"Set JAVA_HOME"** durante a instalação.
3. **Node.js:** https://nodejs.org. Baixe a versão **LTS**.
4. **PostgreSQL:** https://www.postgresql.org/download/windows/ (instalador da EDB).
   - Quando o instalador pedir a senha do usuário `postgres`, use **`postgres`**. Assim você não precisa mudar nada no projeto.
   - Deixe a porta **5432**.
   - O instalador também traz o **pgAdmin**, um programa visual para ver o banco.

### Linux (Fedora)
```bash
sudo dnf install git java-21-openjdk-devel nodejs postgresql-server
sudo postgresql-setup --initdb
# o Fedora vem configurado para não aceitar senha; isto libera o login com senha:
sudo sed -i 's/ident$/scram-sha-256/' /var/lib/pgsql/data/pg_hba.conf
sudo systemctl start postgresql
sudo -u postgres psql -c "ALTER USER postgres PASSWORD 'postgres';"
```

### Linux (Ubuntu / Debian / Mint)
```bash
sudo apt update
sudo apt install git openjdk-21-jdk nodejs npm postgresql
sudo systemctl start postgresql
sudo -u postgres psql -c "ALTER USER postgres PASSWORD 'postgres';"
```
Se o `node -v` mostrar uma versão menor que 20, instale o Node pelo site https://nodejs.org ou pelo `nvm`.

### macOS (com Homebrew)
```bash
brew install git openjdk@21 node postgresql@16
brew services start postgresql@16
createuser -s postgres
psql -U postgres -c "ALTER USER postgres PASSWORD 'postgres';"
```

---

## 2. Criar o banco (uma vez só)

O projeto usa um banco chamado **`sgtcc`**, com usuário **`postgres`** e senha **`postgres`**. Você só precisa criar o banco vazio. **As tabelas são criadas sozinhas** quando o back-end sobe.

**Windows:** abra o **pgAdmin**, clique com o botão direito em *Databases* → *Create* → *Database...*, digite `sgtcc` e salve.
Ou, no *SQL Shell (psql)* que veio com o PostgreSQL:
```sql
CREATE DATABASE sgtcc;
```

**Linux:**
```bash
sudo -u postgres createdb sgtcc
```

**macOS:**
```bash
createdb -U postgres sgtcc
```

### E se a minha senha do PostgreSQL não for `postgres`?
Abra `backend/src/main/resources/application.properties` e troque estas linhas:
```properties
spring.datasource.username=postgres
spring.datasource.password=postgres
```
**Não faça commit dessa mudança**, porque ela é só da sua máquina. Se fizer, a senha de todo mundo vai mudar.

---

## 3. Baixar o projeto

```bash
git clone https://github.com/carminatii/SGTCC_POO2.git
cd SGTCC_POO2
```

---

## 4. Rodar o back-end (terminal 1)

**Linux / macOS:**
```bash
cd backend
chmod +x mvnw        # só na primeira vez
./mvnw spring-boot:run
```

**Windows (PowerShell ou Prompt de Comando):**
```bat
cd backend
.\mvnw.cmd spring-boot:run
```

- A **primeira vez demora alguns minutos**, porque o wrapper baixa o Maven e todas as bibliotecas do Spring.
- Está pronto quando aparecer `Started SgtccApplication` no terminal.
- **Deixe esse terminal aberto.** Se fechar, o back-end para.

---

## 5. Rodar o front-end (terminal 2)

Abra **outro** terminal na pasta do projeto:
```bash
cd frontend
npm install          # só na primeira vez (ou quando alguém mudar o package.json)
npm run dev
```

Abra **http://localhost:5173** no navegador.

---

## 6. Entrar no sistema

Todos os usuários de exemplo usam a senha **`123456`**:

| Perfil | Matrícula | Nome |
|---|---|---|
| Aluno | `202310001` | Feliphe (entregas em todas as situações) |
| Aluno | `202310002` | Ana (versão final com o orientador) |
| Aluno | `202310003` | Lucas (versão final já na banca) |
| Aluno | `202310004` | Rafael (TCC no começo, bom para testar a Sprint 4) |
| Orientador | `prof001` | Jorge (orientador dos alunos acima) |
| Orientador | `prof002` | Marina |
| Avaliador | `aval001`, `aval002`, `aval003` | Banca |

---

## 7. Como o banco funciona

Resumo: **cada pessoa tem o próprio banco, na própria máquina.** O banco **não vai para o GitHub**. Só o código vai.

**Na primeira vez que o back-end sobe:**
1. O Hibernate (a parte do Spring que conversa com o banco) lê as classes de `domain/` (`Tcc`, `Entrega`, `Usuario`...) e **cria as tabelas** no banco `sgtcc`.
2. Como o banco está vazio, a classe `DadosDeExemplo` **cadastra os usuários, TCCs e entregas de exemplo**.

**Nas próximas vezes:**
- As tabelas já existem e os dados ficam salvos. O que você cadastrou continua lá.
- Os dados de exemplo **não** são cadastrados de novo, porque o banco não está vazio.
- Se alguém do grupo acrescentar um campo novo numa classe de `domain/`, o Hibernate **acrescenta a coluna** sozinho (`ddl-auto=update`).

**Por isso:**
- O que você cadastra na sua máquina **não aparece na máquina dos colegas**, e vice-versa. Na apresentação, use uma máquina só.
- Os **arquivos enviados** (PDFs das entregas) ficam na pasta `backend/uploads/`, que também **não vai para o GitHub** (está no `.gitignore`).

### Quero zerar o banco e voltar aos dados de exemplo
Apague e recrie o banco, depois suba o back-end de novo.

**Linux:**
```bash
sudo -u postgres dropdb sgtcc
sudo -u postgres createdb sgtcc
```

**Windows (SQL Shell / pgAdmin):**
```sql
DROP DATABASE sgtcc;
CREATE DATABASE sgtcc;
```

Para tirar também os arquivos enviados, apague a pasta `backend/uploads/`.

### Atenção: rodar os testes apaga os dados
```bash
cd backend
./mvnw test          # Windows: .\mvnw.cmd test
```
Os testes automatizados usam o mesmo banco `sgtcc`. Eles **apagam as tabelas** para começar sempre dos mesmos dados.

- Rode os testes com o back-end **parado**.
- Na próxima vez que o back-end subir, as tabelas e os dados de exemplo são recriados sozinhos.

---

## 8. Deu erro? Problemas comuns

| Mensagem | Causa | Solução |
|---|---|---|
| `Connection to localhost:5432 refused` | O PostgreSQL não está ligado | Windows: abra *Serviços* e inicie o `postgresql-x64-...`. Linux: `sudo systemctl start postgresql` |
| `banco de dados "sgtcc" não existe` / `database "sgtcc" does not exist` | O banco não foi criado | Veja o passo 2 |
| `autenticação do tipo senha falhou` / `password authentication failed` | A senha não é `postgres` | Troque a senha no `application.properties` (passo 2) ou mude a senha do usuário no PostgreSQL |
| `Ident authentication failed` (Fedora) | O Fedora bloqueia login com senha | Rode a linha do `sed` da instalação no Fedora e depois `sudo systemctl restart postgresql` |
| `./mvnw: Permission denied` / `is not an executable file` | O arquivo veio sem permissão de execução | `chmod +x mvnw` |
| `JAVA_HOME is not set` / `java: command not found` | O JDK não está instalado ou não está no PATH | Reinstale o JDK marcando "Set JAVA_HOME" (Windows) e abra um terminal novo |
| `Port 8080 was already in use` | O back-end já está rodando em outro terminal | Feche o outro terminal ou pare o processo |
| A tela abre mas aparece *"Não foi possível conectar ao servidor"* | O back-end não está rodando | Suba o back-end (passo 4) e espere aparecer `Started SgtccApplication` |
| `npm: command not found` | O Node.js não está instalado | Instale pelo site nodejs.org e abra um terminal novo |
| O `mvnw.cmd` não funciona no Windows | Raro, mas pode acontecer | Instale o Maven (https://maven.apache.org/download.cgi) e use `mvn spring-boot:run`, ou abra a pasta `backend` no IntelliJ IDEA e rode a classe `SgtccApplication` |

---

## Resumo rápido (depois que tudo está instalado)

```bash
# 1. ligue o PostgreSQL (se ele não liga sozinho com o computador)
# 2. terminal 1:
cd backend && ./mvnw spring-boot:run
# 3. terminal 2:
cd frontend && npm run dev
# 4. abra http://localhost:5173
```
