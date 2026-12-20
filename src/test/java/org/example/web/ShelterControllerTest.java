package org.example.web;

import org.example.repository.inmemory.InMemoryAdopterRepository;
import org.example.repository.inmemory.InMemoryAdoptionRequestRepository;
import org.example.repository.inmemory.InMemoryAnimalRepository;
import org.example.service.ShelterService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ShelterControllerTest {

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        ShelterService service = new ShelterService(
                new InMemoryAnimalRepository(),
                new InMemoryAdopterRepository(),
                new InMemoryAdoptionRequestRepository()
        );
        mvc = MockMvcBuilders.standaloneSetup(new ShelterController(service))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void shouldAddGetAndDeleteAnimal() throws Exception {
        addAnimal();
        mvc.perform(get("/api/animals/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Барсик"));
        mvc.perform(delete("/api/animals/1"))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/animals"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void shouldRejectInvalidAnimal() throws Exception {
        mvc.perform(post("/api/animals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"","species":"CAT","breed":"Siberian","age":3}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void shouldApproveOneRequestAndRejectTheOther() throws Exception {
        addAnimal();
        addAdopter("Иван");
        addAdopter("Мария");
        addRequest(1);
        addRequest(2);

        mvc.perform(post("/api/requests/1/approve"))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/animals/1"))
                .andExpect(jsonPath("$.status").value("ADOPTED"));
        mvc.perform(get("/api/requests"))
                .andExpect(jsonPath("$[?(@.id == 1)].status").value(contains("APPROVED")))
                .andExpect(jsonPath("$[?(@.id == 2)].status").value(contains("REJECTED")));
        mvc.perform(post("/api/requests/2/approve"))
                .andExpect(status().isConflict());
    }

    private void addAnimal() throws Exception {
        mvc.perform(post("/api/animals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Барсик","species":"CAT","breed":"Siberian","age":3}
                                """))
                .andExpect(status().isCreated());
    }

    private void addAdopter(String name) throws Exception {
        mvc.perform(post("/api/adopters")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"%s","phone":"+79001234567","mail":"test@example.com"}
                                """.formatted(name)))
                .andExpect(status().isCreated());
    }

    private void addRequest(int adopterId) throws Exception {
        mvc.perform(post("/api/requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"animalId":1,"adopterId":%d}
                                """.formatted(adopterId)))
                .andExpect(status().isCreated());
    }
}
