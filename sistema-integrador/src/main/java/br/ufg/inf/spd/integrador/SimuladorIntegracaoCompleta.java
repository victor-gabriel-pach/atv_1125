package br.ufg.inf.spd.integrador;

import br.ufg.inf.spd.integrador.canonico.CatalogoCanonico;
import br.ufg.inf.spd.integrador.canonico.ParceiroCanonico;
import br.ufg.inf.spd.integrador.canonico.VinculoIdentidade;
import br.ufg.inf.spd.odm.documento.Destinatario;
import br.ufg.inf.spd.orm.dominio.Cliente;
import br.ufg.inf.spd.orm.dominio.Produto;
import br.ufg.inf.spd.orm.dominio.StatusConta;
import br.ufg.inf.spd.orm.persistencia.ConexaoSqlite;
import br.ufg.inf.spd.orm.persistencia.RepositorioOrm;
import com.google.gson.Gson;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class SimuladorIntegracaoCompleta {

    public static void main(String[] args) throws Exception {
        String bancoComercial = System.getProperty("banco.orm", AplicacaoIntegrador.BANCO_COMERCIAL_PADRAO);
        String bancoCanonico = System.getProperty("banco.canonico", AplicacaoIntegrador.BANCO_CANONICO_PADRAO);
        String urlOdm = System.getProperty("url.odm", AplicacaoIntegrador.URL_ODM_PADRAO);

        Gson gson = new Gson();
        HttpClient http = HttpClient.newHttpClient();

        try (ConexaoSqlite conexaoOrm = new ConexaoSqlite(bancoComercial);
             CatalogoCanonico catalogo = new CatalogoCanonico(bancoCanonico)) {

            RepositorioOrm<Cliente, Integer> clienteRepo = new RepositorioOrm<>(conexaoOrm, Cliente.class);
            RepositorioOrm<Produto, Integer> produtoRepo = new RepositorioOrm<>(conexaoOrm, Produto.class);

            System.out.println("=== ETAPA 1: Inclusao de Cliente no Modulo ORM (SQLite) ===");
            Cliente cliente = new Cliente(
                    "Beatriz Vasconcelos Mendes",
                    "DOC-884.120-9",
                    "2026-11-30",
                    "CORPORATIVO",
                    StatusConta.ATIVA
            );
            clienteRepo.salvar(cliente);
            System.out.println("Cliente persistido no ORM: " + cliente);
            Thread.sleep(1000);

            VinculoIdentidade vinculo = catalogo.buscarPorIdOrm(String.valueOf(cliente.getId())).orElseThrow(
                    () -> new IllegalStateException("Vinculo canonico nao encontrado apos CREATE")
            );
            ParceiroCanonico canonico = catalogo.buscarCanonicoPorId(vinculo.getIdCanonico()).orElseThrow();
            System.out.println("Modelo Canonico registrado: " + canonico);
            System.out.println("Mapeamento de IDs registrado: " + vinculo);

            HttpResponse<String> getOdm1 = http.send(
                    HttpRequest.newBuilder(URI.create(urlOdm + "/api/destinatarios/" + vinculo.getIdOdm())).GET().build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            System.out.println("Consulta REST no Modulo ODM (MongoDB) apos CREATE [HTTP " + getOdm1.statusCode() + "]: " + getOdm1.body());

            System.out.println("\n=== ETAPA 2: Atualizacao de Status no Modulo ORM (SUSPENSA) ===");
            cliente.setStatusConta(StatusConta.SUSPENSA);
            clienteRepo.atualizar(cliente);
            Thread.sleep(1000);

            HttpResponse<String> getOdm2 = http.send(
                    HttpRequest.newBuilder(URI.create(urlOdm + "/api/destinatarios/" + vinculo.getIdOdm())).GET().build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            System.out.println("Consulta REST no Modulo ODM apos UPDATE [HTTP " + getOdm2.statusCode() + "]: " + getOdm2.body());

            System.out.println("\n=== ETAPA 3: Sincronizacao Reversa do Modulo ODM para o Modulo ORM ===");
            Destinatario alteracaoLogistica = gson.fromJson(getOdm2.body(), Destinatario.class);
            alteracaoLogistica.setOcorrenciaLogistica("REVISAO_ENDERECO");
            HttpResponse<String> putOdm = http.send(
                    HttpRequest.newBuilder(URI.create(urlOdm + "/api/destinatarios/" + vinculo.getIdOdm()))
                            .header("Content-Type", "application/json")
                            .PUT(HttpRequest.BodyPublishers.ofString(gson.toJson(alteracaoLogistica)))
                            .build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            System.out.println("Resposta do PUT direto na Logistica (ODM) [HTTP " + putOdm.statusCode() + "]: " + putOdm.body());
            Thread.sleep(1000);

            Cliente clienteSincronizado = clienteRepo.buscarPorId(cliente.getId()).orElseThrow();
            System.out.println("Cliente recarregado no SQLite (ORM) apos evento ODM: " + clienteSincronizado);
            System.out.println("Data de cadastro preservada pelo Modelo Canonico: " + clienteSincronizado.getDataCadastro());

            System.out.println("\n=== ETAPA 4: Filtragem de Entidade Nao Compartilhada (Produto) ===");
            Produto produto = produtoRepo.salvar(new Produto("SKU-4090", "Servidor Rack 2U", 18500.00));
            System.out.println("Produto salvo no ORM (deve ser filtrado pelo roteador Camel): SKU=" + produto.getSku());
            Thread.sleep(600);

            System.out.println("\n=== ETAPA 5: Exclusao de Cliente no Modulo ORM e Propagacao ao ODM ===");
            clienteRepo.remover(clienteSincronizado);
            Thread.sleep(1000);

            HttpResponse<String> getOdmAposDelete = http.send(
                    HttpRequest.newBuilder(URI.create(urlOdm + "/api/destinatarios/" + vinculo.getIdOdm())).GET().build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            System.out.println("Consulta REST no Modulo ODM apos DELETE [HTTP " + getOdmAposDelete.statusCode() + "]");
            System.out.println("Vinculos restantes no Catalogo Canonico: " + catalogo.listarVinculos().size());

            System.out.println("\n=== Simulador concluido com sucesso ===");
        }
    }
}
