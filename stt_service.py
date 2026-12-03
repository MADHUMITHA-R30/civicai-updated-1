"""Speech-to-text adapter. No transcript is fabricated when no STT provider is configured."""

from typing import Dict, Any


class STTService:
    @staticmethod
    def process_voice_or_audio(audio_base64: str = None, raw_audio_bytes: bytes = None) -> Dict[str, Any]:
        if not audio_base64 and not raw_audio_bytes:
            return {"success": False, "text": "", "confidence": 0.0, "language_detected": "unknown"}

        # A real transcription provider is intentionally required. The previous implementation
        # returned unrelated hard-coded sample sentences based on audio length, which could
        # mislead citizens into submitting a complaint they never dictated.
        return {
            "success": False,
            "text": "",
            "confidence": 0.0,
            "language_detected": "unknown",
            "message": "Speech-to-text provider is not configured. Please enter the complaint as text."
        }
