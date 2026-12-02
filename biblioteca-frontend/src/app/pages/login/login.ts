import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { ToastService } from '../../services/toast.service';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './login.html',
  styleUrls: ['./login.css']
})
export class Login {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);
  private readonly toast = inject(ToastService);

  protected readonly enviando = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly mostrarPassword = signal(false);

  protected readonly form = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', Validators.required]
  });

  protected togglePassword(): void {
    this.mostrarPassword.update((v) => !v);
  }

  protected entrar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.enviando.set(true);
    this.error.set(null);
    this.auth.login(this.form.getRawValue()).subscribe({
      next: (sesion) => {
        this.toast.exito(
          `Bienvenido, ${sesion.nombre}`,
          sesion.rol === 'ADMIN' ? 'Sesión de administración activa.' : 'Explora el catálogo y tus préstamos.'
        );
        this.router.navigate([sesion.rol === 'ADMIN' ? '/panel' : '/libros']);
      },
      error: (err) => {
        this.enviando.set(false);
        this.error.set(
          err.status === 401 ? 'Correo o contraseña incorrectos.' : 'No se pudo conectar con el servidor.'
        );
      }
    });
  }

  // Inicia sesión únicamente con la cuenta de demostración de lector
  protected entrarComoLectorDemo(): void {
    this.form.setValue({
      email: 'usuario@biblioteca.com',
      password: 'usuario1234'
    });
    this.entrar();
  }

  protected invalido(campo: 'email' | 'password'): boolean {
    const control = this.form.controls[campo];
    return control.invalid && control.touched;
  }
}
