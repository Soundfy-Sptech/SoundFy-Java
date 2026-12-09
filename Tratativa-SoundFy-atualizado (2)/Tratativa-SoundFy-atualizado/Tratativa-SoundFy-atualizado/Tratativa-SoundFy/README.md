# Tratativa-SoundFy

Aplicação Java 17/Maven que lê o Excel do Amazon S3, importa rankings no MySQL, calcula tendências e envia alertas ao Slack e e-mail.

## Requisitos
- JDK 17+ e Maven 3.8+
- MySQL acessível
- Acesso AWS ao bucket/objeto S3 (local: perfil AWS/variáveis; EC2: preferir IAM Role)
- Conta Gmail com senha de app, caso vá habilitar SMTP

## Configuração local
1. Copie `.env.example` para `.env` na raiz do projeto Maven.
2. Preencha as variáveis localmente; nunca versione o `.env`. Variáveis do sistema operacional têm precedência sobre `.env`.
3. Garanta que o schema SoundFy já exista e que `Usuario.aceitaEmail` esteja presente com `DEFAULT 0`.
4. Configure o Slack em `SLACK_WEBHOOK_URL`.

## Consentimento e segurança
O DAO seleciona apenas `Usuario.aceitaEmail = 1`. Para validar sem enviar à base de usuários, defina `EMAIL_TEST_RECIPIENT` com um endereço controlado por você. Remova essa variável para envio aos usuários elegíveis. `EMAIL_NOTIFICATIONS_ENABLED` deve permanecer `false` até validar o processamento.

## Executar e testar
```bash
mvn clean test
mvn clean package
java -jar target/tratativa-soundfy-1.0-SNAPSHOT.jar
```
A execução real exige S3 e MySQL acessíveis. O comando `mvn clean test` não substitui esse teste de integração.

## Importação repetida
As tabelas já possuem unicidade por entidade e região. A importação usa `INSERT ... ON DUPLICATE KEY UPDATE`: dados iguais permanecem sem alteração; pontuação/ranking diferentes atualizam o registro existente. A operação é atômica no MySQL. Além disso, um arquivo de trava impede duas execuções simultâneas na mesma máquina. O e-mail só é acionado quando há registros novos ou atualizados e tendências válidas.

## AWS futura
Na EC2, use IAM Role para S3, variáveis externas protegidas para MySQL/SMTP/Slack e um `systemd timer` apenas após validar a execução manual. Não inclua `.env` no JAR.
