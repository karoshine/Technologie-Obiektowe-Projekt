package pl.agh.edu.targi.auth;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.agh.edu.targi.common.NotFoundException;
import pl.agh.edu.targi.firma.DostawcaUslug;
import pl.agh.edu.targi.firma.DostawcaUslugRepository;

@Service
@Transactional(readOnly = true)
public class AuthService {

    private final AktualnyUzytkownik aktualnyUzytkownik;
    private final DostawcaUslugRepository dostawcaUslugRepository;

    public AuthService(AktualnyUzytkownik aktualnyUzytkownik,
            DostawcaUslugRepository dostawcaUslugRepository) {
        this.aktualnyUzytkownik = aktualnyUzytkownik;
        this.dostawcaUslugRepository = dostawcaUslugRepository;
    }

    public List<ProfilUzytkownikaDto> dostepneProfile() {
        List<ProfilUzytkownikaDto> profile = new ArrayList<>();
        profile.add(ProfilUzytkownikaDto.biuro());
        profile.add(ProfilUzytkownikaDto.ksiegowosc());
        dostawcaUslugRepository.findAll().stream()
                .sorted(Comparator.comparing(DostawcaUslug::getNazwa, String.CASE_INSENSITIVE_ORDER))
                .map(ProfilUzytkownikaDto::dostawca)
                .forEach(profile::add);
        return Collections.unmodifiableList(profile);
    }

    public ProfilUzytkownikaDto aktualnyProfil() {
        KontekstUzytkownika kontekst = aktualnyUzytkownik.pobierz();
        return switch (kontekst.rola()) {
            case BIURO -> ProfilUzytkownikaDto.biuro();
            case KSIEGOWOSC -> ProfilUzytkownikaDto.ksiegowosc();
            case DOSTAWCA -> {
                DostawcaUslug dostawca = dostawcaUslugRepository.findById(kontekst.dostawcaId())
                        .orElseThrow(() -> new NotFoundException("Dostawca usług", kontekst.dostawcaId()));
                yield ProfilUzytkownikaDto.dostawca(dostawca);
            }
        };
    }
}
