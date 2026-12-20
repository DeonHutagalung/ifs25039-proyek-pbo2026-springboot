package org.delcom.ifs25039springbootjam.usecase;

import org.delcom.ifs25039springbootjam.domain.entity.Chronotype;
import org.delcom.ifs25039springbootjam.domain.entity.Role;
import org.delcom.ifs25039springbootjam.domain.entity.TimeBankSummary;
import org.delcom.ifs25039springbootjam.domain.entity.TimeEntry;
import org.delcom.ifs25039springbootjam.domain.entity.TimeEntryKind;
import org.delcom.ifs25039springbootjam.domain.entity.User;
import org.delcom.ifs25039springbootjam.domain.exception.EntityNotFoundException;
import org.delcom.ifs25039springbootjam.domain.exception.ValidationException;
import org.delcom.ifs25039springbootjam.support.InMemoryTimeEntryRepository;
import org.delcom.ifs25039springbootjam.support.InMemoryUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Menguji TimeToolsUseCase: Time Bank deposit/withdraw/loss, validasi saldo, dan hapus catatan. */
class TimeToolsUseCaseTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-06-01T02:00:00Z"), ZoneId.of("Asia/Jakarta"));

    private InMemoryTimeEntryRepository entryRepo;
    private InMemoryUserRepository userRepo;
    private TimeToolsUseCase useCase;
    private User userWithRate;
    private User userNoRate;

    @BeforeEach
    void setUp() {
        entryRepo = new InMemoryTimeEntryRepository();
        userRepo = new InMemoryUserRepository();
        useCase = new TimeToolsUseCase(entryRepo, userRepo, FIXED_CLOCK);
        userWithRate = userRepo.save(new User(null, "u1", "h", "User Satu", Role.USER, null,
                Chronotype.MORNING, 12_000_000L, 120));
        userNoRate = userRepo.save("u2", "h", "User Dua", Role.USER);
    }

    @Test
    void managesTimeBankEntriesAndLossCalculation() throws Exception {
        assertThat(TimeEntryKind.DEPOSIT.label()).contains("Tabungan");
        assertThat(TimeEntryKind.WITHDRAW.label()).contains("Hiburan");
        assertThat(TimeEntryKind.LOSS.label()).contains("Boncos");

        TimeEntry deposit = useCase.recordEntry(userWithRate.getId(), TimeEntryKind.DEPOSIT, "  Deep work  ", 60);
        TimeEntry withdraw = useCase.recordEntry(userWithRate.getId(), TimeEntryKind.WITHDRAW, "Main game", 20);
        TimeEntry loss = useCase.recordEntry(userWithRate.getId(), TimeEntryKind.LOSS, "Scrolling", 30);
        assertThat(deposit.getTitle()).isEqualTo("Deep work");
        assertThat(withdraw.getMinutes()).isEqualTo(20);
        assertThat(loss.getKind()).isEqualTo(TimeEntryKind.LOSS);
        deposit.setId(99);
        assertThat(deposit.getId()).isEqualTo(99);

        // Tambah entry raw dengan id null pada timestamp sama untuk coverage tie-breaker
        entryRepo.saveRaw(new TimeEntry(null, userWithRate.getId(), TimeEntryKind.DEPOSIT,
                "Tanpa ID", 10, LocalDateTime.now(FIXED_CLOCK)));
        assertThat(useCase.listEntries(userWithRate.getId())).hasSize(4);

        TimeBankSummary summary = useCase.getSummary(userWithRate.getId());
        assertThat(summary.depositMinutes()).isEqualTo(70);
        assertThat(summary.withdrawMinutes()).isEqualTo(20);
        assertThat(summary.balanceMinutes()).isEqualTo(50);
        assertThat(summary.lossMinutes()).isEqualTo(30);
        assertThat(summary.lossRupiah()).isEqualTo(50_000L);

        // User tanpa hourlyValue -> lossRupiah null
        useCase.recordEntry(userNoRate.getId(), TimeEntryKind.LOSS, "Terbuang", 15);
        assertThat(useCase.getSummary(userNoRate.getId()).lossRupiah()).isNull();

        // Hapus
        useCase.deleteEntry(userWithRate.getId(), loss.getId());
        assertThat(useCase.getSummary(userWithRate.getId()).lossMinutes()).isZero();
    }

    @Test
    void validatesInputsOwnershipAndInsufficientBalance() {
        int uid = userWithRate.getId();
        assertThatThrownBy(() -> useCase.recordEntry(0, TimeEntryKind.DEPOSIT, "X", 10))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> useCase.recordEntry(uid, null, "X", 10))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> useCase.recordEntry(uid, TimeEntryKind.DEPOSIT, null, 10))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> useCase.recordEntry(uid, TimeEntryKind.DEPOSIT, "  ", 10))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> useCase.recordEntry(uid, TimeEntryKind.DEPOSIT, "a".repeat(201), 10))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> useCase.recordEntry(uid, TimeEntryKind.DEPOSIT, "X", 0))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> useCase.recordEntry(uid, TimeEntryKind.DEPOSIT, "X", 1441))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> useCase.recordEntry(uid, TimeEntryKind.WITHDRAW, "Game", 10))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Saldo waktu tidak cukup");

        assertThatThrownBy(() -> useCase.getSummary(999)).isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> useCase.deleteEntry(uid, 0)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> useCase.deleteEntry(uid, 999)).isInstanceOf(EntityNotFoundException.class);

        TimeEntry otherEntry = entryRepo.save(new TimeEntry(null, userNoRate.getId(),
                TimeEntryKind.DEPOSIT, "Milik u2", 10, LocalDateTime.now(FIXED_CLOCK)));
        assertThatThrownBy(() -> useCase.deleteEntry(uid, otherEntry.getId()))
                .isInstanceOf(ValidationException.class);
    }
}
