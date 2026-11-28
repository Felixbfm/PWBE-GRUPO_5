// Mostrar e ocultar a senha
document.querySelectorAll('[data-mostrar-senha]').forEach(function (checkbox) {
  checkbox.addEventListener('change', function () {
    const senha = document.getElementById(checkbox.dataset.mostrarSenha);

    senha.type = checkbox.checked ? 'text' : 'password';
  });
});

// Bloquear temporariamente os formulários
// que ainda não estão integrados ao back-end
document.querySelectorAll('form[data-pendente]').forEach(function (form) {
  form.addEventListener('submit', function (event) {
    event.preventDefault();
  });
});