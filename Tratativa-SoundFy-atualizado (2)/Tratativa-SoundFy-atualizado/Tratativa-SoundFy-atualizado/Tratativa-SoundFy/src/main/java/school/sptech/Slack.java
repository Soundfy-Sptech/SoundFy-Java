package school.sptech;

import io.github.cdimascio.dotenv.Dotenv;
import org.json.JSONObject;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class Slack {

    private static final HttpClient client = HttpClient.newHttpClient();

    public static void enviar(String texto) {
        try {
            String url = System.getenv("SLACK_WEBHOOK_URL");
            if (url == null || url.isBlank()) {
                url = Dotenv.configure().ignoreIfMissing().load().get("SLACK_WEBHOOK_URL");
            }
            if (url == null || url.isBlank()) {
                System.out.println("AVISO: SLACK_WEBHOOK_URL não definida no .env, mensagem não enviada ao Slack");
                return;
            }

            JSONObject json = new JSONObject();
            json.put("text", texto);

            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json.toString()))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                System.out.println("AVISO: Slack respondeu " + response.statusCode() + " " + response.body());
            }
        } catch (Exception e) {
            System.out.println("AVISO: não foi possível enviar ao Slack (" + e.getClass().getSimpleName() + ")");
        }
    }
}