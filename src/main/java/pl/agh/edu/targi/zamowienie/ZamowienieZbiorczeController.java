package pl.agh.edu.targi.zamowienie;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/zamowienia")
public class ZamowienieZbiorczeController {

    private final ZamowienieZbiorczeService service;

    public ZamowienieZbiorczeController(ZamowienieZbiorczeService service) {
        this.service = service;
    }

    @GetMapping
    public List<ZamowienieZbiorczeResponse> findAll(@RequestParam(required = false) Long umowaId) {
        return service.findAll(umowaId);
    }
}
