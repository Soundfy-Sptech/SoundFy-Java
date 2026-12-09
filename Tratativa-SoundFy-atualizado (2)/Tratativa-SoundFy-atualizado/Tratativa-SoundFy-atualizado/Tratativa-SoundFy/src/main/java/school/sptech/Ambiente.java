package school.sptech;

import io.github.cdimascio.dotenv.Dotenv;

public class Ambiente {
    private final Dotenv dotenv;

    public Ambiente() {
        this.dotenv = Dotenv.configure().ignoreIfMissing().load();
        String accessKey = opcional("AWS_ACCESS_KEY_ID");
        String secretKey = opcional("AWS_SECRET_ACCESS_KEY");
        if (accessKey != null && secretKey != null) {
            System.setProperty("aws.accessKeyId", accessKey);
            System.setProperty("aws.secretAccessKey", secretKey);
            String token = opcional("AWS_SESSION_TOKEN");
            if (token != null) System.setProperty("aws.sessionToken", token);
        }
    }

    private String opcional(String chave) {
        String valor = System.getenv(chave);
        if (valor == null || valor.isBlank()) valor = dotenv.get(chave);
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    public String get(String chave) {
        String valor = System.getenv(chave);
        if (valor == null || valor.isBlank()) valor = dotenv.get(chave);
        if (valor == null || valor.isBlank()) {
            throw new IllegalStateException("Variável obrigatória não configurada: " + chave);
        }
        return valor.trim();
    }
}
