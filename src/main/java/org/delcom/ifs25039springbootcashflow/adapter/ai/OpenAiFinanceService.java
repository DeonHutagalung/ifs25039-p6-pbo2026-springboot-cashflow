package org.delcom.ifs25039springbootcashflow.adapter.ai;

import org.delcom.ifs25039springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25039springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25039springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25039springbootcashflow.domain.exception.ValidationException;
import org.delcom.ifs25039springbootcashflow.domain.repository.IFinanceAiService;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Adapter HTTP ke API OpenAI-compatible (POST {endpoint}/chat/completions). */
public class OpenAiFinanceService implements IFinanceAiService {

    /** Abstraksi pengiriman HTTP agar mudah di-mock pada unit test (tanpa jaringan). */
    @FunctionalInterface
    public interface HttpSender {
        String post(String url, String apiKey, String jsonBody) throws IOException, InterruptedException;
    }

    static final String SYSTEM_PROMPT = "Kamu adalah asisten pencatat keuangan. Ubah catatan keuangan pengguna "
            + "menjadi JSON array MURNI tanpa teks lain dan tanpa markdown. Setiap elemen berbentuk "
            + "{\"description\": string, \"amount\": bilangan bulat positif dalam rupiah, "
            + "\"type\": \"INCOME\" atau \"EXPENSE\"}. Pemasukan (gaji, bonus, terima uang) = INCOME; "
            + "belanja/bayar/beli = EXPENSE. Jika tidak ada transaksi, kembalikan [].";

    private final String endpoint;
    private final String apiKey;
    private final String model;
    private final HttpSender sender;

    public OpenAiFinanceService(String endpoint, String apiKey, String model) {
        this(endpoint, apiKey, model, OpenAiFinanceService::send);
    }

    public OpenAiFinanceService(String endpoint, String apiKey, String model, HttpSender sender) {
        this.endpoint = endpoint;
        this.apiKey = apiKey;
        this.model = model;
        this.sender = sender;
    }

    @Override
    public List<AiGeneratedTransaction> generateTransactions(String prompt) throws DomainException {
        if (prompt == null || prompt.isBlank()) {
            throw new ValidationException("Prompt tidak boleh kosong");
        }
        if (isBlank(endpoint) || isBlank(apiKey) || isBlank(model)) {
            throw new DomainException("Konfigurasi AI belum lengkap (OPENAI_ENDPOINT / OPENAI_KEY / OPENAI_MODEL)");
        }
        String url = endpoint.trim().replaceAll("/+$", "") + "/chat/completions";
        String response;
        try {
            response = sender.post(url, apiKey, buildBody(prompt));
        } catch (IOException e) {
            throw new DomainException("Gagal menghubungi layanan AI: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new DomainException("Permintaan AI dibatalkan", e);
        }
        return parseResponse(response);
    }

    String buildBody(String prompt) {
        return "{\"model\":" + SimpleJson.quote(model)
                + ",\"temperature\":0.2"
                + ",\"messages\":[{\"role\":\"system\",\"content\":" + SimpleJson.quote(SYSTEM_PROMPT) + "}"
                + ",{\"role\":\"user\",\"content\":" + SimpleJson.quote(prompt) + "}]}";
    }

    @SuppressWarnings("unchecked")
    static List<AiGeneratedTransaction> parseResponse(String response) throws DomainException {
        List<AiGeneratedTransaction> result = new ArrayList<>();
        try {
            Map<String, Object> root = (Map<String, Object>) SimpleJson.parse(response);
            List<Object> choices = (List<Object>) root.get("choices");
            Map<String, Object> message = (Map<String, Object>) ((Map<String, Object>) choices.get(0)).get("message");
            String content = (String) message.get("content");
            Object parsed = SimpleJson.parse(extractArray(content));
            for (Object element : (List<Object>) parsed) {
                AiGeneratedTransaction item = toTransaction((Map<String, Object>) element);
                if (item != null) {
                    result.add(item);
                }
            }
        } catch (RuntimeException e) {
            throw new DomainException("Respons AI tidak dapat dibaca", e);
        }
        return result;
    }

    /** Mengambil bagian [ ... ] dari teks (AI kadang membungkus dengan ```json atau kalimat pengantar). */
    static String extractArray(String content) {
        int start = content.indexOf('[');
        int end = content.lastIndexOf(']');
        if (start < 0 || end < start) {
            throw new IllegalArgumentException("Array JSON tidak ditemukan");
        }
        return content.substring(start, end + 1);
    }

    private static AiGeneratedTransaction toTransaction(Map<String, Object> map) {
        Object description = map.get("description");
        Object amount = map.get("amount");
        Object type = map.get("type");
        if (!(description instanceof String text) || text.isBlank() || amount == null || type == null) {
            return null;
        }
        long value;
        if (amount instanceof Number number) {
            value = Math.round(number.doubleValue());
        } else {
            String digits = String.valueOf(amount).replaceAll("[^0-9]", "");
            if (digits.isEmpty()) {
                return null;
            }
            value = Long.parseLong(digits);
        }
        try {
            return new AiGeneratedTransaction(text.trim(), value, TransactionType.parse(String.valueOf(type)));
        } catch (ValidationException e) {
            return null; // tipe tidak dikenal: lewati item ini
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static String send(String url, String apiKey, String body) throws IOException, InterruptedException {
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(90))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() / 100 != 2) {
            String snippet = response.body() == null ? "" : response.body();
            throw new IOException("HTTP " + response.statusCode() + ": "
                    + snippet.substring(0, Math.min(200, snippet.length())));
        }
        return response.body();
    }
}
