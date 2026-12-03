import { Component, EventEmitter, Output, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ComplaintService } from '../../../core/services/complaint.service';

@Component({
  selector: 'app-voice-report-modal',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './voice-report-modal.component.html',
  styleUrls: ['./voice-report-modal.component.css']
})
export class VoiceReportModalComponent {
  @Output() close = new EventEmitter<void>();
  @Output() complaintConfirmed = new EventEmitter<any>();

  complaintService = inject(ComplaintService);
  isRecording = false;
  isProcessing = false;
  showConfirmation = false;
  recordingTime = 0;
  timerInterval: ReturnType<typeof setInterval> | null = null;
  recognition: any = null;
  transcript = '';
  cancelled = false;
  errorMessage = '';

  extractedData = {
    categoryId: 1,
    issueCategory: 'Other',
    department: 'General Civic Services',
    description: '',
    address: '',
    contactNumber: '',
    severity: 'MEDIUM',
    priorityScore: 50
  };
  categories: any[] = [];

  constructor() {
    this.complaintService.getCategories().subscribe({ next: cats => this.categories = cats });
  }

  startRecording() {
    this.errorMessage = '';
    this.transcript = '';
    this.cancelled = false;
    const SpeechRecognition = (window as any).SpeechRecognition || (window as any).webkitSpeechRecognition;
    if (!SpeechRecognition) {
      this.errorMessage = 'Voice recognition is not supported by this browser. Please use the text complaint form or try Chrome/Edge.';
      return;
    }

    this.recognition = new SpeechRecognition();
    this.recognition.lang = 'en-IN';
    this.recognition.continuous = true;
    this.recognition.interimResults = false;
    this.recognition.onresult = (event: any) => {
      for (let i = event.resultIndex; i < event.results.length; i++) {
        if (event.results[i].isFinal) this.transcript += event.results[i][0].transcript + ' ';
      }
    };
    this.recognition.onerror = (event: any) => {
      this.errorMessage = event.error === 'not-allowed'
        ? 'Microphone permission was denied. Allow microphone access or use text reporting.'
        : 'Voice recognition stopped. Please try again or use text reporting.';
      this.isRecording = false;
      this.stopTimer();
    };
    this.recognition.onend = () => {
      if (this.cancelled) return;
      this.isRecording = false;
      this.stopTimer();
      if (this.transcript.trim()) this.analyzeTranscript();
      else if (!this.errorMessage) this.errorMessage = 'No speech was detected. Please try again.';
    };

    try {
      this.recognition.start();
      this.isRecording = true;
      this.recordingTime = 0;
      this.timerInterval = setInterval(() => this.recordingTime++, 1000);
    } catch {
      this.errorMessage = 'Unable to start voice recognition. Please try again.';
    }
  }

  stopRecording() {
    if (this.recognition && this.isRecording) this.recognition.stop();
    this.isRecording = false;
    this.stopTimer();
  }

  private stopTimer() {
    if (this.timerInterval) clearInterval(this.timerInterval);
    this.timerInterval = null;
  }

  private analyzeTranscript() {
    this.isProcessing = true;
    const spokenText = this.transcript.trim();
    this.complaintService.analyzeComplaintText(spokenText).subscribe({
      next: (res) => {
        this.isProcessing = false;
        const ext = res?.extracted || res || {};
        this.extractedData.description = spokenText;
        this.extractedData.issueCategory = ext.issue_category || 'Other';
        this.extractedData.department = ext.department || 'General Civic Services';
        this.extractedData.address = ext.address && ext.address !== 'Location mentioned in complaint details' ? ext.address : '';
        this.extractedData.contactNumber = ext.contact_number || '';
        this.extractedData.severity = ext.severity || 'MEDIUM';
        this.extractedData.priorityScore = Number(ext.priority_score || 50);
        const foundCat = this.categories.find(c => c.name.toLowerCase() === this.extractedData.issueCategory.toLowerCase());
        this.extractedData.categoryId = foundCat?.id || this.categories.find(c => c.name === 'Other')?.id || this.categories[0]?.id || 1;
        this.showConfirmation = true;
      },
      error: () => {
        this.isProcessing = false;
        this.errorMessage = 'Voice was transcribed, but AI analysis is unavailable. You can still review the text and submit it using the text complaint form.';
        this.extractedData.description = spokenText;
        this.extractedData.issueCategory = 'Other';
        this.extractedData.department = 'General Civic Services';
        this.extractedData.categoryId = this.categories.find(c => c.name === 'Other')?.id || 1;
        this.showConfirmation = true;
      }
    });
  }

  confirmReport() {
    if (!this.extractedData.description.trim()) return;
    this.complaintConfirmed.emit({
      categoryId: this.extractedData.categoryId,
      description: this.extractedData.description,
      address: this.extractedData.address || 'Location to be confirmed',
      contactNumber: this.extractedData.contactNumber,
      isVoiceReport: true
    });
  }

  cancel() {
    this.cancelled = true;
    if (this.recognition) {
      try { this.recognition.abort(); } catch { /* Recognition may already be stopped. */ }
    }
    this.isRecording = false;
    this.stopTimer();
    this.close.emit();
  }
}
