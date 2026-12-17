package ru.university.rogachev.controller;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import ru.university.rogachev.model.RoutePoint;
import ru.university.rogachev.model.Train;
import ru.university.rogachev.service.TrainService;

import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;

@Component
public class TrainController implements CommandLineRunner {
    private final Scanner in = new Scanner(System.in);
    private final TrainService service;

    public TrainController(TrainService service) {
        this.service = service;
    }

    @Override
    public void run(String... args){
        while (true) {
            printMenu();
            String choice = ask("Ваш выбор");
            System.out.println();
            try {
                switch (choice) {
                    case "1" -> showAll();
                    case "2" -> addTrain();
                    case "3" -> addStop();
                    case "4" -> removeTrain();
                    case "0" -> {
                        System.out.println("До свидания!");
                        return;
                    }
                    default -> System.out.println("Нет такого пункта, выберите от 0 до 4.");
                }
            } catch (RuntimeException e) {
                System.out.println("Ошибка: " + e.getMessage());
            }
            System.out.println();
        }
    }

    public void printMenu() {
        System.out.println("==============================");
        System.out.println("   РАСПИСАНИЕ ПОЕЗДОВ");
        System.out.println("==============================");
        System.out.println(" 1. Показать все поезда");
        System.out.println(" 2. Добавить поезд");
        System.out.println(" 3. Добавить остановку поезду");
        System.out.println(" 4. Удалить поезд");
        System.out.println(" 0. Выход");
        System.out.println("------------------------------");
    }

    public void showAll() {
        List<Train> trains = service.AllTrains();
        if (trains.isEmpty()) {
            System.out.println("Поездов пока нет.");
            return;
        }
        for (Train t : trains) {
            System.out.println("Поезд " + t.getNumber() + "  |  " + t.getRouteName());
            List<RoutePoint> points = t.getPoints();
            if (points.isEmpty()) {
                System.out.println("   (остановок нет)");
            } else {
                System.out.printf("   %-3s %-20s %-10s %-10s%n", "#", "Станция", "Прибытие", "Отправл.");
                for (int i = 0; i < points.size(); i++) {
                    RoutePoint p = points.get(i);
                    System.out.printf("   %-3d %-20s %-10s %-10s%n",
                            i + 1, p.getStation(), show(p.getArrivalTime()), show(p.getDepartureTime()));
                }
            }
            System.out.println();
        }
    }

    public void addTrain() {
        String number = ask("Номер поезда");
        String route = ask("Маршрут (например, Москва - Питер)");
        service.createTrain(number, route);
        System.out.println("Поезд добавлен.");
    }

    public void addStop() {
        String number = ask("Номер поезда");
        if (!service.exists(number)) {
            System.out.println("Ошибка: Поезд не найден.");
            return;
        }
        String station = ask("Станция");
        LocalTime arrival = askTime("Время прибытия (чч:мм, Enter если нет)");
        LocalTime departure = askTime("Время отправления (чч:мм, Enter если нет)");
        service.addRoute(number, station, arrival, departure);
        System.out.println("Остановка добавлена.");
    }

    public void removeTrain() {
        List<Train> trains = service.AllTrains();
        System.out.println("Список поездов: ");

        for(int i = 0; i < trains.size(); i++){
            Train train = trains.get(i);
            System.out.println((i + 1) + ". " + train.getNumber());
        }
        int number = Integer.parseInt(ask("Номер поезда для удаления"));

        if (number < 1 || number > trains.size()) {
            System.out.println("Ошибка: неверный порядковый номер.");
            return;
        }

        Train train = trains.get(number - 1);
        service.remove(train.getNumber());
        System.out.println("Поезд удалён.");
    }

    public String ask(String prompt) {
        System.out.print(prompt + ": ");
        return in.nextLine().trim();
    }

    public LocalTime askTime(String prompt) {
        while (true) {
            String s = ask(prompt);
            if (s.isEmpty()) {
                return null;
            }
            try {
                return LocalTime.parse(s);
            } catch (DateTimeParseException e) {
                System.out.println("Неверный формат, пример: 09:30");
            }
        }
    }
    public String show(LocalTime t) {
        return t == null ? "--" : t.toString();
    }
}
