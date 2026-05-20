import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { finalize, switchMap } from 'rxjs';

import { AutenticacionService, TipoMascota } from '../../core/auth/autenticacion.service';

interface MascotaRegistro {
  species: TipoMascota;
  label: string;
  image: string;
}

@Component({
  selector: 'app-registro',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './registro.html',
  styleUrl: './registro.scss',
})
export class RegistroPage {
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly router = inject(Router);
  private readonly autenticacionService = inject(AutenticacionService);

  protected readonly mascotasDisponibles: MascotaRegistro[] = [
    { species: 'DOG', label: 'Perro', image: '/assets/images/pets/thumbs/perroBebe.png' },
    { species: 'CAT', label: 'Gato', image: '/assets/images/pets/thumbs/gatoBebe.png' },
    { species: 'MONKEY', label: 'Mono', image: '/assets/images/pets/thumbs/monoBebe.png' },
    { species: 'FERRET', label: 'Hurón', image: '/assets/images/pets/thumbs/huronBebe.png' },
    { species: 'DUCK', label: 'Pato', image: '/assets/images/pets/thumbs/patoBebe.png' },
  ];

  protected readonly enviando = signal(false);
  protected readonly error = signal('');
  protected readonly indiceMascota = signal(0);

  protected readonly form = this.fb.group({
    email: ['', [Validators.required, Validators.email]],
    username: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(80)]],
    password: [
      '',
      [
        Validators.required,
        Validators.minLength(8),
        Validators.maxLength(72),
        Validators.pattern(/^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[^A-Za-z0-9]).+$/),
      ],
    ],
    preferredPetSpecies: ['DOG' as TipoMascota, [Validators.required]],
  });

  protected enviar(): void {
    this.error.set('');

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.enviando.set(true);
    const solicitud = this.form.getRawValue();
    this.autenticacionService
      .registrar(solicitud)
      .pipe(switchMap(() => this.autenticacionService.login({
        email: solicitud.email,
        password: solicitud.password,
      })))
      .pipe(finalize(() => this.enviando.set(false)))
      .subscribe({
        next: () => void this.router.navigateByUrl('/inicio'),
        error: (error: unknown) => this.error.set(this.obtenerMensajeError(error)),
      });
  }

  protected elegirMascota(species: TipoMascota): void {
    const indice = this.mascotasDisponibles.findIndex((mascota) => mascota.species === species);
    this.form.controls.preferredPetSpecies.setValue(species);
    this.indiceMascota.set(Math.max(0, indice));
  }

  protected mascotaElegida(species: TipoMascota): boolean {
    return this.form.controls.preferredPetSpecies.value === species;
  }

  protected mascotaActual(): MascotaRegistro {
    return this.mascotasDisponibles[this.indiceMascota()] ?? this.mascotasDisponibles[0]!;
  }

  protected cambiarMascota(direccion: -1 | 1): void {
    const total = this.mascotasDisponibles.length;
    const siguienteIndice = (this.indiceMascota() + direccion + total) % total;
    const siguienteMascota = this.mascotasDisponibles[siguienteIndice] ?? this.mascotasDisponibles[0]!;

    this.indiceMascota.set(siguienteIndice);
    this.form.controls.preferredPetSpecies.setValue(siguienteMascota.species);
  }

  protected campoInvalido(nombre: 'email' | 'username' | 'password' | 'preferredPetSpecies'): boolean {
    const control = this.form.controls[nombre];
    return control.invalid && (control.dirty || control.touched);
  }

  protected passwordInvalida(): boolean {
    return this.campoInvalido('password');
  }

  private obtenerMensajeError(error: unknown): string {
    if (error instanceof HttpErrorResponse && typeof error.error?.message === 'string') {
      return error.error.message;
    }

    return 'No se pudo crear la cuenta.';
  }
}
