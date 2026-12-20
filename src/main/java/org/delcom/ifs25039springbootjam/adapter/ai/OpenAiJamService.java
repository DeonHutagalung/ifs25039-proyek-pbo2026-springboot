package org.delcom.ifs25039springbootjam.adapter.ai;

import org.delcom.ifs25039springbootjam.domain.entity.AiGeneratedStep;
import org.delcom.ifs25039springbootjam.domain.entity.StepType;
import org.delcom.ifs25039springbootjam.domain.entity.Trip;
import org.delcom.ifs25039springbootjam.domain.exception.DomainException;
import org.delcom.ifs25039springbootjam.domain.exception.ValidationException;
import org.delcom.ifs25039springbootjam.domain.repository.IJamAiService;
import org.delcom.ifs25039springbootjam.domain.time.AdaptationStepValidator;
import org.delcom.ifs25039springbootjam.domain.time.TimezoneCalculation;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Adapter HTTP ke API OpenAI-compatible (POST {endpoint}/chat/completions). */
public class OpenAiJamService implements IJamAiService {

    /** Abstraksi pengiriman HTTP agar mudah di-mock pada unit test tanpa jaringan. */
    @FunctionalInterface
    public interface HttpSender {
        String post(String url, String apiKey, String jsonBody) throws IOException, InterruptedException;
    }

    static final String SYSTEM_PROMPT = "Kamu adalah asisten perencana adaptasi sirkadian Jam Saya. "
            + "Berdasarkan data rencana dan hasil hitungan zona waktu dari sistem, kembalikan HANYA JSON array "
            + "murni tanpa markdown dan tanpa teks lain dengan format: "
            + "[{\"dayNumber\":int 1..7,\"type\":\"SLEEP|LIGHT|CAFFEINE\",\"time\":\"HH:mm\",\"note\":string}]. "
            + "Jangan menghitung ulang selisih zona waktu; susun jadwal tidur, cahaya, dan kafein yang aman.";

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("H:mm");

    private final String endpoint;
    private final String apiKey;
    private final String model;
    private final HttpSender sender;

    public OpenAiJamService(String endpoint, String apiKey, String model) {
        this(endpoint, apiKey, model, OpenAiJamService::send);
    }

    public OpenAiJamService(String endpoint, String apiKey, String model, HttpSender sender) {
        this.endpoint = endpoint;
        this.apiKey = apiKey;
        this.model = model;
        this.sender = sender;
    }

    @Override
    public List<AiGeneratedStep> generatePlan(Trip trip, TimezoneCalculation calculation, String prompt)
            throws DomainException {
        if (prompt == null || prompt.isBlank()) {
            throw new ValidationException("Prompt tidak boleh kosong");
        }
        if (isBlank(endpoint) || isBlank(apiKey) || isBlank(model)) {
            throw new DomainException("Konfigurasi AI belum lengkap (OPENAI_ENDPOINT / OPENAI_KEY / OPENAI_MODEL)");
        }
        String url = endpoint.trim().replaceAll("/+$", "") + "/chat/completions";
        String body = buildBody(buildUserMessage(trip, calculation, prompt));
        String response;
        try {
            response = sender.post(url, apiKey, body);
        } catch (IOException e) {
            throw new DomainException("Gagal menghubungi layanan AI: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new DomainException("Permintaan AI dibatalkan", e);
        }
        return parseResponse(response);
    }

    String buildUserMessage(Trip trip, TimezoneCalculation calc, String prompt) {
        return "Rencana: " + trip.getTitle()
                + " | Jenis: " + trip.getKind().name()
                + " | Asal: " + trip.getOriginZone()
                + " | Tujuan: " + trip.getDestZone()
                + " | Berangkat: " + trip.getDepartAt()
                + " | Tiba: " + trip.getArriveAt()
                + " | Tidur biasa: " + trip.getUsualSleepTime()
                + " | Bangun biasa: " + trip.getUsualWakeTime()
                + " | Hitungan domain -> offsetMenit=" + calc.offsetMinutes()
                + ", arah=" + calc.direction().name()
                + ", jamCeil=" + calc.hoursCeil()
                + ", keparahan=" + calc.severity().name()
                + ", estimasiHari=" + calc.recoveryDays()
                + " | Konteks pengguna: " + prompt.trim();
    }

    String buildBody(String userMessage) {
        return "{\"model\":" + SimpleJson.quote(model)
                + ",\"temperature\":0.2"
                + ",\"messages\":[{\"role\":\"system\",\"content\":" + SimpleJson.quote(SYSTEM_PROMPT) + "}"
                + ",{\"role\":\"user\",\"content\":" + SimpleJson.quote(userMessage) + "}]}";
    }

    @SuppressWarnings("unchecked")
    static List<AiGeneratedStep> parseResponse(String response) throws DomainException {
        List<AiGeneratedStep> result = new ArrayList<>();
        try {
            Map<String, Object> root = (Map<String, Object>) SimpleJson.parse(response);
            List<Object> choices = (List<Object>) root.get("choices");
            Map<String, Object> message = (Map<String, Object>) ((Map<String, Object>) choices.get(0)).get("message");
            String content = (String) message.get("content");
            Object parsed = SimpleJson.parse(extractArray(content));
            for (Object element : (List<Object>) parsed) {
                AiGeneratedStep item = toStep((Map<String, Object>) element);
                if (item != null) {
                    result.add(item);
                }
            }
        } catch (RuntimeException e) {
            throw new DomainException("Respons AI tidak dapat dibaca", e);
        }
        return result;
    }

    /** Menghapus markdown fence atau teks pengantar di luar array JSON [ ... ]. */
    static String extractArray(String content) {
        int start = content.indexOf('[');
        int end = content.lastIndexOf(']');
        if (start < 0 || end < start) {
            throw new IllegalArgumentException("Array JSON tidak ditemukan");
        }
        return content.substring(start, end + 1);
    }

    private static AiGeneratedStep toStep(Map<String, Object> map) {
        Object dayObj = map.get("dayNumber");
        Object typeObj = map.get("type");
        Object timeObj = map.get("time");
        Object noteObj = map.get("note");
        if (dayObj == null || typeObj == null || timeObj == null
                || !(noteObj instanceof String note) || note.isBlank()) {
            return null;
        }
        Integer day = parseDayNumber(dayObj);
        StepType type = parseStepType(typeObj);
        LocalTime time = parseTime(timeObj);
        if (day == null || type == null || time == null) {
            return null;
        }
        return new AiGeneratedStep(day, type, time, note.trim());
    }

    private static Integer parseDayNumber(Object raw) {
        int day;
        if (raw instanceof Number number) {
            day = number.intValue();
        } else {
            try {
                day = Integer.parseInt(String.valueOf(raw).trim());
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return (day >= AdaptationStepValidator.MIN_DAY && day <= AdaptationStepValidator.MAX_DAY) ? day : null;
    }

    private static StepType parseStepType(Object raw) {
        try {
            return StepType.valueOf(String.valueOf(raw).trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static LocalTime parseTime(Object raw) {
        try {
            return LocalTime.parse(String.valueOf(raw).trim(), TIME_FORMAT);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    static String send(String url, String apiKey, String body) throws IOException, InterruptedException {
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(90))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() / 100 != 2) {
            String snippet = response.body();
            throw new IOException("HTTP " + response.statusCode() + ": "
                    + snippet.substring(0, Math.min(200, snippet.length())));
        }
        return response.body();
    }
}
