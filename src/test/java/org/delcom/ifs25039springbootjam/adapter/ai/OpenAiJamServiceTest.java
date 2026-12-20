package org.delcom.ifs25039springbootjam.adapter.ai;

import com.sun.net.httpserver.HttpServer;
import org.delcom.ifs25039springbootjam.domain.entity.AiGeneratedStep;
import org.delcom.ifs25039springbootjam.domain.entity.StepType;
import org.delcom.ifs25039springbootjam.domain.entity.Trip;
import org.delcom.ifs25039springbootjam.domain.entity.TripKind;
import org.delcom.ifs25039springbootjam.domain.exception.DomainException;
import org.delcom.ifs25039springbootjam.domain.exception.ValidationException;
import org.delcom.ifs25039springbootjam.domain.time.TimezoneCalculation;
import org.delcom.ifs25039springbootjam.domain.time.TimezoneCalculator;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Menguji OpenAiJamService (mock HttpSender & embedded localhost HttpServer) dan InMemoryJamAiService. */
class OpenAiJamServiceTest {

    private final Trip trip = new Trip(1, 1, "Medan - Seoul", TripKind.TRAVEL,
            "Asia/Jakarta", "Asia/Seoul",
            LocalDateTime.of(2026, 5, 1, 8, 0),
            LocalDateTime.of(2026, 5, 1, 17, 0),
            LocalTime.of(22, 0), LocalTime.of(6, 0),
            null, null, LocalDateTime.of(2026, 5, 1, 7, 0));

    private final TimezoneCalculation calc = TimezoneCalculator.calculate(trip);

    @Test
    void parsesJsonWithMarkdownFenceAndFiltersInvalidItems() throws Exception {
        String content = "Berikut jadwal Anda:\\n```json\\n["
                + "{\"dayNumber\":1,\"type\":\"SLEEP\",\"time\":\"21:00\",\"note\":\" Tidur awal \"},"
                + "{\"dayNumber\":\"2\",\"type\":\"light\",\"time\":\"7:30\",\"note\":\"Cahaya pagi\"},"
                + "{\"dayNumber\":0,\"type\":\"LIGHT\",\"time\":\"08:00\",\"note\":\"Hari 0\"},"
                + "{\"dayNumber\":8,\"type\":\"LIGHT\",\"time\":\"08:00\",\"note\":\"Hari 8\"},"
                + "{\"dayNumber\":\"abc\",\"type\":\"LIGHT\",\"time\":\"08:00\",\"note\":\"Hari non-angka\"},"
                + "{\"dayNumber\":1,\"type\":\"TIDAK_ADA\",\"time\":\"08:00\",\"note\":\"Tipe salah\"},"
                + "{\"dayNumber\":1,\"type\":\"CAFFEINE\",\"time\":\"25:99\",\"note\":\"Jam salah\"},"
                + "{\"dayNumber\":1,\"type\":\"CAFFEINE\",\"time\":\"09:00\",\"note\":\"  \"},"
                + "{\"dayNumber\":1,\"type\":\"CAFFEINE\",\"time\":\"09:00\",\"note\":123},"
                + "{\"dayNumber\":null,\"type\":\"CAFFEINE\",\"time\":\"09:00\",\"note\":\"Tanpa hari\"},"
                + "{\"dayNumber\":1,\"type\":null,\"time\":\"09:00\",\"note\":\"Tanpa tipe\"},"
                + "{\"dayNumber\":1,\"type\":\"CAFFEINE\",\"time\":null,\"note\":\"Tanpa jam\"}"
                + "]\\n```";
        String body = "{\"choices\":[{\"message\":{\"content\":" + SimpleJson.quote(content) + "}}]}";

        OpenAiJamService service = new OpenAiJamService("https://api.example.com/v1/", "secret", "gpt-test",
                (url, key, json) -> {
                    assertThat(url).isEqualTo("https://api.example.com/v1/chat/completions");
                    assertThat(key).isEqualTo("secret");
                    assertThat(json).contains("offsetMenit=120");
                    return body;
                });

        List<AiGeneratedStep> steps = service.generatePlan(trip, calc, "tolong buat jadwal");
        assertThat(steps).hasSize(2);
        assertThat(steps.get(0).type()).isEqualTo(StepType.SLEEP);
        assertThat(steps.get(1)).isEqualTo(new AiGeneratedStep(2, StepType.LIGHT, LocalTime.of(7, 30), "Cahaya pagi"));
    }

    @Test
    void handlesValidationConfigNetworkAndParseErrors() {
        OpenAiJamService validConfig = new OpenAiJamService("http://localhost", "k", "m", (u, k, b) -> "{}");

        assertThatThrownBy(() -> validConfig.generatePlan(trip, calc, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> validConfig.generatePlan(trip, calc, "  "))
                .isInstanceOf(ValidationException.class);

        assertThatThrownBy(() -> new OpenAiJamService(null, "k", "m", (u, k, b) -> "").generatePlan(trip, calc, "p"))
                .isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> new OpenAiJamService(" ", "k", "m", (u, k, b) -> "").generatePlan(trip, calc, "p"))
                .isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> new OpenAiJamService("http://a", " ", "m", (u, k, b) -> "").generatePlan(trip, calc, "p"))
                .isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> new OpenAiJamService("http://a", "k", " ", (u, k, b) -> "").generatePlan(trip, calc, "p"))
                .isInstanceOf(DomainException.class);

        OpenAiJamService ioFail = new OpenAiJamService("http://a", "k", "m", (u, k, b) -> {
            throw new IOException("timeout");
        });
        assertThatThrownBy(() -> ioFail.generatePlan(trip, calc, "p"))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("Gagal menghubungi");

        OpenAiJamService interrupted = new OpenAiJamService("http://a", "k", "m", (u, k, b) -> {
            throw new InterruptedException("batal");
        });
        assertThatThrownBy(() -> interrupted.generatePlan(trip, calc, "p"))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("dibatal");
        assertThat(Thread.interrupted()).isTrue(); // bersihkan status interrupt

        assertThatThrownBy(() -> validConfig.generatePlan(trip, calc, "p"))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("tidak dapat dibaca");
        assertThatThrownBy(() -> OpenAiJamService.extractArray("tanpa kurung")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> OpenAiJamService.extractArray("] terbalik [")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void sendsRealHttpToEmbeddedLocalhostServer() throws Exception {
        AtomicInteger status = new AtomicInteger(200);
        String okBody = "{\"choices\":[{\"message\":{\"content\":\"[]\"}}]}";
        String errBody = "E".repeat(250);

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/chat/completions", exchange -> {
            byte[] payload = (status.get() == 200 ? okBody : errBody).getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status.get(), payload.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(payload);
            }
        });
        server.start();
        try {
            String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
            OpenAiJamService service = new OpenAiJamService(baseUrl, "k", "m");
            assertThat(service.generatePlan(trip, calc, "uji http")).isEmpty();

            status.set(500);
            assertThatThrownBy(() -> service.generatePlan(trip, calc, "uji 500"))
                    .isInstanceOf(DomainException.class)
                    .hasMessageContaining("HTTP 500");
        } finally {
            server.stop(0);
        }
    }

    @Test
    void inMemoryServiceGeneratesDirectionAwareSteps() {
        InMemoryJamAiService inMemory = new InMemoryJamAiService();
        assertThat(inMemory.generatePlan(trip, TimezoneCalculator.fromOffsetMinutes(120), "p")).hasSize(3);
        assertThat(inMemory.generatePlan(trip, TimezoneCalculator.fromOffsetMinutes(-120), "p")).hasSize(3);
        assertThat(inMemory.generatePlan(trip, TimezoneCalculator.fromOffsetMinutes(0), "p")).hasSize(3);
    }
}
