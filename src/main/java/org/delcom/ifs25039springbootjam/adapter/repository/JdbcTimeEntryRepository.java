package org.delcom.ifs25039springbootjam.adapter.repository;

import org.delcom.ifs25039springbootjam.domain.entity.TimeEntry;
import org.delcom.ifs25039springbootjam.domain.entity.TimeEntryKind;
import org.delcom.ifs25039springbootjam.domain.exception.DomainException;
import org.delcom.ifs25039springbootjam.domain.exception.EntityNotFoundException;
import org.delcom.ifs25039springbootjam.domain.repository.ITimeEntryRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Implementasi JDBC (PreparedStatement tanpa ORM) untuk ITimeEntryRepository. */
public class JdbcTimeEntryRepository implements ITimeEntryRepository {

    private static final String COLUMNS = "id, user_id, kind, title, minutes, created_at";
    private static final String ORDER = " ORDER BY created_at DESC, id DESC";

    private final DataSource dataSource;

    public JdbcTimeEntryRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public TimeEntry save(TimeEntry entry) throws DomainException {
        String sql = "INSERT INTO time_entries (user_id, kind, title, minutes, created_at) VALUES (?, ?, ?, ?, ?)";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, entry.getUserId());
            ps.setString(2, entry.getKind().name());
            ps.setString(3, entry.getTitle());
            ps.setInt(4, entry.getMinutes());
            ps.setTimestamp(5, Timestamp.valueOf(entry.getCreatedAt()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return new TimeEntry(keys.getInt(1), entry.getUserId(), entry.getKind(),
                        entry.getTitle(), entry.getMinutes(), entry.getCreatedAt());
            }
        } catch (SQLException e) {
            throw SchemaInitializer.wrap(e);
        }
    }

    @Override
    public TimeEntry update(TimeEntry entry) throws DomainException {
        String sql = "UPDATE time_entries SET kind = ?, title = ?, minutes = ? WHERE id = ?";
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, entry.getKind().name());
            ps.setString(2, entry.getTitle());
            ps.setInt(3, entry.getMinutes());
            ps.setInt(4, entry.getId());
            if (ps.executeUpdate() == 0) {
                throw new EntityNotFoundException("Catatan Waktu", entry.getId());
            }
            return entry;
        } catch (SQLException e) {
            throw SchemaInitializer.wrap(e);
        }
    }

    @Override
    public Optional<TimeEntry> findById(Integer id) throws DomainException {
        String sql = "SELECT " + COLUMNS + " FROM time_entries WHERE id = ?";
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw SchemaInitializer.wrap(e);
        }
    }

    @Override
    public List<TimeEntry> findAll() throws DomainException {
        return query("SELECT " + COLUMNS + " FROM time_entries" + ORDER, null);
    }

    @Override
    public List<TimeEntry> findByUserId(int userId) throws DomainException {
        return query("SELECT " + COLUMNS + " FROM time_entries WHERE user_id = ?" + ORDER, userId);
    }

    @Override
    public void deleteById(Integer id) throws DomainException {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM time_entries WHERE id = ?")) {
            ps.setInt(1, id);
            if (ps.executeUpdate() == 0) {
                throw new EntityNotFoundException("Catatan Waktu", id);
            }
        } catch (SQLException e) {
            throw SchemaInitializer.wrap(e);
        }
    }

    private List<TimeEntry> query(String sql, Integer userId) throws DomainException {
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (userId != null) {
                ps.setInt(1, userId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<TimeEntry> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(map(rs));
                }
                return result;
            }
        } catch (SQLException e) {
            throw SchemaInitializer.wrap(e);
        }
    }

    private static TimeEntry map(ResultSet rs) throws SQLException {
        return new TimeEntry(
                rs.getInt("id"),
                rs.getInt("user_id"),
                TimeEntryKind.valueOf(rs.getString("kind")),
                rs.getString("title"),
                rs.getInt("minutes"),
                rs.getTimestamp("created_at").toLocalDateTime());
    }
}
