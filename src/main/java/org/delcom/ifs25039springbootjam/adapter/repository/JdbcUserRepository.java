package org.delcom.ifs25039springbootjam.adapter.repository;

import org.delcom.ifs25039springbootjam.domain.entity.Chronotype;
import org.delcom.ifs25039springbootjam.domain.entity.Role;
import org.delcom.ifs25039springbootjam.domain.entity.User;
import org.delcom.ifs25039springbootjam.domain.exception.DomainException;
import org.delcom.ifs25039springbootjam.domain.exception.EntityNotFoundException;
import org.delcom.ifs25039springbootjam.domain.exception.ValidationException;
import org.delcom.ifs25039springbootjam.domain.repository.IUserRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Implementasi JDBC (PreparedStatement tanpa ORM) untuk IUserRepository. */
public class JdbcUserRepository implements IUserRepository {

    private static final String COLUMNS = "id, username, password_hash, full_name, role, photo_path, "
            + "chronotype, monthly_target, work_hours_per_month";
    private static final String UNIQUE_VIOLATION = "23505";

    private final DataSource dataSource;

    public JdbcUserRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public User save(String username, String passwordHash, String fullName, Role role) throws DomainException {
        return save(new User(null, username, passwordHash, fullName, role, null));
    }

    @Override
    public User save(User u) throws DomainException {
        String sql = "INSERT INTO users (username, password_hash, full_name, role, photo_path, "
                + "chronotype, monthly_target, work_hours_per_month) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.getUsername());
            ps.setString(2, u.getPasswordHash());
            ps.setString(3, u.getFullName());
            ps.setString(4, u.getRole().name());
            ps.setString(5, u.getPhotoPath());
            ps.setString(6, u.getChronotype() == null ? null : u.getChronotype().name());
            setNullableLong(ps, 7, u.getMonthlyTarget());
            setNullableInt(ps, 8, u.getWorkHoursPerMonth());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return new User(keys.getInt(1), u.getUsername(), u.getPasswordHash(), u.getFullName(),
                        u.getRole(), u.getPhotoPath(), u.getChronotype(),
                        u.getMonthlyTarget(), u.getWorkHoursPerMonth());
            }
        } catch (SQLException e) {
            if (UNIQUE_VIOLATION.equals(e.getSQLState())) {
                throw new ValidationException("Username sudah dipakai");
            }
            throw SchemaInitializer.wrap(e);
        }
    }

    @Override
    public User update(User u) throws DomainException {
        String sql = "UPDATE users SET password_hash = ?, full_name = ?, role = ?, photo_path = ?, "
                + "chronotype = ?, monthly_target = ?, work_hours_per_month = ? WHERE id = ?";
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, u.getPasswordHash());
            ps.setString(2, u.getFullName());
            ps.setString(3, u.getRole().name());
            ps.setString(4, u.getPhotoPath());
            ps.setString(5, u.getChronotype() == null ? null : u.getChronotype().name());
            setNullableLong(ps, 6, u.getMonthlyTarget());
            setNullableInt(ps, 7, u.getWorkHoursPerMonth());
            ps.setInt(8, u.getId());
            if (ps.executeUpdate() == 0) {
                throw new EntityNotFoundException("Pengguna", u.getId());
            }
            return u;
        } catch (SQLException e) {
            throw SchemaInitializer.wrap(e);
        }
    }

    @Override
    public Optional<User> findById(Integer id) throws DomainException {
        return queryOne("SELECT " + COLUMNS + " FROM users WHERE id = ?", ps -> ps.setInt(1, id));
    }

    @Override
    public Optional<User> findByUsername(String username) throws DomainException {
        return queryOne("SELECT " + COLUMNS + " FROM users WHERE username = ?", ps -> ps.setString(1, username));
    }

    @Override
    public List<User> findAll() throws DomainException {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT " + COLUMNS + " FROM users ORDER BY id");
             ResultSet rs = ps.executeQuery()) {
            List<User> result = new ArrayList<>();
            while (rs.next()) {
                result.add(map(rs));
            }
            return result;
        } catch (SQLException e) {
            throw SchemaInitializer.wrap(e);
        }
    }

    @Override
    public void deleteById(Integer id) throws DomainException {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM users WHERE id = ?")) {
            ps.setInt(1, id);
            if (ps.executeUpdate() == 0) {
                throw new EntityNotFoundException("Pengguna", id);
            }
        } catch (SQLException e) {
            throw SchemaInitializer.wrap(e);
        }
    }

    @FunctionalInterface
    private interface Binder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    private Optional<User> queryOne(String sql, Binder binder) throws DomainException {
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw SchemaInitializer.wrap(e);
        }
    }

    private static void setNullableLong(PreparedStatement ps, int index, Long value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.BIGINT);
        } else {
            ps.setLong(index, value);
        }
    }

    private static void setNullableInt(PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.INTEGER);
        } else {
            ps.setInt(index, value);
        }
    }

    private static User map(ResultSet rs) throws SQLException {
        String chronoStr = rs.getString("chronotype");
        Chronotype chronotype = chronoStr == null ? null : Chronotype.valueOf(chronoStr);
        long targetRaw = rs.getLong("monthly_target");
        Long monthlyTarget = rs.wasNull() ? null : targetRaw;
        int hoursRaw = rs.getInt("work_hours_per_month");
        Integer workHours = rs.wasNull() ? null : hoursRaw;
        return new User(
                rs.getInt("id"),
                rs.getString("username"),
                rs.getString("password_hash"),
                rs.getString("full_name"),
                Role.valueOf(rs.getString("role")),
                rs.getString("photo_path"),
                chronotype,
                monthlyTarget,
                workHours);
    }
}
