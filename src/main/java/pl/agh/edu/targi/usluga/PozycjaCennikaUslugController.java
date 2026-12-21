package pl.agh.edu.targi.usluga;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pl.agh.edu.targi.firma.RodzajUslugi;

@RestController
@RequestMapping("/api/cennik-uslug")
public class PozycjaCennikaUslugController {

    private final PozycjaCennikaUslugService service;

    public PozycjaCennikaUslugController(PozycjaCennikaUslugService service) {
        this.service = service;
    }

    @GetMapping
    public List<PozycjaCennikaUslugResponse> findAll(
            @RequestParam(required = false) RodzajUslugi rodzajUslugi,
            @RequestParam(required = false) Boolean wymagaZabudowy) {
        return service.findAll(rodzajUslugi, wymagaZabudowy);
    }

    @GetMapping("/{id}")
    public PozycjaCennikaUslugResponse findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PozycjaCennikaUslugResponse create(@Valid @RequestBody PozycjaCennikaUslugRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public PozycjaCennikaUslugResponse update(@PathVariable Long id,
                                              @Valid @RequestBody PozycjaCennikaUslugRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}