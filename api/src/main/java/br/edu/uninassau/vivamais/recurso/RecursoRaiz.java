package br.edu.uninassau.vivamais.recurso;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Verificação rápida de que a API está no ar. */
@RestController
public class RecursoRaiz {

    @GetMapping("/")
    public Map<String, String> status() {
        return Map.of(
                "aplicacao", "VIVA+ API",
                "versao", "1.0.0",
                "situacao", "no ar");
    }
}
