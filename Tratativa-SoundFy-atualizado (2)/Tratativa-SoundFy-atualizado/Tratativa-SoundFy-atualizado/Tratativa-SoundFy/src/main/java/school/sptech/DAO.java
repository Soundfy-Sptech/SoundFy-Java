package school.sptech;

import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

public class DAO {
    private static final Pattern EMAIL_VALIDO = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final JdbcTemplate jdbcTemplate;

    public DAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private List<Regiao> buscarRegiaoPorNome(String nome) {
        return jdbcTemplate.query(
                "SELECT * FROM regiao WHERE nome = ?",
                new BeanPropertyRowMapper<>(Regiao.class), nome);
    }

    public int buscarOuInserirRegiao(String nome) {
        List<Regiao> regioes = buscarRegiaoPorNome(nome);

        if (regioes.isEmpty()) {
            jdbcTemplate.update("INSERT INTO regiao (nome) VALUES (?)", nome);
            regioes = buscarRegiaoPorNome(nome);
        }

        return regioes.get(0).getIdRegiao();
    }

    private List<Artista> buscarArtistaPorNome(String nome) {
        return jdbcTemplate.query(
                "SELECT * FROM artista WHERE nome = ?",
                new BeanPropertyRowMapper<>(Artista.class), nome);
    }

    public Artista buscarOuInserirArtista(Artista artista) {
        List<Artista> artistas = buscarArtistaPorNome(artista.getNome());

        if (artistas.isEmpty()) {
            jdbcTemplate.update("INSERT INTO artista (nome) VALUES (?)", artista.getNome());
            artistas = buscarArtistaPorNome(artista.getNome());
        }

        return artistas.get(0);
    }

    private List<Genero> buscarGeneroPorNome(String nome) {
        return jdbcTemplate.query(
                "SELECT * FROM genero WHERE nome = ?",
                new BeanPropertyRowMapper<>(Genero.class), nome);
    }

    public Genero buscarOuInserirGenero(Genero genero) {
        List<Genero> generos = buscarGeneroPorNome(genero.getNome());

        if (generos.isEmpty()) {
            jdbcTemplate.update("INSERT INTO genero (nome) VALUES (?)", genero.getNome());
            generos = buscarGeneroPorNome(genero.getNome());
        }

        return generos.get(0);
    }

    public List<ConsumoArtista> buscarConsumosArtistas() {
        return jdbcTemplate.query("SELECT a.nome AS artista, r.nome AS regiao, c.ranking, c.qtd_streams " +
                "FROM ConsumoArtista c JOIN artista a ON a.idArtista = c.idArtista " +
                "JOIN regiao r ON r.idRegiao = c.idRegiao " +
                "WHERE c.ranking IS NOT NULL ORDER BY r.nome, c.ranking, c.qtd_streams DESC, a.nome", (rs, i) -> {
            Artista artista = new Artista();
            artista.setNome(rs.getString("artista"));
            return new ConsumoArtista(rs.getString("regiao"), rs.getInt("ranking"), rs.getInt("qtd_streams"), artista);
        });
    }

    public List<ConsumoGenero> buscarConsumosGeneros() {
        return jdbcTemplate.query("SELECT g.nome AS genero, r.nome AS regiao, c.ranking, c.qtd_streams " +
                "FROM ConsumoGenero c JOIN genero g ON g.idGenero = c.idGenero " +
                "JOIN regiao r ON r.idRegiao = c.idRegiao " +
                "WHERE c.ranking IS NOT NULL ORDER BY r.nome, c.ranking, c.qtd_streams DESC, g.nome", (rs, i) -> {
            Genero genero = new Genero();
            genero.setNome(rs.getString("genero"));
            return new ConsumoGenero(rs.getString("regiao"), rs.getInt("ranking"), rs.getInt("qtd_streams"), genero);
        });
    }

    public boolean inserirConsumoArtista(ConsumoArtista consumo) {
        consumo.setIdRegiao(buscarOuInserirRegiao(consumo.getNomeRegiao()));
        consumo.setArtista(buscarOuInserirArtista(consumo.getArtista()));

        int alteracoes = jdbcTemplate.update(
                "INSERT INTO ConsumoArtista (qtd_streams, ranking, aparicoes, qtd_musicas, qtd_cidades, idArtista, idRegiao) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?) " +
                        "ON DUPLICATE KEY UPDATE " +
                        "qtd_streams = VALUES(qtd_streams), ranking = VALUES(ranking), aparicoes = VALUES(aparicoes), " +
                        "qtd_musicas = VALUES(qtd_musicas), qtd_cidades = VALUES(qtd_cidades)",
                consumo.getQtdStreams(), consumo.getRanking(),
                consumo.getAparicoes(), consumo.getQtdMusicas(), consumo.getQtdCidades(),
                consumo.getArtista().getIdArtista(), consumo.getIdRegiao());
        return alteracoes > 0;
    }

    public boolean inserirConsumoGenero(ConsumoGenero consumo) {
        consumo.setIdRegiao(buscarOuInserirRegiao(consumo.getNomeRegiao()));
        consumo.setGenero(buscarOuInserirGenero(consumo.getGenero()));

        int alteracoes = jdbcTemplate.update(
                "INSERT INTO ConsumoGenero (qtd_streams, ranking, aparicoes, qtd_musicas, qtd_cidades, idGenero, idRegiao) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?) " +
                        "ON DUPLICATE KEY UPDATE " +
                        "qtd_streams = VALUES(qtd_streams), ranking = VALUES(ranking), aparicoes = VALUES(aparicoes), " +
                        "qtd_musicas = VALUES(qtd_musicas), qtd_cidades = VALUES(qtd_cidades)",
                consumo.getQtdStreams(), consumo.getRanking(),
                consumo.getAparicoes(), consumo.getQtdMusicas(), consumo.getQtdCidades(),
                consumo.getGenero().getIdGenero(), consumo.getIdRegiao());
        return alteracoes > 0;
    }

    public List<String> buscarEmailsUsuarios() {
        List<String> emails = jdbcTemplate.queryForList(
                "SELECT email FROM Usuario WHERE email IS NOT NULL AND TRIM(email) <> '' AND aceitaEmail = 1",
                String.class);

        Set<String> unicos = new LinkedHashSet<>();
        for (String email : emails) {
            String normalizado = email.trim().toLowerCase(Locale.ROOT);
            if (EMAIL_VALIDO.matcher(normalizado).matches()) {
                unicos.add(normalizado);
            }
        }
        return new ArrayList<>(unicos);
    }

    public boolean atualizarRegiao(Regiao regiao) {
        int idRegiao = buscarOuInserirRegiao(regiao.getNome());

        int alteracoes = jdbcTemplate.update(
                "UPDATE regiao SET qtd_musicas = ? WHERE idRegiao = ?",
                regiao.getQtdMusicas(), idRegiao);
        return alteracoes > 0;
    }

    public boolean inserirCidade(Cidade cidade) {
        int idRegiao = buscarOuInserirRegiao(cidade.getNomeRegiao());

        int alteracoes = jdbcTemplate.update(
                "INSERT INTO Cidade (nome, semanas, registros, pontuacao, idRegiao) VALUES (?, ?, ?, ?, ?) " +
                        "ON DUPLICATE KEY UPDATE " +
                        "semanas = VALUES(semanas), registros = VALUES(registros), " +
                        "pontuacao = VALUES(pontuacao), idRegiao = VALUES(idRegiao)",
                cidade.getNome(), cidade.getSemanas(), cidade.getRegistros(),
                cidade.getPontuacao(), idRegiao);
        return alteracoes > 0;
    }

    public void inserirLog(Log log) {
        jdbcTemplate.update(
                "INSERT INTO logsJava (mensagem, data_log, info) VALUES (?, ?, ?)",
                log.getMensagem(), Timestamp.valueOf(log.getDataLog()), log.getInfo());
    }
}