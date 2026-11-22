package ru.university.rogachev.dao;
import ru.university.rogachev.model.RoutePoint;
import ru.university.rogachev.model.Train;

import java.sql.*;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class SqlTrainDao implements TrainDao {
    private final String url;

    public SqlTrainDao(String url){
        this.url = url;
        createTables();
    }

    private Connection getConnection() throws SQLException{
        Connection conn = DriverManager.getConnection(url);
        try(Statement st = conn.createStatement()){
            st.execute("PRAGMA foreign_keys = ON");
        }
        return conn;
    }

    private void createTables(){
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

        try(Connection conn = getConnection(); Statement st  = conn.createStatement()){
            st.execute(trainSql);
            st.execute(routeSql);
        }catch (SQLException e){
            throw new RuntimeException("Не удалось подключиться к бд", e);
        }
    }

    @Override
    public void create(Train train) {
        String sql1 = "INSERT INTO trains (number, route_name) VALUES(?, ?)";
        String sql2 = "INSERT INTO route_point (train_number, point_order, station, arrival_time, departure_time) VALUES (?, ?, ?, ?, ?)";
        try(Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql1); PreparedStatement ps1 = conn.prepareStatement(sql2)){
            conn.setAutoCommit(false);
            ps.setString(1, train.getNumber());
            ps.setString(2, train.getRouteName());
            ps.executeUpdate();

            List<RoutePoint> points = train.getPoints();
            for(int i = 0; i < points.size(); i++){
                RoutePoint point = points.get(i);
                ps1.setString(1, train.getNumber());
                ps1.setInt(2, i);
                ps1.setString(3, point.getStation());
                if (point.getArrivalTime() == null){
                    ps1.setString(4, null);
                }
                else {
                    ps1.setString(4, point.getArrivalTime().toString());
                }
                if (point.getDepartureTime() == null){
                    ps1.setString(5, null);
                }
                else {
                    ps1.setString(5, point.getDepartureTime().toString());
                }
                ps1.addBatch();
            }
            ps1.executeBatch();
            conn.commit();

        }catch (SQLException e){
            throw new RuntimeException("Не удалось добавить", e);
        }
    }

    @Override
    public Train findByNumber(String number) {
        String sql = "SELECT * " +
                "FROM trains " +
                "WHERE number =  ?";

        String sql1 = "SELECT * " +
                "FROM route_point " +
                "WHERE train_number = ? "+
                "ORDER BY point_order ";
        try(Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql); PreparedStatement ps1 = conn.prepareStatement(sql1)){
            ps.setString(1, number);
            ResultSet rs = ps.executeQuery();

            if(rs.next()){
                String rn = rs.getString("route_name");
                Train train = new Train(number,  rn);

                ps1.setString(1, number);
                ResultSet rs1 = ps1.executeQuery();

                while (rs1.next()){
                    String station = rs1.getString("station");
                    LocalTime arrTime = checkTime(rs1.getString("arrival_time"));
                    LocalTime depTime = checkTime(rs1.getString("departure_time"));

                    RoutePoint rt = new RoutePoint(station, arrTime, depTime);
                    train.addPoint(rt);
                }
                return train;
            }
            return null;

        }catch (SQLException e) {
            throw new RuntimeException("Не удалось найти", e);
        }

    }

    @Override
    public List<Train> findAll() {
        List<Train> trains = new ArrayList<>();
        List<String> numbers = new ArrayList<>();

        String sql = "SELECT number FROM trains";
        try(Connection conn = getConnection(); Statement st = conn.createStatement()){
            ResultSet rs =  st.executeQuery(sql);
            while (rs.next()){
                String number = rs.getString("number");
                numbers.add(number);
            }

        }catch(SQLException e){
            throw new RuntimeException("Ошибко", e);
        }

        for(String number : numbers){
            trains.add(findByNumber(number));
        }

        return trains;
    }

    @Override
    public void delete(String number) {
        String sql = "DELETE FROM trains WHERE number = ?";

        try(Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)){

            ps.setString(1, number);
            ps.executeUpdate();

        }catch (SQLException e){
            throw new RuntimeException("Не удалось удалить",e);
        }
    }

    private LocalTime checkTime(String time){
        if(time == null){
            return null;
        }else {
            return LocalTime.parse(time);
        }
    }

}
