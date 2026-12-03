import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink, Router } from '@angular/router';
import { VoiceReportModalComponent } from '../../shared/components/voice-report-modal/voice-report-modal.component';
import { ComplaintService } from '../../core/services/complaint.service';
import { AuthService } from '../../core/services/auth.service';
import { NotificationService } from '../../core/services/notification.service';
import { Complaint } from '../../core/models/all.models';

@Component({
  selector: 'app-citizen-home',
  standalone: true,
  imports: [CommonModule, RouterLink, VoiceReportModalComponent],
  templateUrl: './citizen-home.component.html',
  styleUrls: ['./citizen-home.component.css']
})
export class CitizenHomeComponent implements OnInit {
  showVoiceModal = false;
  complaintService = inject(ComplaintService);
  auth = inject(AuthService);
  router = inject(Router);
  notificationsService = inject(NotificationService);
  complaints: Complaint[] = [];
  notifications: any[] = [];

  ngOnInit() {
    this.complaintService.getMyComplaints().subscribe({ next: rows => this.complaints = rows });
    this.loadNotifications();
  }

  get unreadCount(): number { return this.notifications.filter(item => !item.readStatus).length; }
  get pendingCount(): number { return this.complaints.filter(item => item.status !== 'RESOLVED' && item.status !== 'VERIFIED').length; }
  get resolvedCount(): number { return this.complaints.filter(item => item.status === 'RESOLVED' || item.status === 'VERIFIED').length; }

  loadNotifications() {
    this.notificationsService.list().subscribe({ next: rows => this.notifications = rows });
  }

  markNotificationRead(item: any) {
    if (item.readStatus) return;
    this.notificationsService.markRead(item.id).subscribe(() => item.readStatus = true);
  }

  markAllNotificationsRead() {
    this.notificationsService.markAllRead().subscribe(() => this.notifications.forEach(item => item.readStatus = true));
  }

  onVoiceConfirmed(payload: any) {
    this.showVoiceModal = false;
    this.complaintService.createComplaint(payload).subscribe(res => {
      this.router.navigate(['/complaint', res.id]);
    });
  }
}
