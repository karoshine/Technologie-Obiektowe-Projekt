package pl.agh.edu.targi.auth;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import pl.agh.edu.targi.firma.DostawcaUslugRepository;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final ObjectProvider<AktualnyUzytkownik> aktualnyUzytkownikProvider;
    private final ObjectProvider<DostawcaUslugRepository> dostawcaUslugRepositoryProvider;

    public WebMvcConfig(ObjectProvider<AktualnyUzytkownik> aktualnyUzytkownikProvider,
            ObjectProvider<DostawcaUslugRepository> dostawcaUslugRepositoryProvider) {
        this.aktualnyUzytkownikProvider = aktualnyUzytkownikProvider;
        this.dostawcaUslugRepositoryProvider = dostawcaUslugRepositoryProvider;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        AktualnyUzytkownik aktualnyUzytkownik = aktualnyUzytkownikProvider.getIfAvailable();
        DostawcaUslugRepository dostawcaUslugRepository = dostawcaUslugRepositoryProvider.getIfAvailable();
        if (aktualnyUzytkownik != null && dostawcaUslugRepository != null) {
            registry.addInterceptor(new AutoryzacjaInterceptor(aktualnyUzytkownik, dostawcaUslugRepository))
                    .addPathPatterns("/api/**")
                    .excludePathPatterns("/api/auth/uzytkownicy");
        }
    }
}
