const clave = document.getElementById('password');
document.getElementById('btnVerClave').addEventListener('click', () => {
    const visible = clave.type === 'password';
    clave.type = visible ? 'text' : 'password';
    document.getElementById('iconoOjo').className = visible ? 'bi bi-eye-slash' : 'bi bi-eye';
});

const ayuda = document.getElementById('ayuda');
document.querySelectorAll('[data-ayuda]').forEach(boton =>
    boton.addEventListener('click', () => ayuda.showModal())
);

const usuario = document.getElementById('username');
const recordar = document.getElementById('recordarUsuario');
const llave = 'intervega.usuario';
try {
    const guardado = localStorage.getItem(llave);
    if (guardado) {
        usuario.value = guardado;
        recordar.checked = true;
    }
    recordar.addEventListener('change', () => {
        if (!recordar.checked) localStorage.removeItem(llave);
    });
    usuario.form.addEventListener('submit', () => {
        if (recordar.checked) localStorage.setItem(llave, usuario.value);
    });
} catch {
    // El acceso también funciona si el navegador desactiva el almacenamiento local.
}
