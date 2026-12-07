package pl.agh.edu.targi.common;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class StronaGlownaController {

    @GetMapping("/")
    public String stronaGlowna() {
        return "index";
    }
}
