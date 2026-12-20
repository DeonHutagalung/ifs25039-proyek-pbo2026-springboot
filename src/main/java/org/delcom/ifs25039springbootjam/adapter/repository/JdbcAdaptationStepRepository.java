package org.delcom.ifs25039springbootjam.adapter.repository;

import org.delcom.ifs25039springbootjam.domain.entity.AdaptationStep;
import org.delcom.ifs25039springbootjam.domain.entity.StepType;
import org.delcom.ifs25039springbootjam.domain.exception.DomainException;
import org.delcom.ifs25039springbootjam.domain.exception.EntityNotFoundException;
import org.delcom.ifs25039springbootjam.domain.repository.IAdaptationStepRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Implementasi JDBC (PreparedStatement tanpa ORM) untuk IAdaptationStepRepository. */
public class JdbcAdaptationStepRepository implements IAdaptationStepRepository {

    private static final String COLUMNS = "id, trip_id, user_id, day_number, type, step_time, note, "
            + "done, proof_path, created_at";
    private static final String ORDER = " ORDER BY day_number ASC, step_time ASC, id ASC";

    private final DataSource dataSource;

    public JdbcAdaptationStepRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public AdaptationStep save(AdaptationStep s) throws DomainException {
        String sql = "INSERT INTO adaptation_steps (trip_id, user_id, day_number, type, step_time, note, "
                + "done, proof_path, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, s.getTripId());
            ps.setInt(2, s.getUserId());
            ps.setInt(3, s.getDayNumber());
            ps.setString(4, s.getType().name());
            ps.setTime(5, Time.valueOf(s.getTime()));
            ps.setString(6, s.getNote());
            ps.setBoolean(7, s.isDone());
            ps.setString(8, s.getProofPath());
            ps.setTimestamp(9, Timestamp.valueOf(s.getCreatedAt()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return new AdaptationStep(keys.getInt(1), s.getTripId(), s.getUserId(),
                        s.getDayNumber(), s.getType(), s.getTime(), s.getNote(),
                        s.isDone(), s.getProofPath(), s.getCreatedAt());
            }
        } catch (SQLException e) {
            throw SchemaInitializer.wrap(e);
        }
    }

    @Override
    public AdaptationStep update(AdaptationStep s) throws DomainException {
        String sql = "UPDATE adaptation_steps SET day_number = ?, type = ?, step_time = ?, note = ?, "
                + "done = ?, proof_path = ? WHERE id = ?";
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, s.getDayNumber());
            ps.setString(2, s.getType().name());
            ps.setTime(3, Time.valueOf(s.getTime()));
            ps.setString(4, s.getNote());
            ps.setBoolean(5, s.isDone());
            ps.setString(6, s.getProofPath());
            ps.setInt(7, s.getId());
            if (ps.executeUpdate() == 0) {
                throw new EntityNotFoundException("Langkah Adaptasi", s.getId());
            }
            return s;
        } catch (SQLException e) {
            throw SchemaInitializer.wrap(e);
        }
    }

    @Override
    public Optional<AdaptationStep> findById(Integer id) throws DomainException {
        String sql = "SELECT " + COLUMNS + " FROM adaptation_steps WHERE id = ?";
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
    public List<AdaptationStep> findAll() throws DomainException {
        return query("SELECT " + COLUMNS + " FROM adaptation_steps" + ORDER, null);
    }

    @Override
    public List<AdaptationStep> findByTripId(int tripId) throws DomainException {
        return query("SELECT " + COLUMNS + " FROM adaptation_steps WHERE trip_id = ?" + ORDER, tripId);
    }

    @Override
    public List<AdaptationStep> findByUserId(int userId) throws DomainException {
        return query("SELECT " + COLUMNS + " FROM adaptation_steps WHERE user_id = ?" + ORDER, userId);
    }

    @Override
    public void deleteByTripId(int tripId) throws DomainException {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM adaptation_steps WHERE trip_id = ?")) {
            ps.setInt(1, tripId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw SchemaInitializer.wrap(e);
        }
    }

    @Override
    public void deleteById(Integer id) throws DomainException {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM adaptation_steps WHERE id = ?")) {
            ps.setInt(1, id);
            if (ps.executeUpdate() == 0) {
                throw new EntityNotFoundException("Langkah Adaptasi", id);
            }
        } catch (SQLException e) {
            throw SchemaInitializer.wrap(e);
        }
    }

    private List<AdaptationStep> query(String sql, Integer filterId) throws DomainException {
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (filterId != null) {
                ps.setInt(1, filterId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<AdaptationStep> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(map(rs));
                }
                return result;
            }
        } catch (SQLException e) {
            throw SchemaInitializer.wrap(e);
        }
    }

    private static AdaptationStep map(ResultSet rs) throws SQLException {
        return new AdaptationStep(
                rs.getInt("id"),
                rs.getInt("trip_id"),
                rs.getInt("user_id"),
                rs.getInt("day_number"),
                StepType.valueOf(rs.getString("type")),
                rs.getTime("step_time").toLocalTime(),
                rs.getString("note"),
                rs.getBoolean("done"),
                rs.getString("proof_path"),
                rs.getTimestamp("created_at").toLocalDateTime());
    }
}
