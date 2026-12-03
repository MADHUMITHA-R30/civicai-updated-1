import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ComplaintService } from '../../core/services/complaint.service';
import { AdminService } from '../../core/services/admin.service';
import { Department } from '../../core/models/all.models';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-super-admin',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './super-admin.component.html',
  styleUrls: ['./super-admin.component.css']
})
export class SuperAdminComponent implements OnInit {
  complaintService = inject(ComplaintService);
  adminService = inject(AdminService);

  departments: Department[] = [];

  citizens: any[] = [];
  administrators: any[] = [];
  adminForm = { name: '', email: '', mobile: '', password: '', departmentId: 0 };
  adminMessage = '';
  adminError = '';
  auth = inject(AuthService);
  currentPassword = '';
  newPassword = '';
  passwordMessage = '';
  passwordError = '';

  ngOnInit() {
    this.complaintService.getDepartments().subscribe(depts => this.departments = depts);
    this.loadCitizens();
    this.loadAdministrators();
  }

  changePassword() {
    this.passwordMessage = '';
    this.passwordError = '';
    this.auth.changeAdminPassword(this.currentPassword, this.newPassword).subscribe({
      next: () => {
        this.passwordMessage = 'Administrator password changed successfully.';
        this.currentPassword = '';
        this.newPassword = '';
      },
      error: err => this.passwordError = err.error?.message || 'Unable to change password.'
    });
  }

  loadAdministrators() {
    this.adminService.listAdministrators().subscribe({
      next: rows => this.administrators = rows,
      error: () => this.administrators = []
    });
  }

  createAdministrator() {
    this.adminMessage = '';
    this.adminError = '';
    this.adminService.createAdministrator(this.adminForm).subscribe({
      next: () => {
        this.adminMessage = 'Department administrator created successfully.';
        this.adminForm = { name: '', email: '', mobile: '', password: '', departmentId: 0 };
        this.loadAdministrators();
      },
      error: err => this.adminError = err.error?.message || err.error?.error || 'Unable to create administrator.'
    });
  }

  loadCitizens() {
    this.adminService.listCitizens().subscribe({
      next: rows => this.citizens = rows,
      error: () => this.citizens = []
    });
  }

  unblockUser(c: any) {
    this.adminService.unblockUser(c.id).subscribe(() => {
      c.status = 'ACTIVE';
      this.loadCitizens();
      alert(`Citizen ${c.name} unblocked successfully.`);
    });
  }

  blockUser(c: any) {
    this.adminService.blockUser(c.id, 'Super Admin manual block').subscribe(() => {
      c.status = 'BLOCKED';
      this.loadCitizens();
      alert(`Citizen ${c.name} blocked.`);
    });
  }
}
