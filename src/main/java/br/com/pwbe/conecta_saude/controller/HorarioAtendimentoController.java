package br.com.pwbe.conecta_saude.controller;

import br.com.pwbe.conecta_saude.dto.HorarioAtendimentoDTO;
import br.com.pwbe.conecta_saude.dto.UsuarioResponseDTO;
import br.com.pwbe.conecta_saude.enums.TipoUsuario;
import br.com.pwbe.conecta_saude.service.HorarioAtendimentoService;
import br.com.pwbe.conecta_saude.service.UnidadeSaudeService;

import jakarta.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.DayOfWeek;

@Controller
@RequestMapping("/horarios")
public class HorarioAtendimentoController {

    @Autowired
    private HorarioAtendimentoService horarioService;

    @Autowired
    private UnidadeSaudeService unidadeService;

    @GetMapping
    public String listar(HttpSession session, Model model) {

        UsuarioResponseDTO usuario = usuarioLogado(session);

        if (usuario == null) {
            return "redirect:/usuarios/login";
        }

        if (usuario.tipo() != TipoUsuario.PROFISSIONAL) {
            return "redirect:/";
        }

        carregarPagina(model, usuario, new HorarioAtendimentoDTO());

        return "horarios";
    }

    @PostMapping("/cadastrar")
    public String cadastrar(
            @ModelAttribute("horario") HorarioAtendimentoDTO dto,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        UsuarioResponseDTO usuario = usuarioLogado(session);

        if (usuario == null) {
            return "redirect:/usuarios/login";
        }

        if (usuario.tipo() != TipoUsuario.PROFISSIONAL) {
            return "redirect:/";
        }

        try {

            dto.setProfissionalId(usuario.id());

            horarioService.cadastrar(dto);

            redirectAttributes.addFlashAttribute(
                    "sucesso", "Horário cadastrado com sucesso.");

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "erro", e.getMessage());
        }

        return "redirect:/horarios";
    }

    private UsuarioResponseDTO usuarioLogado(HttpSession session) {

        return (UsuarioResponseDTO)
                session.getAttribute("usuarioLogado");
    }

    private void carregarPagina(
            Model model,
            UsuarioResponseDTO usuario,
            HorarioAtendimentoDTO horario) {

        model.addAttribute("horario", horario);

        model.addAttribute("horarios",
                horarioService.listarPorProfissional(usuario.id()));

        model.addAttribute("unidades",
                unidadeService.listar(null));

        model.addAttribute("diasSemana", DayOfWeek.values());

        model.addAttribute("edicao", horario.getId() != null);
    }
}