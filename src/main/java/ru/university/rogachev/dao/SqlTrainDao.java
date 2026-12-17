package ru.university.rogachev.dao;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;
import ru.university.rogachev.model.RoutePoint;
import ru.university.rogachev.model.Train;

import java.sql.*;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class SqlTrainDao implements TrainDao {
    private final String url;

    public SqlTrainDao(@Value("${app.db.url}") String url) {
        this.url = url;
        createTables();
    }

    private Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(url);
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
        }
        return conn;
    }

    private void createTables() {
        String trainSql = """
                CREATE TABLE IF NOT EXISTS trains(
                    number TEXT PRIMARY KEY,
                    route_name TEXT NOT NULL
                )""";

        String routeSql = """
                CREATE TABLE IF NOT EXISTS route_point (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    train_number TEXT NOT NULL,
                    point_order INTEGER NOT NULL,
                    station TEXT NOT NULL,
                    arrival_time TEXT,
                    departure_time TEXT,
                    FOREIGN KEY (train_number) REFERENCES trains(number) ON DELETE CASCADE
                )""";

        try (Connection conn = getConnection(); Statement st = conn.createStatement()) {
            st.execute(trainSql);
            st.execute(routeSql);
        } catch (SQLException e) {
            throw new RuntimeException("Не удалось подключиться к бд", e);
        }
    }

    @Override
    public void create(Train train) {
        String sql1 = "INSERT INTO trains (number, route_name) VALUES(?, ?)";
        String sql2 = "INSERT INTO route_point (train_number, point_order, station, arrival_time, departure_time) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql1); PreparedStatement ps1 = conn.prepareStatement(sql2)) {
            conn.setAutoCommit(false);
            ps.setString(1, train.getNumber());
            ps.setString(2, train.getRouteName());
            ps.executeUpdate();

            List<RoutePoint> points = train.getPoints();
            for (int i = 0; i < points.size(); i++) {
                RoutePoint point = points.get(i);
                ps1.setString(1, train.getNumber());
                ps1.setInt(2, i);
                ps1.setString(3, point.getStation());
                if (point.getArrivalTime() == null) {
                    ps1.setString(4, null);
                } else {
                    ps1.setString(4, point.getArrivalTime().toString());
                }
                if (point.getDepartureTime() == null) {
                    ps1.setString(5, null);
                } else {
                    ps1.setString(5, point.getDepartureTime().toString());
                }
                ps1.addBatch();
            }
            ps1.executeBatch();
            conn.commit();

        } catch (SQLException e) {
            throw new RuntimeException("Не удалось добавить", e);
        }
    }

    @Override
    public Train findByNumber(String number) {
        String sql = """
            SELECT t.number, t.route_name, rt.station, rt.arrival_time, rt.departure_time
            FROM trains t
            LEFT JOIN route_point rt ON t.number = rt.train_number
            WHERE t.number = ?
            ORDER BY rt.point_order;
            """;

        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, number);
            ResultSet rs = ps.executeQuery();

            Train train = null;
            while (rs.next()) {
                if (train == null) {
                    train = new Train(rs.getString("number"), rs.getString("route_name"));
                }

                String station = rs.getString("station");
                if (station == null) {
                    continue;
                }

                LocalTime arrTime = checkTime(rs.getString("arrival_time"));
                LocalTime depTime = checkTime(rs.getString("departure_time"));
                train.addPoint(new RoutePoint(station, arrTime, depTime));
            }
            return train;

        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public List<Train> findAll() {
        Map<String, Train> trains = new HashMap<>();

        String sql = """
            SELECT t.number, t.route_name, rt.station, rt.arrival_time, rt.departure_time
            FROM trains t
            LEFT JOIN route_point rt ON t.number = rt.train_number
            ORDER BY t.number, rt.point_order;
            """;

        try (Connection conn = getConnection(); Statement st = conn.createStatement()) {
            ResultSet rs = st.executeQuery(sql);
            while (rs.next()) {
                String number = rs.getString("number");

                Train train = trains.get(number);
                if (train == null) {
                    train = new Train(number, rs.getString("route_name"));
                    trains.put(number, train);
                }

                String station = rs.getString("station");
                if (station == null) {
                    continue;
                }

                LocalTime arrTime = checkTime(rs.getString("arrival_time"));
                LocalTime depTime = checkTime(rs.getString("departure_time"));
                train.addPoint(new RoutePoint(station, arrTime, depTime));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }

        return new ArrayList<>(trains.values());
    }

    @Override
    public void delete(String number) {
        String sql = "DELETE FROM trains WHERE number = ?";

        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, number);
            ps.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException("Не удалось удалить", e);
        }
    }

    private LocalTime checkTime(String time) {
        if (time == null) {
            return null;
        } else {
            return LocalTime.parse(time);
        }
    }

}
