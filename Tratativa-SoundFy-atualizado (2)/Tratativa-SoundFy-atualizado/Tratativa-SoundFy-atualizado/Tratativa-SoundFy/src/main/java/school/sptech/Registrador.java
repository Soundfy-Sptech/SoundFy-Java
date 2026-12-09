package school.sptech;

import org.springframework.dao.DataAccessException;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;


public class Registrador {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final int LIMITE_MENSAGEM = 200;
    private static final long PAUSA_SLACK_MS = 1000;

    private final DAO dao;
    private final NotificadorEmail notificadorEmail;
    private final List<Tendencia> tendenciasPendentes = new ArrayList<>();

    public Registrador(DAO dao) {
        this(dao, new NotificadorEmail(dao, new Email()));
    }

    public Registrador(DAO dao, NotificadorEmail notificadorEmail) {
        this.dao = dao;
        this.notificadorEmail = notificadorEmail;
    }

    public void registrar(String tipo, String mensagem) {
        LocalDateTime agora = LocalDateTime.now();
        imprimir(agora, tipo, mensagem);

        try {
            Log log = new Log();
            log.setMensagem(cortar(mensagem));
            log.setDataLog(agora);
            log.setInfo(tipo);

            dao.inserirLog(log);
        } catch (DataAccessException e) {
            imprimir(LocalDateTime.now(), "AVISO", "Não foi possível gravar o log no banco: " + e.getMessage());
        }
    }

    public void notificar(String icone, String mensagem) {
        imprimir(LocalDateTime.now(), "SLACK", mensagem);
        Slack.enviar(icone + " *Soundfy* - " + mensagem);
        aguardar();
    }

    /**
     * Notifica uma tendência no Slack (comportamento de sempre) e a guarda para o e-mail,
     * que é enviado depois, em um único resumo, por {@link #enviarTendenciasPorEmail()}.
     */
    public void acumularTendencia(Tendencia tendencia) {
        registrar("INFO", tendencia.mensagem());
        tendenciasPendentes.add(tendencia);
    }

    public void notificarTendencia(String icone, Tendencia tendencia) {
        notificar(icone, tendencia.mensagem());
        tendenciasPendentes.add(tendencia);
    }

    /**
     * Envia por e-mail as tendências acumuladas. Independente do Slack: qualquer falha aqui
     * (SMTP, banco, configuração) é apenas registrada e nunca interrompe o processamento.
     */
    public void enviarTendenciasPorEmail() {
        if (tendenciasPendentes.isEmpty()) {
            return;
        }
        List<Tendencia> lote = new ArrayList<>(tendenciasPendentes);
        tendenciasPendentes.clear();

        try {
            NotificadorEmail.Resultado resultado = notificadorEmail.notificar(lote);

            if (!resultado.habilitado()) {
                registrar("INFO", "Notificações por e-mail desativadas (configure o SMTP no .env para ativar)");
            } else if (resultado.destinatarios() == 0) {
                registrar("AVISO", "Nenhum destinatário elegível para o e-mail de tendências");
            } else if (resultado.enviados() == resultado.destinatarios()) {
                registrar("OK", "E-mail de tendências enviado a " + resultado.enviados() + " destinatário(s)");
            } else {
                registrar("AVISO", "E-mail de tendências: " + resultado.enviados() + " de "
                        + resultado.destinatarios() + " enviados");
            }
        } catch (Exception e) {
            registrar("AVISO", "Falha ao enviar e-mails de tendências: " + Email.descrever(e));
        }
    }

    private void imprimir(LocalDateTime dataHora, String tipo, String mensagem) {
        System.out.printf("[%s] [%-5s] %s%n", dataHora.format(FORMATO), tipo, mensagem);
    }

    private void aguardar() {
        try {
            Thread.sleep(PAUSA_SLACK_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private String cortar(String mensagem) {
        if (mensagem == null) {
            return "";
        }
        if (mensagem.length() > LIMITE_MENSAGEM) {
            return mensagem.substring(0, LIMITE_MENSAGEM);
        }
        return mensagem;
    }
}