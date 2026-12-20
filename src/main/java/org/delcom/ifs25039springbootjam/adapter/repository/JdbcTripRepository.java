package org.delcom.ifs25039springbootjam.adapter.repository;

import org.delcom.ifs25039springbootjam.domain.entity.Trip;
import org.delcom.ifs25039springbootjam.domain.entity.TripKind;
import org.delcom.ifs25039springbootjam.domain.exception.DomainException;
import org.delcom.ifs25039springbootjam.domain.exception.EntityNotFoundException;
import org.delcom.ifs25039springbootjam.domain.repository.ITripRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Implementasi JDBC (PreparedStatement tanpa ORM) untuk ITripRepository. */
public class JdbcTripRepository implements ITripRepository {

    private static final String COLUMNS = "id, user_id, title, kind, origin_zone, dest_zone, "
            + "depart_at, arrive_at, usual_sleep_time, usual_wake_time, shift_hours, image_path, updated_at";
    private static final String ORDER = " ORDER BY updated_at DESC, id DESC";

    private final DataSource dataSource;

    public JdbcTripRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Trip save(Trip t) throws DomainException {
        String sql = "INSERT INTO trips (user_id, title, kind, origin_zone, dest_zone, depart_at, arrive_at, "
                + "usual_sleep_time, usual_wake_time, shift_hours, image_path, updated_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, t.getUserId());
            bindFields(ps, 2, t);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return new Trip(keys.getInt(1), t.getUserId(), t.getTitle(), t.getKind(),
                        t.getOriginZone(), t.getDestZone(), t.getDepartAt(), t.getArriveAt(),
                        t.getUsualSleepTime(), t.getUsualWakeTime(), t.getShiftHours(),
                        t.getImagePath(), t.getUpdatedAt());
            }
        } catch (SQLException e) {
            throw SchemaInitializer.wrap(e);
        }
    }

    @Override
    public Trip update(Trip t) throws DomainException {
        String sql = "UPDATE trips SET title = ?, kind = ?, origin_zone = ?, dest_zone = ?, "
                + "depart_at = ?, arrive_at = ?, usual_sleep_time = ?, usual_wake_time = ?, "
                + "shift_hours = ?, image_path = ?, updated_at = ? WHERE id = ?";
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            int nextIndex = bindFields(ps, 1, t);
            ps.setInt(nextIndex, t.getId());
            if (ps.executeUpdate() == 0) {
                throw new EntityNotFoundException("Rencana Trip", t.getId());
            }
            return t;
        } catch (SQLException e) {
            throw SchemaInitializer.wrap(e);
        }
    }

    @Override
    public Optional<Trip> findById(Integer id) throws DomainException {
        String sql = "SELECT " + COLUMNS + " FROM trips WHERE id = ?";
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
    public List<Trip> findAll() throws DomainException {
        return query("SELECT " + COLUMNS + " FROM trips" + ORDER, null);
    }

    @Override
    public List<Trip> findByUserId(int userId) throws DomainException {
        return query("SELECT " + COLUMNS + " FROM trips WHERE user_id = ?" + ORDER, userId);
    }

    @Override
    public void deleteById(Integer id) throws DomainException {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM trips WHERE id = ?")) {
            ps.setInt(1, id);
            if (ps.executeUpdate() == 0) {
                throw new EntityNotFoundException("Rencana Trip", id);
            }
        } catch (SQLException e) {
            throw SchemaInitializer.wrap(e);
        }
    }

    private List<Trip> query(String sql, Integer userId) throws DomainException {
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (userId != null) {
                ps.setInt(1, userId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Trip> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(map(rs));
                }
                return result;
            }
        } catch (SQLException e) {
            throw SchemaInitializer.wrap(e);
        }
    }

    private static int bindFields(PreparedStatement ps, int start, Trip t) throws SQLException {
        int idx = start;
        ps.setString(idx++, t.getTitle());
        ps.setString(idx++, t.getKind().name());
        ps.setString(idx++, t.getOriginZone());
        ps.setString(idx++, t.getDestZone());
        ps.setTimestamp(idx++, Timestamp.valueOf(t.getDepartAt()));
        ps.setTimestamp(idx++, Timestamp.valueOf(t.getArriveAt()));
        ps.setTime(idx++, Time.valueOf(t.getUsualSleepTime()));
        ps.setTime(idx++, Time.valueOf(t.getUsualWakeTime()));
        if (t.getShiftHours() == null) {
            ps.setNull(idx++, Types.INTEGER);
        } else {
            ps.setInt(idx++, t.getShiftHours());
        }
        ps.setString(idx++, t.getImagePath());
        ps.setTimestamp(idx++, Timestamp.valueOf(t.getUpdatedAt()));
        return idx;
    }

    private static Trip map(ResultSet rs) throws SQLException {
        int shiftRaw = rs.getInt("shift_hours");
        Integer shiftHours = rs.wasNull() ? null : shiftRaw;
        return new Trip(
                rs.getInt("id"),
                rs.getInt("user_id"),
                rs.getString("title"),
                TripKind.valueOf(rs.getString("kind")),
                rs.getString("origin_zone"),
                rs.getString("dest_zone"),
                rs.getTimestamp("depart_at").toLocalDateTime(),
                rs.getTimestamp("arrive_at").toLocalDateTime(),
                rs.getTime("usual_sleep_time").toLocalTime(),
                rs.getTime("usual_wake_time").toLocalTime(),
                shiftHours,
                rs.getString("image_path"),
                rs.getTimestamp("updated_at").toLocalDateTime());
    }
}
