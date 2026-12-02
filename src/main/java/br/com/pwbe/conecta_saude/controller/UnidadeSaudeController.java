package br.com.pwbe.conecta_saude.controller;

import br.com.pwbe.conecta_saude.dto.UnidadeDetalhesDTO;
import br.com.pwbe.conecta_saude.service.UnidadeSaudeService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/unidades")
public class UnidadeSaudeController {

    @Autowired
    private UnidadeSaudeService unidadeService;

    @GetMapping
    public String listar(
            @RequestParam(required = false) String pesquisa,
            Model model) {

        model.addAttribute("unidades",
                unidadeService.listar(pesquisa));

        model.addAttribute("pesquisa", pesquisa);

        return "unidades";
    }

    @GetMapping("/{id}")
    public String detalhes(@PathVariable Long id, Model model) {

        try {
            UnidadeDetalhesDTO unidade =
                    unidadeService.buscarDetalhes(id);

            model.addAttribute("unidade", unidade);
            model.addAttribute("profissionais", unidade.profissionais());

            return "unidade-detalhes";

        } catch (IllegalArgumentException e) {
            return "redirect:/unidades";
        }
    }
}