package school.sptech;

import org.springframework.dao.DataAccessException;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.s3.S3Client;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;

public class Main {

    private static void logarConsumo(Registrador registrador, String tipo, Consumo consumo, boolean inserido) {
        String descricao = tipo + " \"" + consumo.getNome() + "\" ("
                + consumo.getNomeRegiao() + ", " + consumo.getRanking() + "º lugar)";

        if (inserido) {
            registrador.registrar("OK", descricao + " inserido");
        } else {
            registrador.registrar("AVISO", descricao + " já existia, ignorado");
        }
    }

    public static void main(String[] args) {
        Path caminhoLock = Path.of(System.getProperty("java.io.tmpdir"), "soundfy-tratativa.lock");
        try (FileChannel canal = FileChannel.open(caminhoLock,
                StandardOpenOption.CREATE, StandardOpenOption.WRITE)) {
            FileLock lock;
            try {
                lock = canal.tryLock();
            } catch (OverlappingFileLockException e) {
                lock = null;
            }
            if (lock == null) {
                System.out.println("Outra execução da Tratativa-SoundFy já está em andamento. Esta execução será ignorada.");
                return;
            }
            try (FileLock acquiredLock = lock) {
                executar(args);
            }
        } catch (IOException e) {
            System.err.println("Não foi possível obter/liberar a trava de execução: " + e.getMessage());
        }
    }

    private static void executar(String[] args) {
        Ambiente ambiente;
        Conexao conexao;
        try {
            ambiente = new Ambiente();
            conexao = new Conexao(ambiente);
        } catch (RuntimeException e) {
            System.err.println("ERRO de configuração (.env): " + e.getMessage());
            return;
        }

        DAO dao = new DAO(conexao.getJdbcTemplate());
        Registrador registrador = new Registrador(dao);

        try {
            if (args.length > 0 && args[0].equals("--local")) {
                if (args.length < 2) throw new IllegalStateException("Informe o caminho do Excel após --local");
                importar(new LeitorExcel(Path.of(args[1])), dao, registrador, true,
                        java.util.Arrays.asList(args).contains("--enviar-email"));
            } else if (java.util.Arrays.asList(args).contains("--mysql")) {
                analisarMySQL(dao, registrador, args);
            } else {
                importarS3(ambiente, dao, registrador);
            }

        } catch (IOException | IllegalStateException e) {
            registrador.registrar("ERRO", e.getMessage());
        } catch (DataAccessException e) {
            registrador.registrar("ERRO", "Falha no banco de dados: " + e.getMessage());
        }
    }

    private static void analisarMySQL(DAO dao, Registrador registrador, String[] args) {
        Analisador analisador = new Analisador();
        List<ConsumoArtista> artistas = dao.buscarConsumosArtistas();
        List<ConsumoGenero> generos = dao.buscarConsumosGeneros();
        registrador.registrar("OK", "MySQL: " + artistas.size() + " artistas e " + generos.size() + " gêneros consultados");
        for (Tendencia tendencia : analisador.tendenciasArtistas(artistas)) {
            registrador.acumularTendencia(tendencia);
        }
        for (Tendencia tendencia : analisador.tendenciasGeneros(generos)) {
            registrador.acumularTendencia(tendencia);
        }
        if (java.util.Arrays.asList(args).contains("--enviar-email")) {
            registrador.enviarTendenciasPorEmail();
        } else {
            registrador.registrar("INFO", "Simulação: nenhum e-mail enviado. Use --enviar-email para enviar.");
        }
    }

    private static void importarS3(Ambiente ambiente, DAO dao, Registrador registrador) {
        try {
            registrador.registrar("INFO", "Iniciando importação de dados do Soundfy");
            registrador.registrar("INFO", "Configurações carregadas do ambiente");

            S3Provider s3Provider = new S3Provider(ambiente.get("AWS_REGION"));

            try (S3Client s3Client = s3Provider.getS3Client()) {
                String bucket = ambiente.get("S3_BUCKET");
                String arquivo = ambiente.get("S3_ARQUIVO");

                LeitorExcel leitor = new LeitorExcel(s3Client, bucket, arquivo);

                registrador.registrar("INFO", "Lendo o arquivo " + arquivo + " do bucket " + bucket + " (Amazon S3)...");
                importar(leitor, dao, registrador, false, true);
            }

        } catch (SdkException | IOException e) {
            registrador.registrar("ERRO", "Falha na importação S3: " + e.getMessage());
        }
    }

    private static void importar(LeitorExcel leitor, DAO dao, Registrador registrador, boolean local, boolean enviarEmail) throws IOException {
        List<ConsumoArtista> topArtistas = leitor.lerTopArtistas();
        List<ConsumoGenero> topGeneros = leitor.lerTopGeneros();
        List<Regiao> regioes = leitor.lerRegioes();
        List<Cidade> cidades = leitor.lerCidades();

        registrador.registrar("OK", "Leitura realizada com sucesso");
        registrador.registrar("OK", "Resumo da leitura: " + topArtistas.size()
                + " registros de artistas e " + topGeneros.size() + " de gêneros");
        registrador.registrar("OK", "Resumo da leitura: " + regioes.size()
                + " regiões e " + cidades.size() + " cidades");

        registrador.registrar("INFO", "Atualizando regiões...");
        int regioesAtualizadas = 0;
        for (Regiao regiao : regioes) {
            if (dao.atualizarRegiao(regiao)) {
                regioesAtualizadas++;
            }
        }

        registrador.registrar("INFO", "Inserindo cidades...");
        int cidadesGravadas = 0;
        for (Cidade cidade : cidades) {
            if (dao.inserirCidade(cidade)) {
                cidadesGravadas++;
            }
        }

        registrador.registrar("OK", "Regiões: " + regioesAtualizadas + " atualizadas | Cidades: "
                + cidadesGravadas + " inseridas ou atualizadas");

        registrador.registrar("INFO", "Inserindo top artistas por região...");
        int artistasInseridos = 0;
        for (ConsumoArtista consumo : topArtistas) {
            boolean inserido = dao.inserirConsumoArtista(consumo);
            if (inserido) {
                artistasInseridos++;
            }
            logarConsumo(registrador, "Artista", consumo, inserido);
        }

        registrador.registrar("INFO", "Inserindo top gêneros por região...");
        int generosInseridos = 0;
        for (ConsumoGenero consumo : topGeneros) {
            boolean inserido = dao.inserirConsumoGenero(consumo);
            if (inserido) {
                generosInseridos++;
            }
            logarConsumo(registrador, "Gênero", consumo, inserido);
        }

        registrador.registrar("OK", "Artistas: " + artistasInseridos + " inseridos | "
                + (topArtistas.size() - artistasInseridos) + " já existiam");
        registrador.registrar("OK", "Gêneros: " + generosInseridos + " inseridos | "
                + (topGeneros.size() - generosInseridos) + " já existiam");
        registrador.registrar("OK", "Importação concluída com sucesso!");

        Analisador analisador = new Analisador();

        if (artistasInseridos > 0) {
            for (Tendencia tendencia : analisador.tendenciasArtistas(topArtistas)) {
                if (local) registrador.acumularTendencia(tendencia);
                else registrador.notificarTendencia(":fire:", tendencia);
            }
        }

        if (generosInseridos > 0) {
            for (Tendencia tendencia : analisador.tendenciasGeneros(topGeneros)) {
                if (local) registrador.acumularTendencia(tendencia);
                else registrador.notificarTendencia(":musical_note:", tendencia);
            }
        }

        if (!local) registrador.notificar(":white_check_mark:", "Importação concluída: "
                + artistasInseridos + " artistas e " + generosInseridos + " gêneros inseridos");

        if (enviarEmail) registrador.enviarTendenciasPorEmail();
        else registrador.registrar("INFO", "Importação sem envio de e-mail.");
    }
}