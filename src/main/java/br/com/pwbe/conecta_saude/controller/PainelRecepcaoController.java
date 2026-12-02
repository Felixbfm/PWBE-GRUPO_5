package br.com.pwbe.conecta_saude.controller;

import br.com.pwbe.conecta_saude.dto.AtualizarLotacaoDTO;
import br.com.pwbe.conecta_saude.dto.UsuarioResponseDTO;
import br.com.pwbe.conecta_saude.enums.TipoUsuario;
import br.com.pwbe.conecta_saude.service.UnidadeSaudeService;

import jakarta.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/recepcao")
public class PainelRecepcaoController {

    @Autowired
    private UnidadeSaudeService unidadeService;

    @GetMapping
    public String painel(HttpSession session, Model model) {

        UsuarioResponseDTO usuario = (UsuarioResponseDTO)
                session.getAttribute("usuarioLogado");

        if (usuario == null) {
            return "redirect:/usuarios/login";
        }

        if (usuario.tipo() != TipoUsuario.RECEPCIONISTA) {
            return "redirect:/";
        }

        if (usuario.unidadeSaudeId() != null) {
            model.addAttribute("unidade",
                    unidadeService.buscarDetalhes(
                            usuario.unidadeSaudeId()));
        }

        return "painel-recepcao";
    }

    @PostMapping("/unidades/{id}/lotacao")
    public String atualizarLotacao(
            @PathVariable Long id,
            @ModelAttribute AtualizarLotacaoDTO dto,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        UsuarioResponseDTO usuario = (UsuarioResponseDTO)
                session.getAttribute("usuarioLogado");

        if (usuario == null) {
            return "redirect:/usuarios/login";
        }

        if (usuario.tipo() != TipoUsuario.RECEPCIONISTA) {
            return "redirect:/";
        }

        if (!id.equals(usuario.unidadeSaudeId())) {
            return "redirect:/recepcao";
        }

        try {
            unidadeService.atualizarLotacao(id, dto);

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(
                    "erro", e.getMessage());
        }

        return "redirect:/recepcao";
    }
}