package br.com.pwbe.conecta_saude.controller;

import br.com.pwbe.conecta_saude.dto.*;
import br.com.pwbe.conecta_saude.enums.TipoUsuario;
import br.com.pwbe.conecta_saude.enums.StatusAgendamento;
import br.com.pwbe.conecta_saude.service.AgendamentoService;
import br.com.pwbe.conecta_saude.service.HorarioAtendimentoService;
import br.com.pwbe.conecta_saude.service.UnidadeSaudeService;

import jakarta.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.time.Duration;
import java.util.List;
import java.util.ArrayList;

@Controller
@RequestMapping("/agendamentos")
public class AgendamentoController {

    @Autowired
    private AgendamentoService agendamentoService;

    @Autowired
    private UnidadeSaudeService unidadeService;

    @Autowired
    private HorarioAtendimentoService horarioService;

    @GetMapping("/novo")
    public String novo(
            @RequestParam(required = false) Long unidadeSaudeId,
            @RequestParam(required = false) Long profissionalId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate dataConsulta,
            HttpSession session,
            Model model) {

        UsuarioResponseDTO usuario = usuarioLogado(session);

        if (usuario == null) {
            return "redirect:/usuarios/login";
        }

        if (usuario.tipo() != TipoUsuario.PACIENTE) {
            return "redirect:/";
        }

        AgendamentoRequestDTO dto = new AgendamentoRequestDTO();

        dto.setPacienteId(usuario.id());
        dto.setUnidadeSaudeId(unidadeSaudeId);
        dto.setProfissionalId(profissionalId);
        dto.setDataConsulta(dataConsulta);

        model.addAttribute("agendamento", dto);
        model.addAttribute("unidades", unidadeService.listar(null));
        model.addAttribute("profissionais", List.of());
        model.addAttribute("horariosDisponiveis", List.of());

        try {

            if (unidadeSaudeId != null) {

                model.addAttribute("profissionais",
                        unidadeService.buscarDetalhes(unidadeSaudeId)
                                .profissionais());
            }

            if (unidadeSaudeId != null &&
                    profissionalId != null &&
                    dataConsulta != null) {

                model.addAttribute("horariosDisponiveis",
                        consultarDisponibilidade(
                                unidadeSaudeId,
                                profissionalId,
                                dataConsulta));
            }

        } catch (IllegalArgumentException e) {
            model.addAttribute("erro", e.getMessage());
        }

        return "agendamento";
    }

    @PostMapping("/novo")
    public String agendar(
            @ModelAttribute("agendamento") AgendamentoRequestDTO dto,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        UsuarioResponseDTO usuario = usuarioLogado(session);

        if (usuario == null) {
            return "redirect:/usuarios/login";
        }

        if (usuario.tipo() != TipoUsuario.PACIENTE) {
            return "redirect:/";
        }

        try {

            dto.setPacienteId(usuario.id());

            if (dto.getUnidadeSaudeId() == null ||
                    dto.getProfissionalId() == null ||
                    dto.getDataConsulta() == null ||
                    dto.getHoraInicio() == null) {

                throw new IllegalArgumentException(
                        "Preencha todos os campos obrigatórios.");
            }

            if (!consultarDisponibilidade(
                    dto.getUnidadeSaudeId(),
                    dto.getProfissionalId(),
                    dto.getDataConsulta())
                    .contains(dto.getHoraInicio())) {

                throw new IllegalArgumentException(
                        "O horário selecionado não está disponível.");
            }

            agendamentoService.agendar(dto);

            redirectAttributes.addFlashAttribute(
                    "sucesso", "Consulta agendada com sucesso.");

            return "redirect:/agendamentos/minhas-consultas";

        } catch (IllegalArgumentException | IllegalStateException e) {

            redirectAttributes.addFlashAttribute(
                    "erro", e.getMessage());

            return "redirect:/agendamentos/novo";
        }
    }

    @GetMapping("/minhas-consultas")
    public String minhasConsultas(
            HttpSession session,
            Model model) {

        UsuarioResponseDTO usuario = usuarioLogado(session);

        if (usuario == null) {
            return "redirect:/usuarios/login";
        }

        if (usuario.tipo() != TipoUsuario.PACIENTE) {
            return "redirect:/";
        }

        model.addAttribute("agendamentos",
                agendamentoService.listarPorPaciente(usuario.id()));

        model.addAttribute("remarcacao",
                new RemarcarAgendamentoDTO());

        return "minhas-consultas";
    }

    private UsuarioResponseDTO usuarioLogado(HttpSession session) {

        return (UsuarioResponseDTO)
                session.getAttribute("usuarioLogado");
    }

    private List<LocalTime> consultarDisponibilidade(
            Long unidadeId, Long profissionalId, LocalDate data) {

        if (data.isBefore(LocalDate.now())) {
            return List.of();
        }

        List<LocalTime> disponiveis =
                agendamentoService.listarHorariosDisponiveis(
                        profissionalId, data);

        List<LocalTime> resultado = new ArrayList<>();

        List<HorarioAtendimentoDTO> expedientes =
                horarioService.listarPorProfissional(profissionalId);

        for (HorarioAtendimentoDTO expediente : expedientes) {

            if (!unidadeId.equals(expediente.getUnidadeSaudeId()) ||
                    expediente.getDiaSemana() != data.getDayOfWeek()) {
                continue;
            }

            for (LocalTime hora : disponiveis) {

                long minutos = Duration.between(
                        expediente.getHoraInicio(), hora).toMinutes();

                long restantes = Duration.between(
                        hora, expediente.getHoraFim()).toMinutes();

                if (minutos >= 0 &&
                        minutos % 30 == 0 &&
                        restantes >= 30 &&
                        LocalDateTime.of(data, hora)
                                .isAfter(LocalDateTime.now()) &&
                        !resultado.contains(hora)) {

                    resultado.add(hora);
                }
            }
        }

        return resultado;
    }
    @PostMapping("/cancelar/{id}")
    public String cancelar(
            @PathVariable Long id,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        UsuarioResponseDTO usuario = usuarioLogado(session);

        if (usuario == null) {
            return "redirect:/usuarios/login";
        }

        if (usuario.tipo() != TipoUsuario.PACIENTE) {
            return "redirect:/";
        }

        if (!consultaAtivaDoPaciente(id, usuario.id())) {

            redirectAttributes.addFlashAttribute(
                    "erro", "Não é possível cancelar esta consulta.");

            return "redirect:/agendamentos/minhas-consultas";
        }

        try {

            agendamentoService.cancelar(id);

            redirectAttributes.addFlashAttribute(
                    "sucesso", "Consulta cancelada com sucesso.");

        } catch (IllegalArgumentException | IllegalStateException e) {

            redirectAttributes.addFlashAttribute(
                    "erro", e.getMessage());
        }

        return "redirect:/agendamentos/minhas-consultas";
    }

    @PostMapping("/remarcar/{id}")
    public String remarcar(
            @PathVariable Long id,
            @ModelAttribute("remarcacao") RemarcarAgendamentoDTO dto,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        UsuarioResponseDTO usuario = usuarioLogado(session);

        if (usuario == null) {
            return "redirect:/usuarios/login";
        }

        if (usuario.tipo() != TipoUsuario.PACIENTE) {
            return "redirect:/";
        }

        if (!consultaAtivaDoPaciente(id, usuario.id())) {

            redirectAttributes.addFlashAttribute(
                    "erro", "Não é possível remarcar esta consulta.");

            return "redirect:/agendamentos/minhas-consultas";
        }

        try {

            agendamentoService.remarcar(id, dto);

            redirectAttributes.addFlashAttribute(
                    "sucesso", "Consulta remarcada com sucesso.");

        } catch (IllegalArgumentException | IllegalStateException e) {

            redirectAttributes.addFlashAttribute(
                    "erro", e.getMessage());
        }

        return "redirect:/agendamentos/minhas-consultas";
    }

    private boolean consultaAtivaDoPaciente(
            Long id, Long pacienteId) {

        for (AgendamentoResponseDTO consulta :
                agendamentoService.listarPorPaciente(pacienteId)) {

            if (consulta.id().equals(id) &&
                    consulta.status() == StatusAgendamento.AGENDADO) {

                return true;
            }
        }

        return false;
    }
    @GetMapping("/agenda")
    public String agenda(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate data,
            HttpSession session,
            Model model) {

        UsuarioResponseDTO usuario = usuarioLogado(session);

        if (usuario == null) {
            return "redirect:/usuarios/login";
        }

        if (usuario.tipo() != TipoUsuario.PROFISSIONAL) {
            return "redirect:/";
        }

        if (data == null) {
            data = LocalDate.now();
        }

        model.addAttribute("data", data);

        model.addAttribute("consultas",
                agendamentoService.listarPorProfissionalEDia(
                        usuario.id(), data));

        model.addAttribute("totalConsultasHoje",
                agendamentoService.listarPorProfissionalEDia(
                        usuario.id(), LocalDate.now()).size());

        model.addAttribute("totalProximasConsultas",
                agendamentoService.listarProximosDoProfissional(
                        usuario.id()).size());

        return "painel-profissional";
    }

    @PostMapping("/concluir/{id}")
    public String concluir(
            @PathVariable Long id,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate data,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        UsuarioResponseDTO usuario = usuarioLogado(session);

        if (usuario == null) {
            return "redirect:/usuarios/login";
        }

        if (usuario.tipo() != TipoUsuario.PROFISSIONAL) {
            return "redirect:/";
        }

        for (AgendamentoResponseDTO consulta :
                agendamentoService.listarPorProfissionalEDia(
                        usuario.id(), data)) {

            if (consulta.id().equals(id) &&
                    consulta.status() == StatusAgendamento.AGENDADO &&
                    !LocalDateTime.of(consulta.dataConsulta(),
                                    consulta.horaFim())
                            .isAfter(LocalDateTime.now())) {

                agendamentoService.concluir(id);

                redirectAttributes.addFlashAttribute(
                        "sucesso", "Consulta concluída.");

                redirectAttributes.addAttribute("data", data);

                return "redirect:/agendamentos/agenda";
            }
        }

        redirectAttributes.addFlashAttribute(
                "erro", "Não é possível concluir esta consulta.");

        redirectAttributes.addAttribute("data", data);

        return "redirect:/agendamentos/agenda";
    }
}