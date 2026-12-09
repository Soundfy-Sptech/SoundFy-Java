package school.sptech;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import software.amazon.awssdk.core.sync.ResponseTransformer;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class LeitorExcel {

    private static final String ABA_ARTISTAS = "Top Artistas";
    private static final String ABA_GENEROS = "Top Gêneros";
    private static final String ABA_ARTISTAS_DETALHADO = "Artistas Detalhado";
    private static final String ABA_GENEROS_DETALHADO = "Gêneros Detalhado";
    private static final String ABA_REGIOES = "Resumo Regiões";
    private static final String ABA_CIDADES = "Cidades";
    private static final int TOTAL_POSICOES = 10;

    private final S3Client s3Client;
    private final String bucket;
    private final String arquivo;
    private final Path arquivoLocal;
    private final DataFormatter formatter = new DataFormatter();

    public LeitorExcel(S3Client s3Client, String bucket, String arquivo) {
        this.s3Client = s3Client;
        this.bucket = bucket;
        this.arquivo = arquivo;
        this.arquivoLocal = null;
    }

    public LeitorExcel(Path arquivoLocal) {
        this.s3Client = null;
        this.bucket = null;
        this.arquivo = null;
        this.arquivoLocal = arquivoLocal;
    }

    private InputStream abrirArquivo() throws IOException {
        if (arquivoLocal != null) return Files.newInputStream(arquivoLocal);
        GetObjectRequest request = GetObjectRequest.builder()
                .bucket(bucket)
                .key(arquivo)
                .build();

        return s3Client.getObject(request, ResponseTransformer.toInputStream());
    }

    public List<ConsumoArtista> lerTopArtistas() throws IOException {
        List<ConsumoArtista> consumos = new ArrayList<>();

        try (InputStream entrada = abrirArquivo();
             Workbook workbook = new XSSFWorkbook(entrada)) {

            Sheet sheet = workbook.getSheet(ABA_ARTISTAS);
            Map<String, Row> detalhes = lerDetalhes(workbook, ABA_ARTISTAS_DETALHADO);

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) {
                    continue;
                }

                String regiao = lerTexto(row.getCell(0));
                if (regiao.isEmpty()) {
                    continue;
                }

                for (int posicao = 1; posicao <= TOTAL_POSICOES; posicao++) {
                    String nome = lerTexto(row.getCell(posicao * 2 - 1));
                    Cell celulaPontos = row.getCell(posicao * 2);

                    if (nome.isEmpty() || celulaPontos == null) {
                        continue;
                    }

                    int qtdStreams = Math.toIntExact(Math.round(celulaPontos.getNumericCellValue()));

                    Artista artista = new Artista();
                    artista.setNome(nome);

                    ConsumoArtista consumo = new ConsumoArtista(regiao, posicao, qtdStreams, artista);
                    preencherDetalhes(consumo, detalhes);
                    consumos.add(consumo);
                }
            }
        }

        return consumos;
    }

    public List<ConsumoGenero> lerTopGeneros() throws IOException {
        List<ConsumoGenero> consumos = new ArrayList<>();

        try (InputStream entrada = abrirArquivo();
             Workbook workbook = new XSSFWorkbook(entrada)) {

            Sheet sheet = workbook.getSheet(ABA_GENEROS);
            Map<String, Row> detalhes = lerDetalhes(workbook, ABA_GENEROS_DETALHADO);

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) {
                    continue;
                }

                String regiao = lerTexto(row.getCell(0));
                if (regiao.isEmpty()) {
                    continue;
                }

                for (int posicao = 1; posicao <= TOTAL_POSICOES; posicao++) {
                    String nome = lerTexto(row.getCell(posicao * 2 - 1));
                    Cell celulaPontos = row.getCell(posicao * 2);

                    if (nome.isEmpty() || celulaPontos == null) {
                        continue;
                    }

                    int qtdStreams = Math.toIntExact(Math.round(celulaPontos.getNumericCellValue()));

                    Genero genero = new Genero();
                    genero.setNome(nome);

                    ConsumoGenero consumo = new ConsumoGenero(regiao, posicao, qtdStreams, genero);
                    preencherDetalhes(consumo, detalhes);
                    consumos.add(consumo);
                }
            }
        }

        return consumos;
    }

    public List<Regiao> lerRegioes() throws IOException {
        List<Regiao> regioes = new ArrayList<>();

        try (InputStream entrada = abrirArquivo();
             Workbook workbook = new XSSFWorkbook(entrada)) {

            Sheet sheet = workbook.getSheet(ABA_REGIOES);

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null || lerTexto(row.getCell(0)).isEmpty()) {
                    continue;
                }

                Regiao regiao = new Regiao();
                regiao.setNome(lerTexto(row.getCell(0)));
                regiao.setQtdMusicas(lerInteiro(row.getCell(4)));
                regioes.add(regiao);
            }
        }

        return regioes;
    }

    public List<Cidade> lerCidades() throws IOException {
        List<Cidade> cidades = new ArrayList<>();

        try (InputStream entrada = abrirArquivo();
             Workbook workbook = new XSSFWorkbook(entrada)) {

            Sheet sheet = workbook.getSheet(ABA_CIDADES);

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null || lerTexto(row.getCell(1)).isEmpty()) {
                    continue;
                }

                Cidade cidade = new Cidade();
                cidade.setNomeRegiao(lerTexto(row.getCell(0)));
                cidade.setNome(lerTexto(row.getCell(1)));
                cidade.setSemanas(lerInteiro(row.getCell(2)));
                cidade.setRegistros(lerInteiro(row.getCell(3)));
                cidade.setPontuacao(lerInteiro(row.getCell(4)));
                cidades.add(cidade);
            }
        }

        return cidades;
    }

    private Map<String, Row> lerDetalhes(Workbook workbook, String aba) {
        Sheet sheet = workbook.getSheet(aba);
        Map<String, Row> detalhes = new HashMap<>();

        for (int i = 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row != null) {
                detalhes.put(lerTexto(row.getCell(0)) + "|" + lerTexto(row.getCell(1)), row);
            }
        }

        return detalhes;
    }

    private void preencherDetalhes(Consumo consumo, Map<String, Row> detalhes) {
        Row row = detalhes.get(consumo.getNomeRegiao() + "|" + consumo.getNome());
        if (row == null) {
            throw new IllegalStateException("Detalhe não encontrado na planilha: "
                    + consumo.getNome() + " (" + consumo.getNomeRegiao() + ")");
        }

        consumo.setAparicoes(lerInteiro(row.getCell(3)));
        consumo.setQtdMusicas(lerInteiro(row.getCell(4)));
        consumo.setQtdCidades(lerInteiro(row.getCell(5)));
    }

    private int lerInteiro(Cell cell) {
        return Math.toIntExact(Math.round(cell.getNumericCellValue()));
    }

    private String lerTexto(Cell cell) {
        if (cell == null) {
            return "";
        }
        return formatter.formatCellValue(cell).trim();
    }
}