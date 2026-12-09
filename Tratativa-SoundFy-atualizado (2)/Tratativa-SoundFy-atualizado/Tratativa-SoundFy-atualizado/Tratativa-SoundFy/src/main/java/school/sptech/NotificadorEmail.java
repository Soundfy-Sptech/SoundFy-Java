package school.sptech;

import java.util.ArrayList;
import java.util.List;

public class NotificadorEmail {

    private static final String PRODUTO = "SoundFy";
    private static final int LIMITE_ASSUNTO = 120;

    private final DAO dao;
    private final Email email;

    public NotificadorEmail(DAO dao, Email email) {
        this.dao = dao;
        this.email = email;
    }

    public record Resultado(boolean habilitado, int destinatarios, int enviados) {
    }

    public Resultado notificar(List<Tendencia> tendencias) {
        if (!email.estaHabilitado() || tendencias == null || tendencias.isEmpty()) {
            return new Resultado(email.estaHabilitado(), 0, 0);
        }

        String teste = email.getDestinatarioTeste();
        List<String> destinatarios = dao.buscarEmailsUsuarios();
        if (teste != null) {
            destinatarios = destinatarios.stream().filter(e -> e.equalsIgnoreCase(teste.trim())).toList();
        }
        return notificar(tendencias, destinatarios);
    }

    public Resultado notificar(List<Tendencia> tendencias, List<String> destinatarios) {
        if (!email.estaHabilitado() || tendencias == null || tendencias.isEmpty()
                || destinatarios == null || destinatarios.isEmpty()) {
            return new Resultado(email.estaHabilitado(), 0, 0);
        }

        int enviados = email.enviarParaVarios(destinatarios, montarAssunto(tendencias),
                montarTexto(tendencias), montarHtml(tendencias));
        return new Resultado(true, destinatarios.size(), enviados);
    }

    String montarAssunto(List<Tendencia> tendencias) {
        String assunto;
        if (tendencias.size() == 1) {
            assunto = PRODUTO + ": " + tendencias.get(0).mensagem();
        } else {
            assunto = PRODUTO + ": " + tendencias.size() + " novas tendências musicais identificadas";
        }
        assunto = assunto.replaceAll("[\\r\\n]+", " ").trim();
        return assunto.length() > LIMITE_ASSUNTO ? assunto.substring(0, LIMITE_ASSUNTO - 1) + "…" : assunto;
    }

    String montarTexto(List<Tendencia> tendencias) {
        StringBuilder sb = new StringBuilder();
        sb.append(PRODUTO).append(" | Inteligência de mercado musical\n\n");
        sb.append("Olá!\n\n");
        sb.append("O processamento mais recente dos dados musicais identificou novas tendências:\n");

        adicionarSecaoTexto(sb, "Artistas em alta", filtrar(tendencias, Tendencia.Tipo.ARTISTA));
        adicionarSecaoTexto(sb, "Gêneros musicais em alta", filtrar(tendencias, Tendencia.Tipo.GENERO));

        String url = email.getUrlSite();
        sb.append("\nAcesse o ").append(PRODUTO).append(" para ver os detalhes e os gráficos por região");
        sb.append(url != null ? ": " + url : ".").append("\n");
        sb.append("\nAbraços,\nEquipe ").append(PRODUTO).append("\n");
        return sb.toString();
    }

    String montarHtml(List<Tendencia> tendencias) {
        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html><html lang=\"pt-BR\"><body style=\"margin:0;padding:0;background:#f4f1f9;\">");
        sb.append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" style=\"background:#f4f1f9;padding:24px 0;\"><tr><td align=\"center\">");
        sb.append("<table role=\"presentation\" width=\"600\" cellpadding=\"0\" cellspacing=\"0\" style=\"max-width:600px;width:100%;background:#ffffff;border-radius:8px;overflow:hidden;font-family:Arial,Helvetica,sans-serif;color:#2b2b3a;\">");

        sb.append("<tr><td style=\"background:#2a0f4d;padding:24px 28px;\">");
        sb.append("<div style=\"font-size:24px;font-weight:bold;color:#ffffff;\">").append(PRODUTO).append("</div>");
        sb.append("<div style=\"font-size:12px;letter-spacing:1px;color:#d4af37;margin-top:4px;\">INTELIGÊNCIA DE MERCADO MUSICAL</div>");
        sb.append("</td></tr>");

        sb.append("<tr><td style=\"padding:28px;\">");
        sb.append("<p style=\"margin:0 0 16px;font-size:16px;\">Olá!</p>");
        sb.append("<p style=\"margin:0 0 8px;font-size:15px;line-height:22px;\">O processamento mais recente dos dados musicais identificou novas tendências:</p>");

        adicionarSecaoHtml(sb, "Artistas em alta", filtrar(tendencias, Tendencia.Tipo.ARTISTA));
        adicionarSecaoHtml(sb, "Gêneros musicais em alta", filtrar(tendencias, Tendencia.Tipo.GENERO));

        String url = email.getUrlSite();
        if (url != null) {
            sb.append("<p style=\"margin:28px 0 8px;text-align:center;\"><a href=\"").append(escaparHtml(url))
                    .append("\" style=\"background:#c026d3;color:#ffffff;text-decoration:none;padding:12px 24px;border-radius:6px;font-weight:bold;font-size:15px;display:inline-block;\">Acessar o ")
                    .append(PRODUTO).append("</a></p>");
        } else {
            sb.append("<p style=\"margin:24px 0 0;font-size:15px;\">Acesse o ").append(PRODUTO)
                    .append(" para ver os detalhes e os gráficos por região.</p>");
        }

        sb.append("<p style=\"margin:28px 0 0;font-size:15px;\">Abraços,<br><strong>Equipe ").append(PRODUTO).append("</strong></p>");
        sb.append("</td></tr>");

        sb.append("<tr><td style=\"background:#f4f1f9;padding:16px 28px;font-size:12px;color:#6b6b80;\">");
        sb.append("Você recebeu este e-mail porque possui cadastro no ").append(PRODUTO).append(".");
        sb.append("</td></tr>");

        sb.append("</table></td></tr></table></body></html>");
        return sb.toString();
    }

    private void adicionarSecaoTexto(StringBuilder sb, String titulo, List<Tendencia> itens) {
        if (itens.isEmpty()) {
            return;
        }
        sb.append("\n").append(titulo).append(":\n");
        for (Tendencia t : itens) {
            sb.append("  - ").append(descreverItem(t)).append("\n");
        }
    }

    private void adicionarSecaoHtml(StringBuilder sb, String titulo, List<Tendencia> itens) {
        if (itens.isEmpty()) {
            return;
        }
        sb.append("<h2 style=\"margin:24px 0 8px;font-size:17px;color:#2a0f4d;border-bottom:2px solid #d4af37;padding-bottom:6px;\">")
                .append(escaparHtml(titulo)).append("</h2>");
        sb.append("<ul style=\"margin:0;padding-left:20px;font-size:15px;line-height:24px;\">");
        for (Tendencia t : itens) {
            sb.append("<li>").append(escaparHtml(descreverItem(t))).append("</li>");
        }
        sb.append("</ul>");
    }

    private String descreverItem(Tendencia t) {
        String item = t.nome() + " | Região " + t.regiao();
        if (t.ranking() != null) {
            item += " | " + t.ranking() + "º lugar";
        }
        return item;
    }

    private List<Tendencia> filtrar(List<Tendencia> tendencias, Tendencia.Tipo tipo) {
        List<Tendencia> filtradas = new ArrayList<>();
        for (Tendencia t : tendencias) {
            if (t.tipo() == tipo) {
                filtradas.add(t);
            }
        }
        return filtradas;
    }

    static String escaparHtml(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
