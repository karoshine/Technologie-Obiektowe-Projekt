package pl.agh.edu.targi.zamowienie;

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

@RestController
@RequestMapping("/api/zamowienia-uslug")
public class ZamowienieUslugiController {

    private final ZamowienieUslugiService service;

    public ZamowienieUslugiController(ZamowienieUslugiService service) {
        this.service = service;
    }

    @GetMapping
    public List<ZamowienieUslugiResponse> findAll(@RequestParam(required = false) Long umowaId) {
        return service.findAll(umowaId);
    }

    @GetMapping("/{id}")
    public ZamowienieUslugiResponse findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ZamowienieUslugiResponse create(@Valid @RequestBody ZamowienieUslugiRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public ZamowienieUslugiResponse update(@PathVariable Long id,
            @Valid @RequestBody ZamowienieUslugiRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
