package school.sptech;

import io.github.cdimascio.dotenv.Dotenv;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;

import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Properties;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;

public class Email {

    private static final int PORTA_PADRAO = 587;
    private static final int PORTA_SSL = 465;
    private static final String TIMEOUT_MS = "15000";
    private static final Pattern ENDERECO_NO_TEXTO = Pattern.compile("[^\\s<>\"',;]+@[^\\s<>\"',;]+");

    private static Dotenv dotenv;

    private final boolean habilitado;
    private final String motivoDesativado;
    private final String host;
    private final int porta;
    private final String usuario;
    private final String senha;
    private final String remetente;
    private final String destinatarioTeste;
    private final String urlSite;

    public Email() {
        this(Email::lerDoAmbiente);
    }

    Email(UnaryOperator<String> variaveis) {
        String ativado = variaveis.apply("EMAIL_NOTIFICATIONS_ENABLED");
        this.host = limpar(variaveis.apply("SMTP_HOST"));
        this.usuario = limpar(variaveis.apply("SMTP_USERNAME"));
        this.senha = limpar(variaveis.apply("SMTP_PASSWORD"));
        this.remetente = limpar(variaveis.apply("SMTP_FROM"));
        this.destinatarioTeste = limpar(variaveis.apply("EMAIL_TEST_RECIPIENT"));
        this.porta = lerPorta(variaveis.apply("SMTP_PORT"));
        String url = limpar(variaveis.apply("SOUNDFY_URL"));
        this.urlSite = (url != null && (url.startsWith("http://") || url.startsWith("https://"))) ? url : null;

        if (ativado == null || !ativado.trim().equalsIgnoreCase("true")) {
            this.motivoDesativado = "EMAIL_NOTIFICATIONS_ENABLED não está como true";
        } else if (host == null) {
            this.motivoDesativado = "SMTP_HOST não definido";
        } else if (remetente == null) {
            this.motivoDesativado = "SMTP_FROM não definido";
        } else if (porta <= 0) {
            this.motivoDesativado = "SMTP_PORT inválida";
        } else if ((usuario == null) != (senha == null)) {
            this.motivoDesativado = "SMTP_USERNAME e SMTP_PASSWORD devem ser preenchidos juntos";
        } else {
            this.motivoDesativado = null;
        }
        this.habilitado = motivoDesativado == null;
    }

    public boolean estaHabilitado() {
        return habilitado;
    }

    public String getMotivoDesativado() {
        return motivoDesativado;
    }

    public String getDestinatarioTeste() {
        return destinatarioTeste;
    }

    public String getUrlSite() {
        return urlSite;
    }

    public boolean testarConexao() {
        if (!habilitado) {
            return false;
        }
        try (Transport transport = criarSessao().getTransport("smtp")) {
            transport.connect(host, porta, usuario, senha);
            return true;
        } catch (Exception e) {
            System.out.println("AVISO: falha ao conectar no SMTP: " + descrever(e));
            return false;
        }
    }

    public boolean enviar(String destinatario, String assunto, String texto, String html) {
        return enviarParaVarios(List.of(destinatario), assunto, texto, html) == 1;
    }

    public int enviarParaVarios(Collection<String> destinatarios, String assunto, String texto, String html) {
        if (!habilitado || destinatarios == null || destinatarios.isEmpty()) {
            return 0;
        }

        int enviados = 0;
        int falhas = 0;
        Session sessao = criarSessao();

        try (Transport transport = sessao.getTransport("smtp")) {
            transport.connect(host, porta, usuario, senha);

            for (String destinatario : destinatarios) {
                try {
                    MimeMessage mensagem = montarMensagem(sessao, destinatario, assunto, texto, html);
                    transport.sendMessage(mensagem, mensagem.getAllRecipients());
                    enviados++;
                } catch (Exception e) {
                    falhas++;
                    System.out.println("AVISO: e-mail não enviado a um destinatário: " + descrever(e));
                }
            }
        } catch (Exception e) {
            System.out.println("AVISO: falha na conexão SMTP, envio interrompido: " + descrever(e));
        }

        if (falhas > 0) {
            System.out.println("AVISO: " + falhas + " e-mail(s) com falha de envio");
        }
        return enviados;
    }

    private MimeMessage montarMensagem(Session sessao, String destinatario, String assunto,
                                       String texto, String html) throws MessagingException {
        MimeMessage mensagem = new MimeMessage(sessao);
        mensagem.setFrom(new InternetAddress(remetente));
        mensagem.setRecipient(Message.RecipientType.TO, new InternetAddress(destinatario, true));
        mensagem.setSubject(assunto.replaceAll("[\\r\\n]+", " "), "UTF-8");
        mensagem.setSentDate(new Date());

        MimeMultipart alternativas = new MimeMultipart("alternative");

        MimeBodyPart parteTexto = new MimeBodyPart();
        parteTexto.setText(texto, "UTF-8");
        alternativas.addBodyPart(parteTexto);

        if (html != null && !html.isBlank()) {
            MimeBodyPart parteHtml = new MimeBodyPart();
            parteHtml.setContent(html, "text/html; charset=UTF-8");
            alternativas.addBodyPart(parteHtml);
        }

        mensagem.setContent(alternativas);
        mensagem.saveChanges();
        return mensagem;
    }

    private Session criarSessao() {
        Properties props = new Properties();
        props.put("mail.smtp.host", host);
        props.put("mail.smtp.port", String.valueOf(porta));
        props.put("mail.smtp.auth", String.valueOf(usuario != null));
        props.put("mail.smtp.connectiontimeout", TIMEOUT_MS);
        props.put("mail.smtp.timeout", TIMEOUT_MS);
        props.put("mail.smtp.writetimeout", TIMEOUT_MS);

        if (porta == PORTA_SSL) {
            props.put("mail.smtp.ssl.enable", "true");
            props.put("mail.smtp.ssl.checkserveridentity", "true");
        } else {
            props.put("mail.smtp.starttls.enable", "true");
            props.put("mail.smtp.ssl.checkserveridentity", "true");
        }
        return Session.getInstance(props);
    }

    static String descrever(Exception e) {
        return e.getClass().getSimpleName() + ": " + ocultarEnderecos(e.getMessage());
    }

    static String ocultarEnderecos(String texto) {
        if (texto == null) {
            return "(sem detalhes)";
        }
        return ENDERECO_NO_TEXTO.matcher(texto).replaceAll("[e-mail oculto]");
    }

    private static String lerDoAmbiente(String chave) {
        String valor = System.getenv(chave);
        if (valor != null && !valor.isBlank()) return valor;
        try {
            if (dotenv == null) dotenv = Dotenv.configure().ignoreIfMissing().load();
            return dotenv.get(chave);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static String limpar(String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.trim();
    }

    private static int lerPorta(String valor) {
        if (valor == null || valor.isBlank()) {
            return PORTA_PADRAO;
        }
        try {
            int porta = Integer.parseInt(valor.trim());
            return (porta > 0 && porta <= 65535) ? porta : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
