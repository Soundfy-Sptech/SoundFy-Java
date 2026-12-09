package school.sptech;

import java.util.List;

public class TesteEmail {

    public static void main(String[] args) {
        Email email = new Email();

        if (!email.estaHabilitado()) {
            System.out.println("E-mail desativado: " + email.getMotivoDesativado());
            return;
        }

        String destino = args.length > 0 ? args[0] : email.getDestinatarioTeste();
        if (destino == null) {
            System.out.println("Informe o destinatário de teste como argumento ou em EMAIL_TEST_RECIPIENT");
            return;
        }

        System.out.println("1) Conexão SMTP: " + (email.testarConexao() ? "OK" : "FALHOU"));

        boolean individual = email.enviar(destino, "SoundFy: teste de envio",
                "Este é um e-mail de teste do SoundFy.\n\nEquipe SoundFy", null);
        System.out.println("2) Envio individual: " + (individual ? "OK" : "FALHOU"));

        System.out.println("3) Destinatários elegíveis no banco: " + contarDestinatarios());

        List<Tendencia> exemplo = List.of(
                new Tendencia(Tendencia.Tipo.ARTISTA, "Artista Exemplo", "Sudeste", 1,
                        "Artista Exemplo em alta no Sudeste"),
                new Tendencia(Tendencia.Tipo.GENERO, "Gênero Exemplo", "Nordeste", 1,
                        "Gênero Exemplo em alta na região Nordeste"));
        NotificadorEmail notificador = new NotificadorEmail(null, email);
        NotificadorEmail.Resultado resultado = notificador.notificar(exemplo, List.of(destino));
        System.out.println("4) Notificação de tendência (simulada, só para o destino de teste): "
                + resultado.enviados() + " de " + resultado.destinatarios() + " enviado(s)");
    }

    /** Mostra apenas a quantidade, nunca os endereços. */
    private static String contarDestinatarios() {
        try {
            DAO dao = new DAO(new Conexao(new Ambiente()).getJdbcTemplate());
            return String.valueOf(dao.buscarEmailsUsuarios().size());
        } catch (Exception e) {
            return "não foi possível consultar (" + e.getClass().getSimpleName() + ")";
        }
    }
}
