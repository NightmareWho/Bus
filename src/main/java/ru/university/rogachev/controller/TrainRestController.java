package ru.university.rogachev.controller;

import org.springframework.web.bind.annotation.*;
import ru.university.rogachev.model.Train;
import ru.university.rogachev.service.TrainService;

import java.util.List;

@RestController
@RequestMapping("/api/trains")
public class TrainRestController {
    private  final TrainService service;

    public TrainRestController(TrainService service) {
        this.service = service;
    }

    record CreateTrainRequest(String number, String routeName) {}

    @GetMapping
    public List<Train> getAll() {
        return service.AllTrains();
    }

    @PostMapping
    public void createTrain(@RequestBody CreateTrainRequest req) {
        service.createTrain(req.number, req.routeName);
    }

    @DeleteMapping
    public void delete(@RequestBody CreateTrainRequest req) {
        service.remove(req.number);
    }
}
