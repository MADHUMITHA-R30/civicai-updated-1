import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './register.component.html',
  styleUrls: ['./register.component.css']
})
export class RegisterComponent {
  authService = inject(AuthService);
  router = inject(Router);

  name = '';
  mobile = '';
  residentialAddress = '';
  errorMessage = '';
  isLoading = false;

  register() {
    this.errorMessage = '';
    this.isLoading = true;

    if (!/^[6-9][0-9]{9}$/.test(this.mobile.replace(/\D/g, ''))) {
      this.errorMessage = 'Enter a valid 10-digit Indian mobile number.';
      this.isLoading = false;
      return;
    }
    this.authService.register({
      name: this.name,
      mobile: this.mobile,
      residentialAddress: this.residentialAddress
    }).subscribe({
      next: () => {
        this.isLoading = false;
        this.router.navigate(['/citizen-home']);
      },
      error: (err) => {
        this.isLoading = false;
        this.errorMessage = err.error?.message || 'Registration failed.';
      }
    });
  }
}
