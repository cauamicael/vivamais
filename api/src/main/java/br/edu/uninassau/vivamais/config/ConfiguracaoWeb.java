package br.edu.uninassau.vivamais.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** CORS para o aplicativo e para as ferramentas de teste da equipe. */
@Configuration
public class ConfiguracaoWeb implements WebMvcConfigurer {

    private final String[] origens;

    public ConfiguracaoWeb(@Value("${vivamais.origens-permitidas}") String origens) {
        this.origens = origens.split("\s*,\s*");
    }

    @Override
    public void addCorsMappings(CorsRegistry registro) {
        registro.addMapping("/v1/**")
                .allowedOrigins(origens)
                .allowedMethods("GET", "POST", "PATCH", "PUT", "DELETE", "OPTIONS");
    }
}
