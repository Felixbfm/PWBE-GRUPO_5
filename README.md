# ConectaSaúde

Projeto acadêmico desenvolvido pelo Grupo 5 na disciplina de Programação Web Back-End (PWBE), do curso Técnico em Informática do IFMT – Campus Cuiabá Cel. Octayde Jorge da Silva.

## Sobre o projeto

O ConectaSaúde é um sistema web que facilita a consulta de informações sobre unidades de saúde, a organização de horários de atendimento e o agendamento de consultas. O objetivo é permitir que pacientes consultem a situação da espera nas unidades e encontrem horários disponíveis para atendimento.

## Funcionalidades

### Paciente

- Cadastro, login e logout.
- Pesquisa de unidades de saúde e consulta de informações sobre lotação.
- Visualização de profissionais e especialidades de cada unidade.
- Consulta de horários disponíveis por unidade, profissional e data.
- Agendamento, visualização, cancelamento e remarcação de consultas.

### Profissional

- Visualização da agenda de consultas.
- Cadastro, edição e exclusão de horários de atendimento.
- Possibilidade de atender em diferentes unidades de saúde.

### Recepcionista

- Acesso ao painel da unidade de saúde à qual está vinculado.
- Atualização da quantidade de pessoas aguardando atendimento.

## Tecnologias utilizadas

- Java 21
- Spring Boot 4.1.2
- Spring MVC
- Spring Data JPA e Hibernate
- Thymeleaf
- Banco de dados H2
- Maven
- HTML, CSS e JavaScript
- Git e GitHub

## Organização do projeto

```text
src/main/
├── java/br/com/pwbe/conecta_saude/
│   ├── config/       # Inicialização dos dados de demonstração
│   ├── controller/   # Recebimento das requisições e navegação
│   ├── dto/          # Transferência de dados entre as camadas
│   ├── enums/        # Tipos de usuário, especialidades e status
│   ├── model/        # Entidades do banco de dados
│   ├── repository/   # Acesso ao banco de dados
│   └── service/      # Regras de negócio
└── resources/
    ├── static/      # CSS e JavaScript
    ├── templates/   # Páginas HTML com Thymeleaf
    └── application.properties
```

As requisições são recebidas pelos Controllers, que utilizam as Services para executar as regras de negócio. As Services acessam o banco de dados por meio dos Repositories. Os DTOs auxiliam na transferência de dados, e o Thymeleaf renderiza as páginas HTML no servidor.

## Regras de negócio

- Cada consulta possui duração de 30 minutos.
- Os horários disponíveis dependem do expediente do profissional na unidade selecionada.
- O sistema valida conflitos de horários de atendimento e de consultas.
- Não é permitido agendar consultas em horários passados.
- O cadastro público cria apenas contas de pacientes.
- O acesso às funcionalidades é controlado pelo tipo de usuário e pela sessão.
- A situação da lotação é calculada a partir da capacidade de espera e da quantidade de pessoas aguardando.

## Como executar

### Pré-requisitos

- JDK 21
- Conexão com a internet para baixar as dependências na primeira execução, caso ainda não estejam disponíveis localmente.

Clone o repositório:

```bash
git clone https://github.com/Felixbfm/PWBE-GRUPO_5.git
cd PWBE-GRUPO_5
```

No Windows (PowerShell):

```powershell
.\mvnw.cmd spring-boot:run
```

No Linux ou macOS:

```bash
./mvnw spring-boot:run
```

Também é possível importar o projeto Maven no IntelliJ IDEA e executar a classe `ConectaSaudeApplication`.

Acesse [http://localhost:8080](http://localhost:8080) no navegador.

## Contas de demonstração

O sistema inicializa o banco com unidades, usuários, horários de atendimento e consultas fictícias para facilitar os testes.

| Tipo de usuário | E-mail | Senha |
| --- | --- | --- |
| Paciente | paciente1@teste.com | teste123 |
| Paciente | paciente2@teste.com | teste123 |
| Profissional | medico1@teste.com | teste123 |
| Profissional | medico2@teste.com | teste123 |
| Profissional | medico3@teste.com | teste123 |
| Recepcionista | recepcao1@teste.com | teste123 |
| Recepcionista | recepcao2@teste.com | teste123 |

## Banco de dados

O projeto utiliza o H2 em memória, sem necessidade de instalar um servidor de banco de dados externo. As alterações realizadas durante a execução não são mantidas após o encerramento da aplicação.

Para acessar o console do H2, abra [http://localhost:8080/h2-console](http://localhost:8080/h2-console) e utilize:

| Campo | Valor |
| --- | --- |
| Driver Class | `org.h2.Driver` |
| JDBC URL | `jdbc:h2:mem:conectasaudebd` |
| User Name | `sa` |
| Password | Deixar em branco |

## Limitações e melhorias futuras

- O cadastro de unidades, profissionais e recepcionistas ainda não possui uma interface administrativa.
- O banco de dados utilizado é temporário.
- A autenticação é simplificada e utiliza senhas fictícias em texto puro. Uma versão destinada ao uso real precisaria de armazenamento seguro de senhas e outras proteções de segurança.
- A proteção contra agendamentos simultâneos concorrentes e alterações de expedientes com consultas futuras precisa ser aprimorada.

## Integrantes

- Pedro Almeida
- Gabriel Félix
- João Felipe
- Marcos

---

Projeto acadêmico para fins educacionais e demonstração local. Não destinado ao uso com dados reais de pacientes.
