// Mostrar e ocultar a senha
document.querySelectorAll('[data-mostrar-senha]').forEach(function (checkbox) {
  checkbox.addEventListener('change', function () {
    const senha = document.getElementById(checkbox.dataset.mostrarSenha);

    senha.type = checkbox.checked ? 'text' : 'password';
  });
});
