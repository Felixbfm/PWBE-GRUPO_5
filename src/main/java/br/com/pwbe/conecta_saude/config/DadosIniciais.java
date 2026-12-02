package br.com.pwbe.conecta_saude.config;

import br.com.pwbe.conecta_saude.model.*;
import br.com.pwbe.conecta_saude.enums.*;
import br.com.pwbe.conecta_saude.repository.*;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.*;
import java.time.temporal.TemporalAdjusters;

@Component
public class DadosIniciais implements CommandLineRunner {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private UnidadeSaudeRepository unidadeRepository;

    @Autowired
    private HorarioAtendimentoRepository horarioRepository;

    @Autowired
    private AgendamentoRepository agendamentoRepository;

    @Override
    public void run(String... args) {

        if (unidadeRepository.count() > 0) {
            return;
        }

        //unidades
        UnidadeSaude centro = criarUnidade(
                "UBS Centro", "Rua Exemplo, 100", 40, 10);

        UnidadeSaude felix = criarUnidade(
                "UBS Felix", "Rua Exemplo, 200", 30, 20);

        UnidadeSaude maia = criarUnidade(
                "UBS Maia", "Rua Exemplo, 300", 25, 35);

        //pacientes
        Usuario paciente1 = criarUsuario(
                "João Paciente", "paciente1@teste.com",
                TipoUsuario.PACIENTE, null, null);

        Usuario paciente2 = criarUsuario(
                "Maria Paciente", "paciente2@teste.com",
                TipoUsuario.PACIENTE, null, null);

        //médicos
        Usuario medico1 = criarUsuario(
                "Dr. Carlos", "medico1@teste.com",
                TipoUsuario.PROFISSIONAL,
                Especialidade.CLINICA_GERAL, null);

        Usuario medico2 = criarUsuario(
                "Dra. Ana", "medico2@teste.com",
                TipoUsuario.PROFISSIONAL,
                Especialidade.CARDIOLOGIA, null);

        Usuario medico3 = criarUsuario(
                "Dr. Paulo", "medico3@teste.com",
                TipoUsuario.PROFISSIONAL,
                Especialidade.PEDIATRIA, null);

        //recepcionistas
        criarUsuario(
                "Julia Recepcionista", "recepcao1@teste.com",
                TipoUsuario.RECEPCIONISTA, null, centro);

        criarUsuario(
                "Marcos Recepcionista", "recepcao2@teste.com",
                TipoUsuario.RECEPCIONISTA, null, felix);

        //expedientes
        for (DayOfWeek dia : DayOfWeek.values()) {

            if (dia == DayOfWeek.SATURDAY ||
                    dia == DayOfWeek.SUNDAY) {
                continue;
            }

            criarHorario(medico1, centro, dia, 8, 12);
            criarHorario(medico1, felix, dia, 14, 18);

            criarHorario(medico2, felix, dia, 8, 12);
            criarHorario(medico3, maia, dia, 8, 12);
        }

        //consultas
        LocalDate proximaSegunda = LocalDate.now()
                .with(TemporalAdjusters.next(DayOfWeek.MONDAY));

        LocalDate segundaAnterior = LocalDate.now()
                .with(TemporalAdjusters.previous(DayOfWeek.MONDAY));

        criarAgendamento(
                paciente1, medico1, centro,
                proximaSegunda, LocalTime.of(9, 0));

        criarAgendamento(
                paciente2, medico2, felix,
                proximaSegunda, LocalTime.of(10, 0));

        criarAgendamento(
                paciente2, medico1, centro,
                segundaAnterior, LocalTime.of(8, 0));

        System.out.println("Dados iniciais cadastrados!");
    }

    private UnidadeSaude criarUnidade(
            String nome, String endereco,
            int capacidade, int quantidade) {

        UnidadeSaude unidade = new UnidadeSaude();

        unidade.setNome(nome);
        unidade.setEndereco(endereco);
        unidade.setTelefone("(00) 0000-0000");
        unidade.setCapacidadeEspera(capacidade);
        unidade.setQuantidadePessoasEsperando(quantidade);
        unidade.setUltimaAtualizacao(LocalDateTime.now());

        return unidadeRepository.save(unidade);
    }

    private Usuario criarUsuario(
            String nome, String email,
            TipoUsuario tipo, Especialidade especialidade,
            UnidadeSaude unidade) {

        Usuario usuario = new Usuario();

        usuario.setNome(nome);
        usuario.setEmail(email);
        usuario.setSenha("teste123");
        usuario.setTipo(tipo);
        usuario.setEspecialidade(especialidade);
        usuario.setUnidadeSaude(unidade);

        return usuarioRepository.save(usuario);
    }

    private void criarHorario(
            Usuario profissional, UnidadeSaude unidade,
            DayOfWeek dia, int inicio, int fim) {

        HorarioAtendimento horario = new HorarioAtendimento();

        horario.setProfissional(profissional);
        horario.setUnidadeSaude(unidade);
        horario.setDiaSemana(dia);
        horario.setHoraInicio(LocalTime.of(inicio, 0));
        horario.setHoraFim(LocalTime.of(fim, 0));

        horarioRepository.save(horario);
    }

    private void criarAgendamento(
            Usuario paciente, Usuario profissional,
            UnidadeSaude unidade, LocalDate data,
            LocalTime hora) {

        Agendamento agendamento = new Agendamento();

        agendamento.setPaciente(paciente);
        agendamento.setProfissional(profissional);
        agendamento.setUnidadeSaude(unidade);
        agendamento.setDataConsulta(data);
        agendamento.setDataCriacao(LocalDate.now());
        agendamento.setHoraInicio(hora);
        agendamento.setHoraFim(hora.plusMinutes(30));
        agendamento.setStatus(StatusAgendamento.AGENDADO);
        agendamento.setObservacao("Consulta de demonstracao");

        agendamentoRepository.save(agendamento);
    }
}