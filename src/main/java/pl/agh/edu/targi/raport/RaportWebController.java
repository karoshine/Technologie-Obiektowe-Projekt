package pl.agh.edu.targi.raport;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/raport")
public class RaportWebController {

    private final RaportService raportService;

    public RaportWebController(RaportService raportService) {
        this.raportService = raportService;
    }

    @GetMapping("/umowy")
    public String raportUmow(Model model) {
        List<UmowaRaportDto> wiersze = raportService.raportUmow();
        BigDecimal sumaPowierzchni = wiersze.stream()
                .map(UmowaRaportDto::powierzchniaM2)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal sumaKwot = wiersze.stream()
                .map(UmowaRaportDto::kwota)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        model.addAttribute("wiersze", wiersze);
        model.addAttribute("sumaPowierzchni", UmowaRaportDto.formatujPowierzchnie(sumaPowierzchni));
        model.addAttribute("sumaKwot", UmowaRaportDto.formatujKwote(sumaKwot));
        return "raport/umowy";
    }
}
