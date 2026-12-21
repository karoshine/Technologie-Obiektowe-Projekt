package pl.agh.edu.targi.raport;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/raporty")
public class RaportApiController {

    private final RaportService raportService;

    public RaportApiController(RaportService raportService) {
        this.raportService = raportService;
    }

    @GetMapping("/umowy")
    public List<UmowaRaportDto> raportUmow() {
        return raportService.raportUmow();
    }
}
