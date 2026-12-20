package org.delcom.ifs25039springbootjam.usecase;

import org.delcom.ifs25039springbootjam.domain.entity.AdaptationStep;
import org.delcom.ifs25039springbootjam.domain.entity.AiGeneratedStep;
import org.delcom.ifs25039springbootjam.domain.entity.Role;
import org.delcom.ifs25039springbootjam.domain.entity.StepType;
import org.delcom.ifs25039springbootjam.domain.entity.Trip;
import org.delcom.ifs25039springbootjam.domain.entity.TripKind;
import org.delcom.ifs25039springbootjam.domain.entity.User;
import org.delcom.ifs25039springbootjam.domain.exception.EntityNotFoundException;
import org.delcom.ifs25039springbootjam.domain.exception.ValidationException;
import org.delcom.ifs25039springbootjam.support.InMemoryAdaptationStepRepository;
import org.delcom.ifs25039springbootjam.support.InMemoryTripRepository;
import org.delcom.ifs25039springbootjam.support.InMemoryUserRepository;
import org.delcom.ifs25039springbootjam.support.StubJamAiService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Menguji JamAiUseCase: pengiriman kalkulasi domain, pemfilteran output AI, dan applySchedule. */
class JamAiUseCaseTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-04-01T00:00:00Z"), ZoneId.of("Asia/Jakarta"));

    private StubJamAiService aiService;
    private JamAiUseCase aiUseCase;
    private TripUseCase tripUseCase;
    private User user;
    private User other;
    private Trip trip;

    @BeforeEach
    void setUp() throws Exception {
        InMemoryUserRepository userRepo = new InMemoryUserRepository();
        InMemoryTripRepository tripRepo = new InMemoryTripRepository();
        InMemoryAdaptationStepRepository stepRepo = new InMemoryAdaptationStepRepository();
        aiService = new StubJamAiService();
        aiUseCase = new JamAiUseCase(aiService, tripRepo, stepRepo, FIXED_CLOCK);
        tripUseCase = new TripUseCase(tripRepo, stepRepo, userRepo, FIXED_CLOCK);

        user = userRepo.save("pengguna", "h", "Pengguna", Role.USER);
        other = userRepo.save("lain", "h", "Lain", Role.USER);
        LocalDateTime depart = LocalDateTime.of(2026, 4, 2, 8, 0);
        trip = tripUseCase.createTrip(user.getId(), "Jakarta - Seoul", TripKind.TRAVEL,
                "Asia/Jakarta", "Asia/Seoul", depart, depart.plusHours(7),
                LocalTime.of(22, 0), LocalTime.of(6, 0), null, null);
    }

    @Test
    void generateScheduleFiltersInvalidItemsAndRespectsDomainRules() throws Exception {
        // Kafein 20:00 sebelum SLEEP 22:00 (walaupun CAFFEINE muncul lebih dulu di list!) harus dibuang
        // Day 0 & Day 8 dibuang, null item dibuang, LIGHT dalam jam tidur dibuang
        aiService.willReturn(Arrays.asList(
                null,
                new AiGeneratedStep(0, StepType.LIGHT, LocalTime.of(8, 0), "Hari invalid"),
                new AiGeneratedStep(8, StepType.LIGHT, LocalTime.of(8, 0), "Hari > 7"),
                new AiGeneratedStep(1, StepType.CAFFEINE, LocalTime.of(20, 0), "Terlalu dekat tidur"),
                new AiGeneratedStep(1, StepType.LIGHT, LocalTime.of(23, 30), "Di dalam jam tidur"),
                new AiGeneratedStep(1, StepType.SLEEP, LocalTime.of(22, 0), "Tidur malam"),
                new AiGeneratedStep(1, StepType.SLEEP, LocalTime.of(21, 0), "Duplikat SLEEP hari 1"),
                new AiGeneratedStep(1, StepType.CAFFEINE, LocalTime.of(10, 0), "Kopi pagi aman"),
                new AiGeneratedStep(2, StepType.LIGHT, LocalTime.of(7, 0), "Cahaya pagi")
        ));

        List<AiGeneratedStep> preview = aiUseCase.generateSchedule(user.getId(), trip.getId(), "  Tolong buatkan jadwal  ");
        assertThat(aiService.lastCalculation().offsetMinutes()).isEqualTo(120);
        assertThat(preview).hasSize(3);
        assertThat(preview.get(0).type()).isEqualTo(StepType.CAFFEINE);
        assertThat(preview.get(1).type()).isEqualTo(StepType.SLEEP);
        assertThat(preview.get(2).dayNumber()).isEqualTo(2);

        List<AdaptationStep> applied = aiUseCase.applySchedule(user.getId(), trip.getId(), preview);
        assertThat(applied).hasSize(3);
        assertThat(tripUseCase.listSteps(trip.getId())).hasSize(3);
    }

    @Test
    void rejectsEmptyPromptEmptyValidResultsAndInvalidApply() {
        int uid = user.getId();
        int tid = trip.getId();

        assertThatThrownBy(() -> aiUseCase.generateSchedule(0, tid, "prompt"))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> aiUseCase.generateSchedule(uid, 0, "prompt"))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> aiUseCase.generateSchedule(uid, 999, "prompt"))
                .isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> aiUseCase.generateSchedule(other.getId(), tid, "prompt"))
                .isInstanceOf(ValidationException.class);

        assertThatThrownBy(() -> aiUseCase.generateSchedule(uid, tid, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> aiUseCase.generateSchedule(uid, tid, "   "))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> aiUseCase.generateSchedule(uid, tid, "x".repeat(4001)))
                .isInstanceOf(ValidationException.class);

        aiService.willReturn(List.of(
                new AiGeneratedStep(1, StepType.LIGHT, LocalTime.of(23, 0), "Dalam tidur"),
                new AiGeneratedStep(1, StepType.SLEEP, LocalTime.of(22, 0), "  ")
        ));
        assertThatThrownBy(() -> aiUseCase.generateSchedule(uid, tid, "buatkan jadwal"))
                .isInstanceOf(ValidationException.class)
                .hasMessage("AI tidak menghasilkan jadwal yang valid");

        assertThatThrownBy(() -> aiUseCase.applySchedule(uid, tid, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> aiUseCase.applySchedule(uid, tid, List.of()))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> aiUseCase.applySchedule(uid, tid, Arrays.asList((AiGeneratedStep) null)))
                .isInstanceOf(ValidationException.class);
    }
}
