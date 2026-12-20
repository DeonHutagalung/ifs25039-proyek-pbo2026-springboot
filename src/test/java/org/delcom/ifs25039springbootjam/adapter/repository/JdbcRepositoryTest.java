package org.delcom.ifs25039springbootjam.adapter.repository;

import org.delcom.ifs25039springbootjam.domain.entity.AdaptationStep;
import org.delcom.ifs25039springbootjam.domain.entity.Chronotype;
import org.delcom.ifs25039springbootjam.domain.entity.Role;
import org.delcom.ifs25039springbootjam.domain.entity.StepType;
import org.delcom.ifs25039springbootjam.domain.entity.TimeEntry;
import org.delcom.ifs25039springbootjam.domain.entity.TimeEntryKind;
import org.delcom.ifs25039springbootjam.domain.entity.Trip;
import org.delcom.ifs25039springbootjam.domain.entity.TripKind;
import org.delcom.ifs25039springbootjam.domain.entity.User;
import org.delcom.ifs25039springbootjam.domain.exception.DomainException;
import org.delcom.ifs25039springbootjam.domain.exception.EntityNotFoundException;
import org.delcom.ifs25039springbootjam.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Menguji SchemaInitializer dan seluruh repository JDBC pada H2 mode PostgreSQL. */
class JdbcRepositoryTest {

    private JdbcUserRepository userRepo;
    private JdbcTripRepository tripRepo;
    private JdbcAdaptationStepRepository stepRepo;
    private JdbcTimeEntryRepository timeRepo;

    @BeforeEach
    void setUp() {
        DataSource ds = new DriverManagerDataSource(
                "jdbc:h2:mem:jdbc_" + UUID.randomUUID() + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
                "sa", "");
        SchemaInitializer.initialize(ds);
        SchemaInitializer.initialize(ds); // idempoten
        userRepo = new JdbcUserRepository(ds);
        tripRepo = new JdbcTripRepository(ds);
        stepRepo = new JdbcAdaptationStepRepository(ds);
        timeRepo = new JdbcTimeEntryRepository(ds);
    }

    @Test
    void crudUserTripAndStepsPersistInH2PostgresMode() throws Exception {
        User u1 = userRepo.save("budi", "$2a$10$hash", "Budi", Role.USER);
        assertThat(u1.getId()).isPositive();
        assertThat(userRepo.findById(u1.getId())).isPresent();
        assertThat(userRepo.findByUsername("budi")).isPresent();
        assertThat(userRepo.findByUsername("tidakada")).isEmpty();

        u1.setFullName("Budi Santoso");
        u1.setChronotype(Chronotype.MORNING);
        u1.setMonthlyTarget(12_000_000L);
        u1.setWorkHoursPerMonth(160);
        u1.setPhotoPath("avatars/budi.png");
        userRepo.update(u1);

        User reloaded = userRepo.findById(u1.getId()).orElseThrow();
        assertThat(reloaded.getChronotype()).isEqualTo(Chronotype.MORNING);
        assertThat(reloaded.getMonthlyTarget()).isEqualTo(12_000_000L);
        assertThat(reloaded.getWorkHoursPerMonth()).isEqualTo(160);

        u1.setChronotype(null);
        u1.setMonthlyTarget(null);
        u1.setWorkHoursPerMonth(null);
        userRepo.update(u1);
        User cleared = userRepo.findById(u1.getId()).orElseThrow();
        assertThat(cleared.getChronotype()).isNull();

        User u2 = userRepo.save(new User(null, "citra", "$2a$10$hash2", "Citra", Role.ADMIN, "p.png",
                Chronotype.NIGHT, 8_000_000L, 120));
        assertThat(u2.getChronotype()).isEqualTo(Chronotype.NIGHT);
        assertThat(userRepo.findAll()).hasSize(2);

        // Duplikat username -> SQLState 23505 -> ValidationException
        assertThatThrownBy(() -> userRepo.save("budi", "h", "Duplikat", Role.USER))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("dipakai");

        // Trip CRUD (TRAVEL dengan shiftHours null dan NIGHT_SHIFT dengan shiftHours non-null)
        LocalDateTime depart = LocalDateTime.of(2026, 6, 1, 8, 0);
        LocalDateTime arrive = LocalDateTime.of(2026, 6, 1, 17, 0);
        Trip travel = tripRepo.save(new Trip(null, u1.getId(), "Jakarta - Seoul", TripKind.TRAVEL,
                "Asia/Jakarta", "Asia/Seoul", depart, arrive,
                LocalTime.of(22, 0), LocalTime.of(6, 0), null, null, depart));
        Trip shift = tripRepo.save(new Trip(null, u1.getId(), "Shift Malam", TripKind.NIGHT_SHIFT,
                "Asia/Jakarta", "Asia/Jakarta", depart, arrive,
                LocalTime.of(23, 0), LocalTime.of(7, 0), -6, "img.png", depart.plusHours(1)));

        assertThat(tripRepo.findById(travel.getId())).isPresent();
        assertThat(tripRepo.findById(999)).isEmpty();
        assertThat(tripRepo.findAll()).hasSize(2);
        assertThat(tripRepo.findByUserId(u1.getId())).hasSize(2);

        travel.setTitle("Jakarta - Tokyo");
        travel.setShiftHours(2);
        tripRepo.update(travel);
        shift.setShiftHours(null);
        tripRepo.update(shift);
        assertThat(tripRepo.findById(travel.getId()).orElseThrow().getTitle()).isEqualTo("Jakarta - Tokyo");

        // AdaptationStep CRUD
        AdaptationStep s1 = stepRepo.save(new AdaptationStep(null, travel.getId(), u1.getId(), 1,
                StepType.SLEEP, LocalTime.of(21, 0), "Tidur awal", false, null, depart));
        assertThat(stepRepo.findById(s1.getId())).isPresent();
        assertThat(stepRepo.findById(999)).isEmpty();
        assertThat(stepRepo.findAll()).hasSize(1);
        assertThat(stepRepo.findByTripId(travel.getId())).hasSize(1);
        assertThat(stepRepo.findByUserId(u1.getId())).hasSize(1);

        s1.setDone(true);
        s1.setProofPath("proofs/s1.png");
        stepRepo.update(s1);
        assertThat(stepRepo.findById(s1.getId()).orElseThrow().isDone()).isTrue();

        // TimeEntry CRUD
        TimeEntry te = timeRepo.save(new TimeEntry(null, u1.getId(), TimeEntryKind.DEPOSIT, "Fokus", 30, depart));
        assertThat(timeRepo.findById(te.getId())).isPresent();
        assertThat(timeRepo.findById(999)).isEmpty();
        assertThat(timeRepo.findAll()).hasSize(1);
        assertThat(timeRepo.findByUserId(u1.getId())).hasSize(1);
        TimeEntry updatedTe = new TimeEntry(te.getId(), u1.getId(), TimeEntryKind.LOSS, "Scrolling", 15, depart);
        timeRepo.update(updatedTe);
        assertThat(timeRepo.findById(te.getId()).orElseThrow().getKind()).isEqualTo(TimeEntryKind.LOSS);
        timeRepo.deleteById(te.getId());

        stepRepo.deleteById(s1.getId());
        stepRepo.deleteByTripId(shift.getId());
        tripRepo.deleteById(travel.getId());
        tripRepo.deleteById(shift.getId());
        userRepo.deleteById(u2.getId());
        userRepo.deleteById(u1.getId());

        // Not found pada update/delete
        User missingUser = new User(999, "x", "h", "X", Role.USER, null);
        Trip missingTrip = new Trip(999, 1, "T", TripKind.TRAVEL, "Asia/Jakarta", "Asia/Seoul",
                depart, arrive, LocalTime.of(22, 0), LocalTime.of(6, 0), null, null, depart);
        AdaptationStep missingStep = new AdaptationStep(999, 1, 1, 1, StepType.SLEEP,
                LocalTime.of(22, 0), "N", false, null, depart);
        TimeEntry missingEntry = new TimeEntry(999, 1, TimeEntryKind.DEPOSIT, "X", 10, depart);

        assertThatThrownBy(() -> userRepo.update(missingUser)).isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> userRepo.deleteById(999)).isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> tripRepo.update(missingTrip)).isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> tripRepo.deleteById(999)).isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> stepRepo.update(missingStep)).isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> stepRepo.deleteById(999)).isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> timeRepo.update(missingEntry)).isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> timeRepo.deleteById(999)).isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void wrapsSqlExceptionsAcrossSchemaAndRepositories() throws Exception {
        DataSource broken = mock(DataSource.class);
        when(broken.getConnection()).thenThrow(new SQLException("koneksi terputus", "08001"));

        assertThatThrownBy(() -> SchemaInitializer.initialize(broken))
                .isInstanceOf(IllegalStateException.class);

        JdbcUserRepository brokenUser = new JdbcUserRepository(broken);
        JdbcTripRepository brokenTrip = new JdbcTripRepository(broken);
        JdbcAdaptationStepRepository brokenStep = new JdbcAdaptationStepRepository(broken);
        JdbcTimeEntryRepository brokenTime = new JdbcTimeEntryRepository(broken);

        LocalDateTime now = LocalDateTime.of(2026, 6, 1, 8, 0);
        User u = new User(1, "u", "h", "U", Role.USER, null);
        Trip t = new Trip(1, 1, "T", TripKind.TRAVEL, "Asia/Jakarta", "Asia/Seoul",
                now, now.plusHours(5), LocalTime.of(22, 0), LocalTime.of(6, 0), null, null, now);
        AdaptationStep s = new AdaptationStep(1, 1, 1, 1, StepType.SLEEP, LocalTime.of(22, 0), "N", false, null, now);
        TimeEntry te = new TimeEntry(1, 1, TimeEntryKind.DEPOSIT, "F", 10, now);

        assertThatThrownBy(() -> brokenUser.save(u)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> brokenUser.update(u)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> brokenUser.findById(1)).isInstanceOf(DomainException.class);
        assertThatThrownBy(brokenUser::findAll).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> brokenUser.deleteById(1)).isInstanceOf(DomainException.class);

        assertThatThrownBy(() -> brokenTrip.save(t)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> brokenTrip.update(t)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> brokenTrip.findById(1)).isInstanceOf(DomainException.class);
        assertThatThrownBy(brokenTrip::findAll).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> brokenTrip.deleteById(1)).isInstanceOf(DomainException.class);

        assertThatThrownBy(() -> brokenStep.save(s)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> brokenStep.update(s)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> brokenStep.findById(1)).isInstanceOf(DomainException.class);
        assertThatThrownBy(brokenStep::findAll).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> brokenStep.deleteByTripId(1)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> brokenStep.deleteById(1)).isInstanceOf(DomainException.class);

        assertThatThrownBy(() -> brokenTime.save(te)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> brokenTime.update(te)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> brokenTime.findById(1)).isInstanceOf(DomainException.class);
        assertThatThrownBy(brokenTime::findAll).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> brokenTime.deleteById(1)).isInstanceOf(DomainException.class);
    }
}
