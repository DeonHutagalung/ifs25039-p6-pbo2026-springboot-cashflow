package org.delcom.ifs25039springbootcashflow.adapter.repository;

import org.delcom.ifs25039springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25039springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25039springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25039springbootcashflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25039springbootcashflow.domain.repository.ITransactionRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcTransactionRepository implements ITransactionRepository {

    private static final String COLUMNS = "id, user_id, description, amount, type, proof_path, created_at";
    private static final String ORDER = " ORDER BY created_at DESC, id DESC";

    private final DataSource dataSource;

    public JdbcTransactionRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Transaction save(int userId, String description, long amount, TransactionType type, String proofPath)
            throws DomainException {
        LocalDateTime now = LocalDateTime.now();
        String sql = "INSERT INTO transactions (user_id, description, amount, type, proof_path, created_at) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, userId);
            ps.setString(2, description);
            ps.setLong(3, amount);
            ps.setString(4, type.name());
            ps.setString(5, proofPath);
            ps.setTimestamp(6, Timestamp.valueOf(now));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return new Transaction(keys.getInt(1), userId, description, amount, type, proofPath, now);
            }
        } catch (SQLException e) {
            throw SchemaInitializer.wrap(e);
        }
    }

    @Override
    public Transaction save(Transaction t) throws DomainException {
        return save(t.getUserId(), t.getDescription(), t.getAmount(), t.getType(), t.getProofPath());
    }

    @Override
    public Transaction update(Transaction t) throws DomainException {
        String sql = "UPDATE transactions SET description = ?, amount = ?, type = ?, proof_path = ? WHERE id = ?";
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, t.getDescription());
            ps.setLong(2, t.getAmount());
            ps.setString(3, t.getType().name());
            ps.setString(4, t.getProofPath());
            ps.setInt(5, t.getId());
            if (ps.executeUpdate() == 0) {
                throw new EntityNotFoundException("Transaksi", t.getId());
            }
            return t;
        } catch (SQLException e) {
            throw SchemaInitializer.wrap(e);
        }
    }

    @Override
    public Optional<Transaction> findById(Integer id) throws DomainException {
        String sql = "SELECT " + COLUMNS + " FROM transactions WHERE id = ?";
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
    public List<Transaction> findAll() throws DomainException {
        return query("SELECT " + COLUMNS + " FROM transactions" + ORDER, null);
    }

    @Override
    public List<Transaction> findByUserId(int userId) throws DomainException {
        return query("SELECT " + COLUMNS + " FROM transactions WHERE user_id = ?" + ORDER, userId);
    }

    @Override
    public void deleteById(Integer id) throws DomainException {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM transactions WHERE id = ?")) {
            ps.setInt(1, id);
            if (ps.executeUpdate() == 0) {
                throw new EntityNotFoundException("Transaksi", id);
            }
        } catch (SQLException e) {
            throw SchemaInitializer.wrap(e);
        }
    }

    private List<Transaction> query(String sql, Integer userId) throws DomainException {
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (userId != null) {
                ps.setInt(1, userId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Transaction> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(map(rs));
                }
                return result;
            }
        } catch (SQLException e) {
            throw SchemaInitializer.wrap(e);
        }
    }

    private static Transaction map(ResultSet rs) throws SQLException {
        return new Transaction(
                rs.getInt("id"),
                rs.getInt("user_id"),
                rs.getString("description"),
                rs.getLong("amount"),
                TransactionType.valueOf(rs.getString("type")),
                rs.getString("proof_path"),
                rs.getTimestamp("created_at").toLocalDateTime());
    }
}
