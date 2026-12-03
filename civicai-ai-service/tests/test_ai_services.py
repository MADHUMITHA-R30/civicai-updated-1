import os
import sys
import unittest
from unittest.mock import patch

SERVICE_ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
sys.path.insert(0, SERVICE_ROOT)

from app.services.nlu_service import NLUService
from app.services.duplicate_service import DuplicateDetectionService
from app.services.risk_service import RiskScoringService
from app.services.stt_service import STTService
from fastapi.testclient import TestClient
from main import app


class CivicAiServiceTests(unittest.TestCase):
    def test_health_endpoint(self):
        response = TestClient(app).get("/health")
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json()["status"], "UP")

    def test_ai_endpoint_requires_shared_token_when_configured(self):
        client = TestClient(app)
        with patch.dict(os.environ, {"AI_SERVICE_TOKEN": "test-shared-secret"}):
            denied = client.post("/api/ai/analyze-complaint", json={"raw_text": "Pothole on road"})
            allowed = client.post("/api/ai/analyze-complaint", headers={"X-CivicAI-Service-Token": "test-shared-secret"}, json={"raw_text": "Pothole on road"})
        self.assertEqual(denied.status_code, 401)
        self.assertEqual(allowed.status_code, 200)

    def test_complaint_analysis_endpoint(self):
        response = TestClient(app).post("/api/ai/analyze-complaint", json={
            "raw_text": "Garbage bins are overflowing near the market"
        })
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json()["extracted"]["issue_category"], "Garbage / Waste Problem")

    def test_pothole_classification_and_safety_priority(self):
        result = NLUService.analyze_complaint(
            "A deep pothole near the school causes accidents for children"
        )
        self.assertEqual(result["issue_category"], "Road Damage / Pothole")
        self.assertEqual(result["department"], "Roads & Infrastructure")
        self.assertEqual(result["severity"], "CRITICAL")
        self.assertGreaterEqual(result["priority_score"], 80)
        self.assertIn("the school", result["address"])

    def test_duplicate_detection_uses_text_category_and_location(self):
        existing = [{
            "id": 17,
            "categoryId": 2,
            "description": "Deep pothole at Park Road causing two wheelers to fall",
            "address": "Park Road",
            "latitude": 13.0801,
            "longitude": 80.2701,
            "status": "IN_PROGRESS",
        }]
        result = DuplicateDetectionService.check_duplicate(
            2, "Deep pothole at Park Road causing two wheelers to fall", "Park Road",
            13.0800, 80.2700, existing
        )
        self.assertTrue(result["is_duplicate"])
        self.assertEqual(result["primary_cluster_complaint_id"], 17)
        self.assertGreater(result["highest_similarity"], 0.5)

    def test_risk_score_is_bounded(self):
        result = RiskScoringService.calculate_user_risk(10, 8, 1)
        self.assertGreaterEqual(result["reliability_score"], 0)
        self.assertLessEqual(result["reliability_score"], 100)
        self.assertIn(result["risk_level"], {"LOW", "MEDIUM", "HIGH", "CRITICAL"})

    def test_unconfigured_speech_to_text_does_not_invent_transcript(self):
        result = STTService.process_voice_or_audio(audio_base64="YWJj")
        self.assertFalse(result["success"])
        self.assertEqual(result["text"], "")
        self.assertIn("not configured", result["message"].lower())


if __name__ == "__main__":
    unittest.main()
