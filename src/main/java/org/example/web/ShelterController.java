package org.example.web;

import org.example.core.Adopter;
import org.example.core.AdoptionRequest;
import org.example.core.Animal;
import org.example.core.enums.Species;
import org.example.service.ShelterService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ShelterController {

    private final ShelterService service;

    public ShelterController(ShelterService service) {
        this.service = service;
    }

    @GetMapping("/animals")
    public List<Animal> getAnimals() {
        return service.getAllAnimals();
    }

    @GetMapping("/animals/{id}")
    public Animal getAnimal(@PathVariable("id") Long id) {
        return service.getAnimal(id);
    }

    @PostMapping("/animals")
    @ResponseStatus(HttpStatus.CREATED)
    public Animal addAnimal(@RequestBody AnimalInput input) {
        if (input.age() == null) {
            throw new IllegalArgumentException("Возраст не указан");
        }
        return service.addAnimal(new Animal(
                input.name(), input.species(), input.breed(), input.age()
        ));
    }

    @DeleteMapping("/animals/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAnimal(@PathVariable("id") Long id) {
        service.deleteAnimal(id);
    }

    @GetMapping("/adopters")
    public List<Adopter> getAdopters() {
        return service.getAllAdopters();
    }

    @PostMapping("/adopters")
    @ResponseStatus(HttpStatus.CREATED)
    public Adopter addAdopter(@RequestBody AdopterInput input) {
        return service.addAdopter(new Adopter(
                input.fullName(), input.phone(), input.mail()
        ));
    }

    @GetMapping("/requests")
    public List<AdoptionRequest> getRequests() {
        return service.getAllRequests();
    }

    @PostMapping("/requests")
    @ResponseStatus(HttpStatus.CREATED)
    public AdoptionRequest createRequest(@RequestBody RequestInput input) {
        if (input.animalId() == null || input.adopterId() == null) {
            throw new IllegalArgumentException("Выберите животное и усыновителя");
        }
        return service.createRequest(input.animalId(), input.adopterId());
    }

    @PostMapping("/requests/{id}/approve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void approveRequest(@PathVariable("id") Long id) {
        service.approveRequest(id);
    }

    public record AnimalInput(String name, Species species, String breed, Integer age) {
    }

    public record AdopterInput(String fullName, String phone, String mail) {
    }

    public record RequestInput(Long animalId, Long adopterId) {
    }
}
