package pl.agh.edu.targi.naleznosc;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/naleznosci")
public class NaleznoscController {

    private final NaleznoscService service;

    public NaleznoscController(NaleznoscService service) {
        this.service = service;
    }

    @GetMapping
    public List<NaleznoscResponse> findAll(@RequestParam(required = false) StatusNaleznosci status) {
        return service.findAll(status);
    }

    @GetMapping("/{id}")
    public NaleznoscResponse findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PatchMapping("/{id}/oplac")
    public NaleznoscResponse oplac(@PathVariable Long id) {
        return service.oplac(id);
    }

    @PatchMapping("/{id}/termin")
    public NaleznoscResponse zmienTermin(@PathVariable Long id,
            @Valid @RequestBody ZmianaTerminuRequest request) {
        return service.zmienTermin(id, request);
    }
}
