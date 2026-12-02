package br.com.pwbe.conecta_saude.service;

import br.com.pwbe.conecta_saude.dto.AgendamentoRequestDTO;
import br.com.pwbe.conecta_saude.dto.AgendamentoResponseDTO;
import br.com.pwbe.conecta_saude.dto.RemarcarAgendamentoDTO;
import br.com.pwbe.conecta_saude.enums.StatusAgendamento;
import br.com.pwbe.conecta_saude.model.Agendamento;
import br.com.pwbe.conecta_saude.model.HorarioAtendimento;
import br.com.pwbe.conecta_saude.model.UnidadeSaude;
import br.com.pwbe.conecta_saude.model.Usuario;
import br.com.pwbe.conecta_saude.repository.AgendamentoRepository;
import br.com.pwbe.conecta_saude.repository.HorarioAtendimentoRepository;
import br.com.pwbe.conecta_saude.repository.UnidadeSaudeRepository;
import br.com.pwbe.conecta_saude.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import br.com.pwbe.conecta_saude.enums.TipoUsuario;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AgendamentoService {

    private final AgendamentoRepository agendamentoRepository;
    private final HorarioAtendimentoRepository horarioRepository;
    private final UsuarioRepository usuarioRepository;
    private final UnidadeSaudeRepository unidadeRepository;

    public AgendamentoService(AgendamentoRepository agendamentoRepository,
                              HorarioAtendimentoRepository horarioRepository,
                              UsuarioRepository usuarioRepository,
                              UnidadeSaudeRepository unidadeRepository) {
        this.agendamentoRepository = agendamentoRepository;
        this.horarioRepository = horarioRepository;
        this.usuarioRepository = usuarioRepository;
        this.unidadeRepository = unidadeRepository;
    }

    public List<LocalTime> listarHorariosDisponiveis(
            Long unidadeId, Long profissionalId, LocalDate data) {

        return listarHorariosDisponiveis(
                unidadeId, profissionalId, data, null);
    }

    private List<LocalTime> listarHorariosDisponiveis(
            Long unidadeId, Long profissionalId,
            LocalDate data, Long idIgnorado) {

        List<LocalTime> disponiveis = new ArrayList<>();

        if (data.isBefore(LocalDate.now())) {
            return disponiveis;
        }

        List<HorarioAtendimento> expedientes =
                horarioRepository.findByProfissionalIdAndDiaSemana(
                        profissionalId, data.getDayOfWeek());

        List<Agendamento> consultas =
                agendamentoRepository
                        .findByProfissionalIdAndDataConsultaAndStatusNot(
                                profissionalId, data,
                                StatusAgendamento.CANCELADO);

        for (HorarioAtendimento expediente : expedientes) {

            if (!expediente.getUnidadeSaude().getId().equals(unidadeId)) {
                continue;
            }

            LocalTime atual = expediente.getHoraInicio();

            while (atual.isBefore(expediente.getHoraFim())) {

                LocalTime fim = atual.plusMinutes(30);

                if (!fim.isAfter(atual) ||
                        fim.isAfter(expediente.getHoraFim())) {
                    break;
                }

                if (LocalDateTime.of(data, atual)
                        .isAfter(LocalDateTime.now()) &&
                        !possuiConflito(consultas, atual, fim, idIgnorado)) {

                    disponiveis.add(atual);
                }

                atual = fim;
            }
        }

        return disponiveis;
    }

    private boolean possuiConflito(
            List<Agendamento> consultas,
            LocalTime inicio, LocalTime fim,
            Long idIgnorado) {

        for (Agendamento consulta : consultas) {

            if (consulta.getId().equals(idIgnorado)) {
                continue;
            }

            if (inicio.isBefore(consulta.getHoraFim()) &&
                    fim.isAfter(consulta.getHoraInicio())) {

                return true;
            }
        }

        return false;
    }

    private void validarAgendamento(
            Long pacienteId, Long profissionalId,
            Long unidadeId, LocalDate data,
            LocalTime hora, Long idIgnorado) {

        if (data == null || hora == null) {
            throw new IllegalArgumentException(
                    "Informe a data e o horario.");
        }

        if (!listarHorariosDisponiveis(
                unidadeId, profissionalId, data, idIgnorado)
                .contains(hora)) {

            throw new IllegalArgumentException(
                    "Horario indisponivel para este profissional.");
        }

        List<Agendamento> consultasPaciente =
                agendamentoRepository
                        .findByPacienteIdAndDataConsultaAndStatusNot(
                                pacienteId, data,
                                StatusAgendamento.CANCELADO);

        if (possuiConflito(
                consultasPaciente, hora,
                hora.plusMinutes(30), idIgnorado)) {

            throw new IllegalArgumentException(
                    "O paciente ja possui uma consulta nesse horario.");
        }
    }

    public AgendamentoResponseDTO agendar(AgendamentoRequestDTO dto) {

        if (dto.getPacienteId() == null ||
                dto.getProfissionalId() == null ||
                dto.getUnidadeSaudeId() == null) {

            throw new IllegalArgumentException(
                    "Preencha os campos obrigatorios.");
        }

        Usuario paciente = usuarioRepository
                .findById(dto.getPacienteId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Paciente nao encontrado."));

        Usuario profissional = usuarioRepository
                .findById(dto.getProfissionalId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Profissional nao encontrado."));

        UnidadeSaude unidade = unidadeRepository
                .findById(dto.getUnidadeSaudeId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unidade nao encontrada."));

        if (paciente.getTipo() != TipoUsuario.PACIENTE ||
                profissional.getTipo() != TipoUsuario.PROFISSIONAL) {

            throw new IllegalArgumentException(
                    "Tipos de usuarios invalidos.");
        }

        validarAgendamento(
                paciente.getId(),
                profissional.getId(),
                unidade.getId(),
                dto.getDataConsulta(),
                dto.getHoraInicio(),
                null);

        Agendamento agendamento = new Agendamento();

        agendamento.setPaciente(paciente);
        agendamento.setProfissional(profissional);
        agendamento.setUnidadeSaude(unidade);
        agendamento.setDataConsulta(dto.getDataConsulta());
        agendamento.setHoraInicio(dto.getHoraInicio());
        agendamento.setHoraFim(dto.getHoraInicio().plusMinutes(30));
        agendamento.setDataCriacao(LocalDate.now());
        agendamento.setObservacao(dto.getObservacao());
        agendamento.setStatus(StatusAgendamento.AGENDADO);

        return toResponseDTO(
                agendamentoRepository.save(agendamento));
    }

    public AgendamentoResponseDTO remarcar(
            Long agendamentoId, RemarcarAgendamentoDTO dto) {

        Agendamento agendamento = buscarEntidade(agendamentoId);

        if (agendamento.getStatus() != StatusAgendamento.AGENDADO) {
            throw new IllegalArgumentException(
                    "Esta consulta nao pode ser remarcada.");
        }

        validarAgendamento(
                agendamento.getPaciente().getId(),
                agendamento.getProfissional().getId(),
                agendamento.getUnidadeSaude().getId(),
                dto.getNovaDataConsulta(),
                dto.getNovaHoraInicio(),
                agendamentoId);

        agendamento.setDataConsulta(dto.getNovaDataConsulta());
        agendamento.setHoraInicio(dto.getNovaHoraInicio());
        agendamento.setHoraFim(
                dto.getNovaHoraInicio().plusMinutes(30));

        return toResponseDTO(
                agendamentoRepository.save(agendamento));
    }

    public AgendamentoResponseDTO cancelar(Long agendamentoId) {

        Agendamento agendamento = buscarEntidade(agendamentoId);

        if (agendamento.getStatus() != StatusAgendamento.AGENDADO) {
            throw new IllegalArgumentException(
                    "Esta consulta nao pode ser cancelada.");
        }

        agendamento.setStatus(StatusAgendamento.CANCELADO);

        return toResponseDTO(
                agendamentoRepository.save(agendamento));
    }

    public AgendamentoResponseDTO concluir(Long agendamentoId) {

        Agendamento agendamento = buscarEntidade(agendamentoId);

        if (agendamento.getStatus() != StatusAgendamento.AGENDADO) {
            throw new IllegalArgumentException(
                    "Esta consulta nao pode ser concluida.");
        }

        if (LocalDateTime.of(
                        agendamento.getDataConsulta(),
                        agendamento.getHoraFim())
                .isAfter(LocalDateTime.now())) {

            throw new IllegalArgumentException(
                    "A consulta ainda nao terminou.");
        }

        agendamento.setStatus(StatusAgendamento.CONCLUIDO);

        return toResponseDTO(
                agendamentoRepository.save(agendamento));
    }

    public List<AgendamentoResponseDTO> listarPorPaciente(Long pacienteId) {
        return agendamentoRepository.findByPacienteIdOrderByDataConsultaDescHoraInicioDesc(pacienteId)
                .stream()
                .map(this::toResponseDTO)
                .toList();
    }

    public List<AgendamentoResponseDTO> listarPorProfissionalEDia(Long profissionalId, LocalDate data) {
        return agendamentoRepository
                .findByProfissionalIdAndDataConsultaOrderByHoraInicioAsc(profissionalId, data)
                .stream()
                .map(this::toResponseDTO)
                .toList();
    }

    public List<AgendamentoResponseDTO> listarProximosDoProfissional(Long profissionalId) {
        return agendamentoRepository
                .findByProfissionalIdAndDataConsultaGreaterThanEqualOrderByDataConsultaAscHoraInicioAsc(
                        profissionalId, LocalDate.now())
                .stream()
                .map(this::toResponseDTO)
                .toList();
    }

    public List<AgendamentoResponseDTO> listarPorUnidade(Long unidadeId) {
        return agendamentoRepository.findByUnidadeSaudeIdOrderByDataConsultaAscHoraInicioAsc(unidadeId)
                .stream()
                .map(this::toResponseDTO)
                .toList();
    }

    private Agendamento buscarEntidade(Long id) {
        return agendamentoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Agendamento não encontrado."));
    }

    private AgendamentoResponseDTO toResponseDTO(Agendamento a) {
        return new AgendamentoResponseDTO(
                a.getId(),
                a.getPaciente().getNome(),
                a.getProfissional().getNome(),
                a.getUnidadeSaude().getNome(),
                a.getProfissional().getEspecialidade(),
                a.getDataConsulta(),
                a.getHoraInicio(),
                a.getHoraFim(),
                a.getStatus(),
                a.getObservacao()
        );
    }
}