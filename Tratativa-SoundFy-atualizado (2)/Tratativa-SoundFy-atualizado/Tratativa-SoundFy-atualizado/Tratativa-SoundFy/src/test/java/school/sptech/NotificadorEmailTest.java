package school.sptech;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class NotificadorEmailTest {
    @Test
    void montaVersoesTextoEHtmlComDadosReaisEEscapados() {
        Email email = new Email(chave -> Map.of("EMAIL_NOTIFICATIONS_ENABLED", "true", "SMTP_HOST", "smtp.example.com", "SMTP_PORT", "587", "SMTP_FROM", "soundfy@example.com").get(chave));
        NotificadorEmail notificador = new NotificadorEmail(null, email);
        List<Tendencia> tendencias = List.of(
            new Tendencia(Tendencia.Tipo.ARTISTA, "A&B <Live>", "Sudeste", 1, "Artista em alta")
        );
        String texto = notificador.montarTexto(tendencias);
        String html = notificador.montarHtml(tendencias);
        assertTrue(texto.contains("A&B <Live>"));
        assertTrue(html.contains("A&amp;B &lt;Live&gt;"));
        assertFalse(html.contains("Artista Exemplo"));
        assertTrue(notificador.montarAssunto(tendencias).startsWith("SoundFy:"));
    }

    @Test
    void naoMontaAssuntoComQuebraDeLinha() {
        Email email = new Email(chave -> Map.of("EMAIL_NOTIFICATIONS_ENABLED", "true", "SMTP_HOST", "smtp.example.com", "SMTP_PORT", "587", "SMTP_FROM", "soundfy@example.com").get(chave));
        NotificadorEmail notificador = new NotificadorEmail(null, email);
        String assunto = notificador.montarAssunto(List.of(new Tendencia(Tendencia.Tipo.ARTISTA, "Nome", "Sul", 1, "linha 1\nlinha 2")));
        assertFalse(assunto.contains("\n"));
    }
}
