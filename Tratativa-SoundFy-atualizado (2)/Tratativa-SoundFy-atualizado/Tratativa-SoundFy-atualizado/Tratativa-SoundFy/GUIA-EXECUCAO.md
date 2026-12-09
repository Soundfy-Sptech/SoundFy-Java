# Guia de execução local — SoundFy + Tratativa-SoundFy

## 1. Antes de começar

- Instale Node.js LTS, JDK 17 ou superior, Maven 3.8+ e MySQL 8.
- Tenha acesso ao bucket/objeto Excel do S3.
- Não compartilhe nem versione arquivos `.env`. Gere novos segredos se os anteriores foram expostos.
- Os dois projetos precisam apontar para o mesmo banco SoundFy (ou para uma cópia de teste equivalente).

## 2. Banco de dados

Use o banco já existente. O script `src/database/script-soundfy.sql` do SoundFy é um script de criação destrutivo: ele contém `DROP DATABASE`. **Não o execute sobre um banco com dados que deseja preservar.**

A tabela `Usuario` já define `aceitaEmail TINYINT(1) NOT NULL DEFAULT 0`. Confira a existência da coluna no banco em uso:

```sql
SHOW COLUMNS FROM Usuario LIKE 'aceitaEmail';
```

Se a coluna já existir, não rode migração. Se não existir, faça backup e aplique somente:

```sql
ALTER TABLE Usuario
  ADD COLUMN aceitaEmail TINYINT(1) NOT NULL DEFAULT 0;
```

As tabelas de consumo já têm chaves únicas por entidade e região; o Java usa essas chaves para atualizar snapshots sem criar duplicatas. Não foi criada tabela nova nem migração adicional.

## 3. SoundFy (Node.js)

1. Entre na pasta `SoundFy`.
2. Copie `.env.example` para `.env`.
3. Preencha host/porta/banco/usuário/senha do MySQL, `APP_PORT`, `APP_HOST`, `AMBIENTE_PROCESSO` e gere um `ACCOUNT_TOKEN_SECRET` forte.
4. Execute:

```bash
npm install
npm run dev
```

Para iniciar sem modo de desenvolvimento:

```bash
npm start
```

Valide cadastro, login, alteração do consentimento e persistência de `Usuario.aceitaEmail`. O checkbox desmarcado deve resultar em `0`.

## 4. Tratativa-SoundFy (Java)

1. Entre na pasta `Tratativa-SoundFy`.
2. Copie `.env.example` para `.env`.
3. Configure `DB_HOST`, `DB_PORT`, `DB_DATABASE`, `DB_USER`, `DB_PASSWORD`, `AWS_REGION`, `S3_BUCKET` e `S3_ARQUIVO`.
4. Para AWS local, prefira um perfil configurado na AWS CLI. Também é possível usar variáveis de ambiente padrão do SDK. Na EC2, prefira IAM Role; não grave chaves no projeto.
5. Para e-mail de teste, configure `EMAIL_NOTIFICATIONS_ENABLED=true`, `SMTP_HOST=smtp.gmail.com`, `SMTP_PORT=587`, `SMTP_USERNAME`, `SMTP_PASSWORD` (senha de app), `SMTP_FROM` e `EMAIL_TEST_RECIPIENT` com um endereço que você controla.
6. Configure `SLACK_WEBHOOK_URL` se quiser validar o Slack.
7. Antes de enviar para usuários reais, mantenha `EMAIL_TEST_RECIPIENT` definido para um único destinatário de teste e confira o conteúdo. Remova-o somente quando estiver pronta para o envio aos usuários elegíveis. O DAO filtra `aceitaEmail = 1`.

Execute os testes e gere o JAR:

```bash
mvn clean test
mvn clean package
```

Execute manualmente a importação real:

```bash
java -jar target/tratativa-soundfy-1.0-SNAPSHOT.jar
```

O processamento exige acesso real ao S3 e ao MySQL. O teste SMTP isolado (`TesteEmail`) não valida a importação nem o cálculo real de tendências.

## 5. Como o sistema evita duplicidade

- `ConsumoArtista`: chave única por artista/região.
- `ConsumoGenero`: chave única por gênero/região.
- `INSERT ... ON DUPLICATE KEY UPDATE` mantém um snapshot atualizado: se pontuação e ranking forem iguais, não altera; se mudarem, atualiza.
- A aplicação cria uma trava de arquivo no diretório temporário do sistema para impedir duas instâncias simultâneas na mesma máquina.
- E-mail é acionado somente se houver dados novos/atualizados e tendências válidas.

A trava é local à máquina; não coordena processos em hosts diferentes. Para uma implantação com mais de uma EC2, será necessária trava distribuída ou coordenação externa. Para uma única EC2 com systemd, mantenha apenas uma instalação/agendamento.

## 6. Agendamento futuro na EC2

Não configure o agendamento antes de validar a execução manual local. Na EC2, instale JDK 17+, configure as variáveis fora do JAR, use IAM Role para S3 e restrinja acesso aos arquivos de configuração. Depois crie uma unidade `systemd.service` para executar o JAR e um `systemd.timer` diário com fuso horário explicitamente definido. Configure `Persistent=true` para recuperar uma execução perdida após reinicialização e `flock`/a trava da aplicação para impedir concorrência. Guarde logs no journal do systemd.

## 7. Estado desta entrega / testes executados neste ambiente

- Verificação sintática dos arquivos JavaScript com `node --check`: concluída sem erros.
- Inspeção do SQL de origem: coluna de consentimento com default 0 e chaves únicas de consumo confirmadas.
- Maven/JUnit: **não executados neste ambiente**, pois Maven não está instalado. Execute `mvn clean test` no Windows após instalar Maven/JDK.
- Conexão real com MySQL: não executada.
- Acesso real ao S3: não executado.
- Envio SMTP real: não executado nesta revisão.
- Slack real: não executado.
- Build JAR: não executado.

Portanto, os ZIPs são uma versão de código/configuração revisada, mas a integração completa ainda precisa passar pelos testes locais com suas credenciais e serviços. Não habilite envio geral antes dessa validação.
