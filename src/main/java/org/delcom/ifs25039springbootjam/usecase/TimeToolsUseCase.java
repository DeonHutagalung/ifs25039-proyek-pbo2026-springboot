package org.delcom.ifs25039springbootjam.usecase;

import org.delcom.ifs25039springbootjam.domain.entity.TimeBankSummary;
import org.delcom.ifs25039springbootjam.domain.entity.TimeEntry;
import org.delcom.ifs25039springbootjam.domain.entity.TimeEntryKind;
import org.delcom.ifs25039springbootjam.domain.entity.User;
import org.delcom.ifs25039springbootjam.domain.exception.DomainException;
import org.delcom.ifs25039springbootjam.domain.exception.EntityNotFoundException;
import org.delcom.ifs25039springbootjam.domain.exception.ValidationException;
import org.delcom.ifs25039springbootjam.domain.repository.ITimeEntryRepository;
import org.delcom.ifs25039springbootjam.domain.repository.IUserRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/** Use case pengelolaan Time Bank (tabungan fokus, penarikan hiburan, dan audit waktu terbuang). */
public class TimeToolsUseCase {

    private static final int MAX_TITLE_LENGTH = 200;
    private static final int MAX_MINUTES = 1440;

    private final ITimeEntryRepository entries;
    private final IUserRepository users;
    private final Clock clock;

    public TimeToolsUseCase(ITimeEntryRepository entries, IUserRepository users, Clock clock) {
        this.entries = entries;
        this.users = users;
        this.clock = clock;
    }

    public TimeEntry recordEntry(int userId, TimeEntryKind kind, String title, int minutes) throws DomainException {
        validateUserId(userId);
        if (kind == null) {
            throw new ValidationException("Jenis catatan waktu wajib dipilih");
        }
        if (title == null || title.isBlank()) {
            throw new ValidationException("Keterangan aktivitas tidak boleh kosong");
        }
        String cleanedTitle = title.trim();
        if (cleanedTitle.length() > MAX_TITLE_LENGTH) {
            throw new ValidationException("Keterangan maksimal 200 karakter");
        }
        if (minutes <= 0 || minutes > MAX_MINUTES) {
            throw new ValidationException("Durasi harus antara 1 sampai 1440 menit");
        }
        if (kind == TimeEntryKind.WITHDRAW) {
            TimeBankSummary current = getSummary(userId);
            if (minutes > current.balanceMinutes()) {
                throw new ValidationException(
                        "Saldo waktu tidak cukup (tersisa " + current.balanceMinutes() + " menit)");
            }
        }
        return entries.save(new TimeEntry(null, userId, kind, cleanedTitle, minutes, LocalDateTime.now(clock)));
    }

    public List<TimeEntry> listEntries(int userId) throws DomainException {
        validateUserId(userId);
        return entries.findByUserId(userId).stream()
                .sorted(Comparator.comparing(TimeEntry::getCreatedAt).reversed()
                        .thenComparingInt(e -> e.getId() == null ? 0 : -e.getId()))
                .toList();
    }

    public void deleteEntry(int userId, int entryId) throws DomainException {
        validateUserId(userId);
        if (entryId <= 0) {
            throw new ValidationException("ID catatan tidak valid");
        }
        TimeEntry entry = entries.findById(entryId)
                .orElseThrow(() -> new EntityNotFoundException("Catatan Waktu", entryId));
        if (entry.getUserId() != userId) {
            throw new ValidationException("Catatan waktu bukan milik Anda");
        }
        entries.deleteById(entryId);
    }

    public TimeBankSummary getSummary(int userId) throws DomainException {
        validateUserId(userId);
        User user = users.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("Pengguna", userId));
        List<TimeEntry> list = entries.findByUserId(userId);
        int deposit = 0;
        int withdraw = 0;
        int loss = 0;
        for (TimeEntry entry : list) {
            if (entry.getKind() == TimeEntryKind.DEPOSIT) {
                deposit += entry.getMinutes();
            } else if (entry.getKind() == TimeEntryKind.WITHDRAW) {
                withdraw += entry.getMinutes();
            } else {
                loss += entry.getMinutes();
            }
        }
        int balance = Math.max(0, deposit - withdraw);
        Long hourly = user.hourlyValue();
        Long lossRupiah = hourly == null ? null : (loss * hourly) / 60;
        return new TimeBankSummary(deposit, withdraw, balance, loss, lossRupiah);
    }

    private static void validateUserId(int userId) throws ValidationException {
        if (userId <= 0) {
            throw new ValidationException("ID pengguna tidak valid");
        }
    }
}
