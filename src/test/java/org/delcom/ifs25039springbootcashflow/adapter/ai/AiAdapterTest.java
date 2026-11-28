package org.delcom.ifs25039springbootcashflow.adapter.ai;

import org.delcom.ifs25039springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25039springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25039springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25039springbootcashflow.domain.exception.ValidationException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AiAdapterTest {

    private static final String CONTENT_OK = "Berikut:\n```json\n["
            + "{\"description\":\"Gaji \\\"Mei\\\"\",\"amount\":5000000,\"type\":\"INCOME\"},"
            + "{\"description\":\"Kopi\",\"amount\":\"Rp 25.000\",\"type\":\"expense\"},"
            + "{\"description\":\"Aneh\",\"amount\":1,\"type\":\"zzz\"},"
            + "{\"description\":\"\",\"amount\":1,\"type\":\"INCOME\"},"
            + "{\"description\":\"Tanpa angka\",\"amount\":\"abc\",\"type\":\"INCOME\"},"
            + "{\"description\":\"Tanpa jumlah\",\"type\":\"INCOME\"}"
            + "]\n```";

    private static String response(String content) {
        return "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":" + SimpleJson.quote(content) + "}}]}";
    }

    // ---------------------------------------------------------------- OpenAiFinanceService

    @Test
    void parsesResponseAndBuildsRequest() throws Exception {
        AtomicReference<String> url = new AtomicReference<>();
        AtomicReference<String> body = new AtomicReference<>();
        OpenAiFinanceService service = new OpenAiFinanceService("https://x/api/v1//", "key", "model-x", (u, k, b) -> {
            url.set(u);
            body.set(b);
            assertThat(k).isEqualTo("key");
            return response(CONTENT_OK);
        });
        List<AiGeneratedTransaction> result = service.generateTransactions("Makan \"enak\"\nbaris2");

        assertThat(url.get()).isEqualTo("https://x/api/v1/chat/completions");
        assertThat(body.get()).contains("\"model\":\"model-x\"").contains("Makan \\\"enak\\\"\\nbaris2");
        assertThat(result).hasSize(2);
        assertThat(result.get(0)).isEqualTo(new AiGeneratedTransaction("Gaji \"Mei\"", 5_000_000, TransactionType.INCOME));
        assertThat(result.get(1)).isEqualTo(new AiGeneratedTransaction("Kopi", 25_000, TransactionType.EXPENSE));
    }

    @Test
    void failuresBecomeDomainExceptions() {
        assertThrows(ValidationException.class,
                () -> new OpenAiFinanceService("e", "k", "m", (u, k, b) -> "{}").generateTransactions(" "));
        assertThrows(ValidationException.class,
                () -> new OpenAiFinanceService("e", "k", "m", (u, k, b) -> "{}").generateTransactions(null));
        assertThrows(DomainException.class, () -> new OpenAiFinanceService("", "k", "m").generateTransactions("x"));
        assertThrows(DomainException.class, () -> new OpenAiFinanceService("e", null, "m").generateTransactions("x"));
        assertThrows(DomainException.class, () -> new OpenAiFinanceService("e", "k", " ").generateTransactions("x"));
        assertThrows(DomainException.class,
                () -> new OpenAiFinanceService("e", "k", "m", (u, k, b) -> "bukan json").generateTransactions("x"));
        assertThrows(DomainException.class, () -> new OpenAiFinanceService("e", "k", "m",
                (u, k, b) -> response("tanpa array")).generateTransactions("x"));
        assertThrows(DomainException.class, () -> new OpenAiFinanceService("e", "k", "m",
                (u, k, b) -> { throw new java.io.IOException("down"); }).generateTransactions("x"));
    }

    @Test
    void interruptedRequestKeepsInterruptFlag() {
        OpenAiFinanceService service = new OpenAiFinanceService("e", "k", "m",
                (u, k, b) -> { throw new InterruptedException("stop"); });
        assertThrows(DomainException.class, () -> service.generateTransactions("x"));
        assertThat(Thread.interrupted()).isTrue(); // sekaligus membersihkan flag
    }

    @Test
    void realHttpSenderAgainstLocalServer() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        AtomicReference<String> auth = new AtomicReference<>();
        server.createContext("/ok/chat/completions", exchange -> {
            auth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            byte[] data = response("[{\"description\":\"Gaji\",\"amount\":100,\"type\":\"INCOME\"}]")
                    .getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, data.length);
            exchange.getResponseBody().write(data);
            exchange.close();
        });
        server.createContext("/err/chat/completions", exchange -> {
            byte[] data = "boom".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(500, data.length);
            exchange.getResponseBody().write(data);
            exchange.close();
        });
        server.start();
        try {
            String base = "http://127.0.0.1:" + server.getAddress().getPort();
            List<AiGeneratedTransaction> ok = new OpenAiFinanceService(base + "/ok", "secret", "m")
                    .generateTransactions("gaji 100");
            assertThat(ok).hasSize(1);
            assertThat(auth.get()).isEqualTo("Bearer secret");

            DomainException error = assertThrows(DomainException.class,
                    () -> new OpenAiFinanceService(base + "/err", "secret", "m").generateTransactions("x"));
            assertThat(error.getMessage()).contains("HTTP 500");
        } finally {
            server.stop(0);
        }
    }

    @Test
    void parseResponseHandlesEmptyBodyOfHttpError() {
        assertThrows(DomainException.class, () -> OpenAiFinanceService.parseResponse("{\"choices\":[]}"));
    }

    // ---------------------------------------------------------------- InMemoryFinanceAiService

    @Test
    void stubParsesLines() throws Exception {
        InMemoryFinanceAiService stub = new InMemoryFinanceAiService();
        List<AiGeneratedTransaction> r = stub.generateTransactions(
                "Gaji 5 juta\n\nbeli kopi 25 rb; bayar kos 1.500.000 ;  ongkir 10k ; ngopi 0; tanpa angka; transfer 7 jt");
        assertThat(r).extracting(AiGeneratedTransaction::amount)
                .containsExactly(5_000_000L, 25_000L, 1_500_000L, 10_000L, 7_000_000L);
        assertThat(r.get(0).type()).isEqualTo(TransactionType.INCOME);
        assertThat(r.get(1).type()).isEqualTo(TransactionType.EXPENSE);
        assertThat(stub.generateTransactions("beli 500").get(0).amount()).isEqualTo(500);
        assertThat(stub.generateTransactions("tarik 2 ribu").get(0).amount()).isEqualTo(2_000);
        assertThrows(ValidationException.class, () -> stub.generateTransactions(" "));
        assertThrows(ValidationException.class, () -> stub.generateTransactions(null));
    }

    // ---------------------------------------------------------------- SimpleJson

    @Test
    @SuppressWarnings("unchecked")
    void simpleJsonRoundTrip() {
        Object parsed = SimpleJson.parse(
                " {\"a\": [1, -2.5e1, true, false, null, \"x\\n\\t\\r\\b\\f\\/\\\\\\u0041\"], \"b\": {}, \"c\": []} ");
        Map<String, Object> map = (Map<String, Object>) parsed;
        List<Object> a = (List<Object>) map.get("a");
        assertThat(a.get(0)).isEqualTo(1.0);
        assertThat(a.get(1)).isEqualTo(-25.0);
        assertThat(a.get(2)).isEqualTo(true);
        assertThat(a.get(3)).isEqualTo(false);
        assertThat(a.get(4)).isNull();
        assertThat(a.get(5)).isEqualTo("x\n\t\r\b\f/\\A");
        assertThat((Map<String, Object>) map.get("b")).isEmpty();
        assertThat((List<Object>) map.get("c")).isEmpty();

        assertThat(SimpleJson.quote("a\"b\\c\nd\re\tf\u0001"))
                .isEqualTo("\"a\\\"b\\\\c\\nd\\re\\tf\\u0001\"");
    }

    @Test
    void simpleJsonRejectsInvalidInput() {
        for (String bad : new String[]{"", "{", "[1,", "[1 2]", "{\"a\" 1}", "{1:2}", "{\"a\":1 \"b\":2}", "\"abc",
                "\"\\q\"", "\"\\u12\"", "tru", "@", "[1] x", "{\"a\":1,"}) {
            assertThrows(IllegalArgumentException.class, () -> SimpleJson.parse(bad), bad);
        }
    }
}
